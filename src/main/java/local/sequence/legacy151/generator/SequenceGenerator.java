// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator;

import com.intellij.psi.*;
import com.intellij.psi.search.searches.DefinitionsScopedSearch;
import com.intellij.openapi.progress.ProgressManager;
import local.sequence.legacy151.generator.filters.MethodFilter;
import local.sequence.legacy151.generator.filters.ImplementClassFilter;
import com.intellij.psi.util.MethodSignatureUtil;
import com.intellij.psi.util.PsiUtil;
import com.intellij.psi.util.TypeConversionUtil;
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
    private final AnalysisStats stats = new AnalysisStats();
    private final ReceiverResolver receivers = new ReceiverResolver();

    public SequenceGenerator(SequenceParams params) {
        this.params = params;
    }

    public AnalysisStats stats() { return stats; }

    @Override
    public CallStack generate(PsiElement element) {
        return generate((PsiMethod) element);
    }

    public CallStack generate(PsiMethod method) {
        expand(method, null);
        return topStack;
    }

    // Interface nodes are display frames. Only an executing method belongs to the recursion path.
    private final Set<PsiMethod> executing = new HashSet<>();
    private final Map<PsiMethod, List<PsiMethod>> candidates = new HashMap<>();
    private record DispatchKey(PsiClass receiver, PsiMethod declaration) {}
    private final Map<DispatchKey, PsiMethod> dispatch = new HashMap<>();

    CallStack generateAtDepth(PsiMethod method, int consumed) {
        depth = consumed;
        if (depth >= params.getMaxDepth()) return new CallStack(createMethod(method));
        return generate(method);
    }

    private void expand(PsiMethod method, PsiCallExpression site) {
        ProgressManager.checkCanceled();
        PsiClass owner = method.getContainingClass();
        boolean virtual = MyPsiUtil.isAbstract(owner) && !method.isConstructor()
                && !method.hasModifierProperty(PsiModifier.STATIC) && !method.hasModifierProperty(PsiModifier.PRIVATE)
                && !method.hasModifierProperty(PsiModifier.FINAL)
                && !(site instanceof PsiMethodCallExpression call
                     && call.getMethodExpression().getQualifierExpression() instanceof PsiSuperExpression);
        PsiMethod target = virtual ? resolve(method, owner, site) : method;
        boolean delegated = target != null && !target.isEquivalentTo(method);
        CallStack parent = currentStack;
        boolean added = target != null && executing.add(target);
        if (target != null && !added && params.isNotAllowRecursion()) {
            stats.cycles++;
            return;
        }
        try {
            enter(createMethod(method), site == null ? method : site);
            if (target == null) return;
            if (delegated) {
                if (!allowed(target)) return;
                enter(createMethod(target), target);
            }
            PsiCodeBlock body = target.getBody();
            if (body != null) body.accept(this);
        } finally {
            if (added) executing.remove(target);
            currentStack = parent;
        }
    }

    private PsiMethod resolve(PsiMethod method, PsiClass owner, PsiCallExpression site) {
        stats.interfaces++;
        MethodFilter manual = params.getInterfaceImplFilter().get(owner.getQualifiedName());
        ReceiverResolver.Binding binding = manual == null
                ? receivers.resolve(site, params.isSmartInterface()) : ReceiverResolver.UNKNOWN;
        PsiClass type = binding.type();
        if (manual instanceof ImplementClassFilter explicit) {
            type = JavaPsiFacade.getInstance(method.getProject()).findClass(explicit.className(),
                    com.intellij.psi.search.GlobalSearchScope.allScope(method.getProject()));
            if (type == null || !(type.isEquivalentTo(owner) || type.isInheritor(owner, true))) {
                stats.noMatch++;
                return null;
            }
        }
        PsiMethod result = binding.reference();
        if (result == null && type != null) {
            result = dispatch.computeIfAbsent(new DispatchKey(type, method), key -> {
                var substitutor = TypeConversionUtil.getSuperClassSubstitutor(owner, key.receiver(), PsiSubstitutor.EMPTY);
                return MethodSignatureUtil.findMethodBySignature(key.receiver(), method.getSignature(substitutor), true);
            });
        } else if (result == null) {
            if (binding.uncertain()) {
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

    @Override public void visitReferenceExpression(PsiReferenceExpression reference) {
        reference.acceptChildren(this);
    }

    @Override public void visitMethodReferenceExpression(PsiMethodReferenceExpression reference) {
        if (reference.resolve() == null) {
            stats.unresolved++;
            stats.referencesUnresolved++;
        }
        reference.acceptChildren(this);
    }

    @Override public void visitCallExpression(PsiCallExpression call) {
        ProgressManager.checkCanceled();
        // Visit qualifiers and arguments exactly once, before their enclosing call.
        call.acceptChildren(this);
        PsiMethod method = call.resolveMethod();
        if (method == null || (params.getMethodFilter().firstRejected(method)
                instanceof local.sequence.legacy151.generator.filters.ProjectOnlyFilter
                && MyPsiUtil.isAbstract(method.getContainingClass()))) {
            PsiMethod local = receivers.localTarget(call, method, params.isSmartInterface());
            if (local != null) method = local;
        }
        if (method == null) {
            if (call instanceof PsiNewExpression n) {
                if (n.getArrayDimensions().length > 0 || n.getArrayInitializer() != null) return;
                PsiClass clazz = PsiUtil.resolveClassInClassTypeOnly(n.getType());
                if (clazz != null && clazz.getConstructors().length == 0 && n.getArgumentList() != null
                        && n.getArgumentList().isEmpty()) return;
            }
            stats.unresolved++;
            return;
        }
        if (!allowed(method)) return;
        if (depth >= params.getMaxDepth() - 1) {
            if (params.isNotAllowRecursion() && executing.contains(method)) {
                stats.cycles++;
                return;
            }
            stats.limit++;
            currentStack.methodCall(createMethod(method)).remember(call);
            stats.nodes++;
            return;
        }
        depth++;
        try {
            expand(method, call);
        } finally {
            depth--;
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
        CallStack parent = currentStack;
        try {
            enter(createMethod(expression), expression);
            expression.acceptChildren(this);
        } finally {
            currentStack = parent;
        }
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

        PsiMethod psiMethod = MyPsiUtil.findEnclosedPsiMethod(expression);

        MethodDescription enclosedMethod = createMethod(psiMethod);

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
