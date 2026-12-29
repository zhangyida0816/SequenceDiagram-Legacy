// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator;

import com.intellij.psi.*;
import com.intellij.psi.search.searches.DefinitionsScopedSearch;
import com.intellij.openapi.progress.ProgressManager;
import local.sequence.legacy151.generator.filters.MethodFilter;
import local.sequence.legacy151.generator.filters.ImplementClassFilter;
import com.intellij.psi.util.MethodSignatureUtil;
import com.intellij.psi.util.PsiUtil;
import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import local.sequence.legacy151.diagram.Info;
import local.sequence.legacy151.util.MyPsiUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class SequenceGenerator extends JavaElementVisitor implements IGenerator {
    private CallStack topStack;
    private CallStack currentStack;
    private int depth;
    private final SequenceParams params;
    private AnalysisStats stats = new AnalysisStats();
    private record Preview(CallStack tree, AnalysisStats counts) {}
    private Map<ReceiverResolver.Binding, Preview> previews = new HashMap<>();
    private final ReceiverResolver receivers;

    public SequenceGenerator(SequenceParams params) {
        this.params = params;
        receivers = new ReceiverResolver(params.isSmartInterface());
    }

    public AnalysisStats stats() { return stats; }

    @Override
    public CallStack generate(PsiElement element) {
        return generate((PsiMethod) element);
    }

    public CallStack generate(PsiMethod method) {
        expand(method, null, false);
        finishPreviews();
        return topStack;
    }

    // Interface nodes are display frames. Only an executing method belongs to the recursion path.
    private record Invocation(PsiMethod method, ReceiverResolver.CallContext context) {}
    private final Set<Invocation> executing = new HashSet<>();
    private final Map<PsiMethod, List<PsiMethod>> candidates = new HashMap<>();
    CallStack generateAtDepth(PsiMethod method, int consumed) {
        depth = consumed;
        if (depth >= params.getMaxDepth()) return new CallStack(createMethod(method));
        return generate(method);
    }

    private ReceiverResolver.Frame frame = new ReceiverResolver.Frame(ReceiverResolver.UNKNOWN, false);

    private void expand(PsiMethod method, PsiCallExpression site, boolean hideDeclaration) {
        ProgressManager.checkCanceled();
        PsiClass owner = method.getContainingClass();
        boolean implicitSuper = site == null && currentStack != null;
        boolean virtual = ReceiverResolver.virtual(method)
                && !(site instanceof PsiMethodCallExpression call
                     && call.getMethodExpression().getQualifierExpression() instanceof PsiSuperExpression);
        var receiver = implicitSuper ? frame.self : method.hasModifierProperty(PsiModifier.STATIC)
                ? ReceiverResolver.UNKNOWN : receivers.resolve(site, frame);
        if (site instanceof PsiMethodCallExpression call && call.getMethodExpression().getQualifierExpression() == null)
            receiver = receiver.forOwner(owner);
        var self = receiver;
        PsiClass type = receiver.type();
        if (type != null && owner != null && !type.isEquivalentTo(owner) && !type.isInheritor(owner, true)) {
            self = ReceiverResolver.UNKNOWN;
            type = null;
        }
        // The binding can reach here through a field, an array or a factory.
        // Keep a declaration preview only if no call actually uses that binding.
        if (receiver.function() instanceof PsiLambdaExpression) {
            Preview preview = previews.remove(receiver);
            if (preview != null) preview.tree().removePreview();
        }
        PsiMethod target = method;
        ReceiverResolver.Callback callback = null;
        boolean lambda = false;
        if (virtual && MyPsiUtil.isAbstract(owner)) {
            MethodFilter manual = params.getInterfaceImplFilter().get(owner.getQualifiedName());
            if (manual instanceof ImplementClassFilter explicit) {
                type = JavaPsiFacade.getInstance(method.getProject()).findClass(explicit.className(),
                        com.intellij.psi.search.GlobalSearchScope.allScope(method.getProject()));
                if (type != null && !(type.isEquivalentTo(owner) || type.isInheritor(owner, true))) type = null;
                if (type != null && type != self.type()) self = new ReceiverResolver.Binding(type, null);
            }
            if (manual == null) {
                lambda = receiver.function() instanceof PsiLambdaExpression && receiver.matches(method);
                callback = receivers.callback(receiver, method, site, frame, this::constructorReference);
            }
            if (lambda) {
                stats.interfaces++;
                stats.resolved++;
            } else {
                target = resolve(method, manual, receiver, type, callback);
                if (callback != null) self = callback.receiver();
            }
        } else if (virtual && type != null && !type.isEquivalentTo(owner)) {
            PsiMethod override = receivers.implementation(type, method);
            if (override != null && MethodSignatureUtil.isSuperMethod(method, override)) target = override;
        } else if (virtual && (receiver.uncertain() || site != null && type == null && receivers.hasOverrides(method))) {
            // A declaration alone cannot tell us which override was invoked.
            stats.unresolved++;
            target = null;
        }
        boolean delegated = target != null && !target.isEquivalentTo(method);
        if (hideDeclaration && !lambda && (!delegated || !allowed(target))) {
            receivers.skipped(site, frame);
            return;
        }

        ReceiverResolver.Frame next = null;
        Invocation invocation = null;
        if (target != null) {
            if (self.type() == null && self.function() == null && !target.hasModifierProperty(PsiModifier.STATIC)
                    && !MyPsiUtil.isAbstract(target.getContainingClass()))
                self = new ReceiverResolver.Binding(target.getContainingClass(), null);
            next = receivers.frame(target.getParameterList(), self, site, frame,
                    callback == null ? 0 : callback.argumentOffset());
            invocation = new Invocation(target, next.context());
            if (params.isNotAllowRecursion() && executing.contains(invocation)) {
                stats.cycles++;
                return;
            }
        }
        PsiElement source = site != null ? site : implicitSuper ? owner : method;
        PsiMethod displayed = hideDeclaration ? target : method;
        if (currentStack != null && depth >= params.getMaxDepth()) {
            stats.limit++;
            currentStack.methodCall(createMethod(displayed)).remember(source);
            stats.nodes++;
            receivers.skipped(site, frame);
            return;
        }
        CallStack parent = currentStack;
        var previous = frame;
        boolean added = invocation != null && executing.add(invocation);
        try {
            if (!(lambda && hideDeclaration)) enter(createMethod(displayed), source);
            if (target == null) {
                receivers.skipped(site, frame);
                return;
            }
            if (lambda) {
                executeLambda(receiver, site);
                return;
            }
            if (delegated && !hideDeclaration) {
                if (!allowed(target)) {
                    receivers.skipped(site, frame);
                    return;
                }
                enter(createMethod(target), target);
            }
            frame = next;
            PsiCodeBlock body = target.getBody();
            if (target.isConstructor()) {
                constructor(target, body);
                // A new anonymous subclass can resolve to the *parent* constructor.
                if (site instanceof PsiNewExpression creation && creation.getAnonymousClass() != null
                        && target.getContainingClass() != creation.getAnonymousClass())
                    initializeMembers(creation.getAnonymousClass());
            } else if (body != null) body.accept(this);
            else receivers.skipped(site, previous);
            if (site instanceof PsiMethodCallExpression && !(method.getReturnType() instanceof PsiPrimitiveType)) {
                previous.values.put(site, target.isConstructor() ? self : frame.result());
            }
        } finally {
            frame = previous;
            if (added) executing.remove(invocation);
            currentStack = parent;
        }
    }

    private void executeLambda(ReceiverResolver.Binding binding, PsiCallExpression site) {
        PsiLambdaExpression lambda = (PsiLambdaExpression)binding.function();
        var caller = frame;
        frame = receivers.lambdaFrame(binding, site, caller);
        enter(createMethod(lambda), lambda);
        if (lambda.getBody() != null) lambda.getBody().accept(this);
        if (lambda.getBody() instanceof PsiExpression value) frame.returned(receivers.value(value, frame));
        if (site != null) caller.values.put(site, frame.result());
    }

    private PsiMethod resolve(PsiMethod method, MethodFilter manual, ReceiverResolver.Binding binding,
                              PsiClass type, ReceiverResolver.Callback callback) {
        stats.interfaces++;
        PsiMethod result = null;
        if (manual instanceof ImplementClassFilter && type == null) {
            stats.noMatch++;
            return null;
        }
        if (manual == null && binding.function() != null) {
            result = method.hasModifierProperty(PsiModifier.DEFAULT) ? method : callback == null ? null : callback.method();
            if (result == null) {
                stats.ambiguous++;
                return null;
            }
        } else if (type != null) {
            result = receivers.implementation(type, method);
        } else {
            if (manual == null && binding.uncertain()) {
                stats.ambiguous++;
                return null;
            }
            // Stop searching as soon as ambiguity is established. Reuse the answer only for this diagram.
            List<PsiMethod> matches = candidates.computeIfAbsent(method, m -> {
                var list = new ArrayList<PsiMethod>();
                if (!m.hasModifierProperty(PsiModifier.ABSTRACT)) list.add(m);
                DefinitionsScopedSearch.search(m).forEach((com.intellij.util.Processor<PsiElement>) element -> {
                    ProgressManager.checkCanceled();
                    if (element instanceof PsiMethod other && !other.hasModifierProperty(PsiModifier.ABSTRACT)
                            && (manual == null || manual.allow(other)) && !list.contains(other)) list.add(other);
                    return list.size() < 2;
                });
                return list;
            });
            if (matches.size() > 1) {
                stats.ambiguous++;
                return null;
            }
            if (!matches.isEmpty()) result = matches.getFirst();
        }
        if (result == null || result.hasModifierProperty(PsiModifier.ABSTRACT)) {
            stats.noMatch++;
            return null;
        }
        stats.resolved++;
        return result;
    }

    @Override public void visitElement(PsiElement element) {
        element.acceptChildren(this);
    }

    // A local class declaration is not a call. Visit bodies only from resolved call sites.
    @Override public void visitClass(PsiClass nested) {}
    @Override public void visitMethod(PsiMethod nested) {}

    @Override public void visitLocalVariable(PsiLocalVariable variable) {
        variable.acceptChildren(this);
        frame.locals.put(variable, receivers.value(variable.getInitializer(), frame));
    }

    @Override public void visitAssignmentExpression(PsiAssignmentExpression expression) {
        expression.acceptChildren(this);
        receivers.assign(expression, frame);
    }

    @Override public void visitReturnStatement(PsiReturnStatement statement) {
        statement.acceptChildren(this);
        if (statement.getReturnValue() != null) frame.returned(receivers.value(statement.getReturnValue(), frame));
    }

    @Override public void visitArrayAccessExpression(PsiArrayAccessExpression expression) {
        expression.acceptChildren(this);
        // Another argument can replace this element before we enter the callee.
        receivers.value(expression, frame);
    }

    @Override public void visitReferenceExpression(PsiReferenceExpression reference) {
        reference.acceptChildren(this);
        if (reference.getParent() instanceof PsiMethodCallExpression c && c.getMethodExpression() == reference) return;
        if (reference.getParent() instanceof PsiAssignmentExpression a && a.getLExpression() == reference) return;
        receivers.value(reference, frame);
    }

    @Override public void visitMethodReferenceExpression(PsiMethodReferenceExpression reference) {
        if (reference.resolve() == null && !reference.isConstructor()) {
            stats.unresolved++;
            stats.referencesUnresolved++;
        }
        reference.acceptChildren(this);
        receivers.value(reference, frame);
    }

    @Override public void visitCallExpression(PsiCallExpression call) {
        ProgressManager.checkCanceled();
        // Visit qualifiers and arguments exactly once, before their enclosing call.
        call.acceptChildren(this);
        PsiMethod method = call.resolveMethod();
        boolean localCallback = false;
        if (method == null || (params.getMethodFilter().firstRejected(method)
                instanceof local.sequence.legacy151.generator.filters.ProjectOnlyFilter
                && !method.isConstructor())) {
            PsiMethod local = receivers.localTarget(call, method, frame);
            if (local != null) method = local;
            else if (method != null) localCallback = receivers.resolve(call, frame).matches(method);
        }
        if (method == null) {
            if (call instanceof PsiNewExpression n) {
                if (n.getArrayDimensions().length > 0 || n.getArrayInitializer() != null) return;
                PsiClass clazz = PsiUtil.resolveClassInClassTypeOnly(n.getType());
                if (clazz != null && clazz.getConstructors().length == 0 && n.getArgumentList() != null
                        && n.getArgumentList().isEmpty()) {
                    method = implicitConstructor(clazz);
                    if (method == null) return;
                }
            }
            if (method == null) {
                stats.unresolved++;
                receivers.skipped(call, frame);
                return;
            }
        }
        if (!localCallback && !allowedAtSite(method, call)) return;
        depth++;
        try {
            expand(method, call, localCallback);
        } finally {
            depth--;
        }
    }

    private boolean allowedAtSite(PsiMethod method, PsiCallExpression call) {
        var filters = params.getMethodFilter();
        MethodFilter reason = filters.firstRejected(method);
        if (reason == null) return true;
        if (reason instanceof local.sequence.legacy151.generator.filters.NoGetterSetterFilter) {
            // The base getter can be trivial even though the actual override runs business logic.
            PsiMethod actual = method;
            if (ReceiverResolver.virtual(method) && call instanceof PsiMethodCallExpression c
                    && !(c.getMethodExpression().getQualifierExpression() instanceof PsiSuperExpression)) {
                var override = receivers.implementation(receivers.resolve(call, frame).type(), method);
                if (override != null && MethodSignatureUtil.isSuperMethod(method, override)) actual = override;
            }
            if (actual != method && reason.allow(actual)) {
                MethodFilter other = filters.firstRejectedExcept(method, reason);
                if (other == null) return true;
                reason = other;
            }
            receivers.accessor(actual, call, frame);
        } else receivers.skipped(call, frame);
        stats.filtered(reason);
        return false;
    }

    private final Map<PsiClass, PsiMethod> implicit = new HashMap<>();
    private final Set<PsiClass> checked = new HashSet<>();

    private PsiMethod noArgSuper(PsiClass type) {
        PsiClass parent = type.getSuperClass();
        if (parent == null || MyPsiUtil.isExternal(parent) || parent.isEquivalentTo(type)) return null;
        PsiMethod[] constructors = parent.getConstructors();
        if (constructors.length == 0) return implicitConstructor(parent);
        PsiMethod varargs = null;
        for (PsiMethod ctor : constructors) {
            if (ctor.getParameterList().isEmpty()) return ctor;
            if (ctor.isVarArgs() && ctor.getParameterList().getParametersCount() == 1) {
                if (varargs != null) return null;
                varargs = ctor;
            }
        }
        return varargs;
    }

    // A class without any instance members can still invoke a non-empty superclass constructor.
    private PsiMethod implicitConstructor(PsiClass type) {
        ProgressManager.checkCanceled();
        if (type == null || type.getConstructors().length > 0 || type.isInterface()
                || MyPsiUtil.isExternal(type)) return null;
        if (!checked.add(type)) return implicit.get(type); // also stops invalid cyclic inheritance
        if (noArgSuper(type) == null && java.util.Arrays.stream(type.getChildren())
                .noneMatch(child -> initializer(child) != null)) return null;
        var ctor = defaultConstructor(type);
        implicit.put(type, ctor);
        return ctor;
    }

    // A reference to a class with a completely empty default constructor still
    // produces a typed object, even when direct construction has no visible work.
    private PsiMethod constructorReference(PsiClass type) {
        PsiMethod ctor = implicitConstructor(type);
        if (ctor == null && !type.isInterface() && !MyPsiUtil.isExternal(type))
            return defaultConstructor(type);
        return ctor;
    }

    private static PsiMethod defaultConstructor(PsiClass type) {
        var ctor = new com.intellij.psi.impl.light.LightMethodBuilder(type.getManager(), type.getLanguage(),
                Objects.toString(type.getName(), "Anonymous")).setContainingClass(type).setConstructor(true);
        if (type.hasModifierProperty(PsiModifier.PRIVATE)) ctor.addModifier(PsiModifier.PRIVATE);
        return ctor;
    }

    private static PsiElement initializer(PsiElement member) {
        if (member instanceof PsiField field && !field.hasModifierProperty(PsiModifier.STATIC))
            return field.getInitializer();
        if (member instanceof PsiClassInitializer block && !block.hasModifierProperty(PsiModifier.STATIC))
            return block.getBody();
        return null;
    }

    private void constructor(PsiMethod target, PsiCodeBlock body) {
        PsiStatement[] statements = body == null ? PsiStatement.EMPTY_ARRAY : body.getStatements();
        int start = 0;
        if (statements.length > 0 && statements[0] instanceof PsiExpressionStatement st
                && st.getExpression() instanceof PsiMethodCallExpression call) {
            String name = call.getMethodExpression().getReferenceName();
            if ("this".equals(name)) {
                body.accept(this); // The delegated constructor owns initialization.
                return;
            }
            if ("super".equals(name)) {
                // PSI has no declared method for the implicit default constructor.
                if (call.resolveMethod() != null || !call.getArgumentList().isEmpty()) {
                    st.accept(this);
                    start = 1;
                } else {
                    PsiClass owner = target.getContainingClass();
                    if (owner != null) {
                        PsiMethod parent = noArgSuper(owner);
                        if (parent != null && allowed(parent)) {
                            depth++;
                            try { expand(parent, call, false); } finally { depth--; }
                        }
                    }
                    start = 1;
                }
            }
        }
        PsiClass owner = target.getContainingClass();
        if (owner != null) {
            if (start == 0) {
                PsiMethod parent = noArgSuper(owner);
                if (parent != null && allowed(parent)) {
                    depth++;
                    try {
                        expand(parent, null, false);
                    } finally {
                        depth--;
                    }
                }
            }
            initializeMembers(owner);
        }
        for (int i = start; i < statements.length; i++) statements[i].accept(this);
    }

    private void initializeMembers(PsiClass owner) {
        for (PsiElement child : owner.getChildren()) {
            ProgressManager.checkCanceled();
            PsiElement init = initializer(child);
            if (init == null) continue;
            init.accept(this);
            if (child instanceof PsiField field) receivers.initialize(field, frame);
        }
    }

    private boolean allowed(PsiMethod method) {
        MethodFilter blocked = params.getMethodFilter().firstRejected(method);
        if (blocked == null) return true;
        stats.filtered(blocked);
        return false;
    }

    private void enter(MethodDescription method, PsiElement source) {
        if (currentStack == null) {
            currentStack = topStack = new CallStack(method);
        } else {
            currentStack = currentStack.methodCall(method);
        }
        currentStack.remember(source);
        stats.nodes++;
        if ((stats.nodes & 63) == 0) {
            var indicator = ProgressManager.getInstance().getProgressIndicator();
            if (indicator != null) indicator.setText2("Analyzing call " + stats.nodes);
        }
    }

    MethodDescription createMethod(PsiMethod psiMethod) {

        ParamPair paramPair = extractParameters(psiMethod.getParameterList());

        PsiClass containingClass = psiMethod.getContainingClass();
        if (containingClass == null) {
            containingClass = (PsiClass) psiMethod.getParent().getContext();
        }

        Objects.requireNonNull(containingClass);

        List<String> attributes = createAttributes(psiMethod.getModifierList(), MyPsiUtil.isExternal(containingClass));
        if (psiMethod.isConstructor())
            return MethodDescription.createConstructorDescription(
                    createClassDescription(containingClass),
                    attributes, paramPair.argNames, paramPair.argTypes);

        PsiType returnType = psiMethod.getReturnType();
        Objects.requireNonNull(returnType);

        return MethodDescription.createMethodDescription(
                createClassDescription(containingClass),
                attributes, psiMethod.getName(), returnType.getCanonicalText(),
                paramPair.argNames, paramPair.argTypes);
    }

    private ParamPair extractParameters(PsiParameterList parameterList) {
        PsiParameter[] parameters = parameterList.getParameters();
        List<String> argNames = new ArrayList<>();
        List<String> argTypes = new ArrayList<>();
        for (PsiParameter parameter : parameters) {
            argNames.add(parameter.getName());
            PsiType psiType = parameter.getType();
            argTypes.add(psiType.getCanonicalText());
        }
        return new ParamPair(argNames, argTypes);
    }

    private ClassDescription createClassDescription(PsiClass psiClass) {
        return new ClassDescription(ClassDescription.identity(psiClass),
                createAttributes(psiClass.getModifierList(), MyPsiUtil.isExternal(psiClass)));
    }

    private List<String> createAttributes(PsiModifierList psiModifierList, boolean external) {
        if (psiModifierList == null)
            return Collections.emptyList();

        List<String> attributes = new ArrayList<>();
        for (int i = 0; i < Info.RECOGNIZED_METHOD_ATTRIBUTES.length; i++) {
            String attribute = Info.RECOGNIZED_METHOD_ATTRIBUTES[i];
            if (psiModifierList.hasModifierProperty(attribute))
                attributes.add(attribute);
        }
        if (external)
            attributes.add(Info.EXTERNAL_ATTRIBUTE);
        if (MyPsiUtil.isInterface(psiModifierList))
            attributes.add(Info.INTERFACE_ATTRIBUTE);
        return attributes;
    }

    @Override public void visitLambdaExpression(PsiLambdaExpression expression) {
        var binding = receivers.value(expression, frame);
        if (invokedInSource(expression)) return;
        // Keep the legacy preview for unused and external callbacks. Its writes
        // must not mutate the state of the enclosing method.
        CallStack parent = currentStack;
        var caller = frame;
        var outerPreviews = previews;
        var outerStats = stats;
        previews = new HashMap<>();
        stats = new AnalysisStats();
        receivers.beginPreview();
        try {
            executeLambda(binding, null);
            finishPreviews();
            outerPreviews.put(binding, new Preview(currentStack, stats));
        } finally {
            receivers.endPreview();
            stats = outerStats;
            previews = outerPreviews;
            currentStack = parent;
            frame = caller;
        }
    }

    private void finishPreviews() {
        for (Preview preview : previews.values()) stats.include(preview.counts());
        previews.clear();
    }

    // Prefer the actual invocation so that its argument and receiver state are available.
    private boolean invokedInSource(PsiLambdaExpression expression) {
        PsiElement value = expression;
        while (value.getParent() instanceof PsiParenthesizedExpression || value.getParent() instanceof PsiTypeCastExpression)
            value = value.getParent();
        if (argumentToSource(value)) return true;
        if (!(value.getParent() instanceof PsiLocalVariable local)
                || !(local.getParent().getParent() instanceof PsiCodeBlock block)) return false;
        var pending = new java.util.ArrayDeque<PsiLocalVariable>();
        Set<PsiLocalVariable> seen = new HashSet<>();
        pending.add(local);
        while (!pending.isEmpty()) {
            ProgressManager.checkCanceled();
            var variable = pending.removeFirst();
            if (!seen.add(variable)) continue;
            // Stop on the first invocation without relying on the deprecated Query iterator.
            boolean allNotInvoked = com.intellij.psi.search.searches.ReferencesSearch.search(variable,
                    new com.intellij.psi.search.LocalSearchScope(block)).forEach(use -> {
                ProgressManager.checkCanceled();
                PsiElement reference = use.getElement();
                while (reference.getParent() instanceof PsiParenthesizedExpression
                        || reference.getParent() instanceof PsiTypeCastExpression) reference = reference.getParent();
                if (reference.getParent() instanceof PsiLocalVariable alias && alias.getInitializer() == reference) pending.add(alias);
                if (argumentToSource(reference)) return false;
                return !(reference.getParent() instanceof PsiReferenceExpression ref
                        && ref.getParent() instanceof PsiMethodCallExpression);
            });
            if (!allNotInvoked) return true;
        }
        return false;
    }

    private static boolean argumentToSource(PsiElement value) {
        if (!(value.getParent() instanceof PsiExpressionList list) || !(list.getParent() instanceof PsiCallExpression call))
            return false;
        var m = call.resolveMethod();
        return m != null && m.getBody() != null && m.getContainingClass() != null && !MyPsiUtil.isExternal(m.getContainingClass());
    }

    private MethodDescription createMethod(PsiLambdaExpression expression) {

        ParamPair paramPair = extractParameters(expression.getParameterList());

        String returnType;
        PsiType functionalInterfaceType = expression.getFunctionalInterfaceType();
        if (functionalInterfaceType == null) {
            returnType = null;
        } else {
            returnType = functionalInterfaceType.getCanonicalText();
        }

        PsiMethod psiMethod = com.intellij.psi.util.PsiTreeUtil.getParentOfType(expression, PsiMethod.class);
        MethodDescription enclosedMethod = psiMethod == null ? currentStack.getMethod() : createMethod(psiMethod);

        return new LambdaExprDescription(enclosedMethod, returnType, paramPair.argNames, paramPair.argTypes,
                expression.getTextOffset());
    }

    private static class ParamPair {
        final List<String> argNames;
        final List<String> argTypes;

        public ParamPair(List<String> argNames, List<String> argTypes) {
            this.argNames = argNames;
            this.argTypes = argTypes;
        }
    }
}
