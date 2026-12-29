package local.sequence.legacy151.generator;

import com.intellij.openapi.progress.ProgressManager;
import com.intellij.psi.*;
import com.intellij.psi.search.searches.OverridingMethodsSearch;
import com.intellij.psi.util.MethodSignatureUtil;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiUtil;
import com.intellij.psi.util.TypeConversionUtil;
import local.sequence.legacy151.util.MyPsiUtil;

import java.util.*;
import java.util.function.Function;

/**
 * Per diagram. The generator visits Java expressions in evaluation order.
 * A binding belongs to an object, not to a declaration. Aliases share that
 * object's fields, but different calls get fresh locals and expression values.
 */
final class ReceiverResolver {
    static final Binding UNKNOWN = new Binding(null, null);
    static final Binding UNCERTAIN = new Binding(null, null);

    static final class Binding {
        private final PsiClass type;
        private final PsiElement origin;
        private Binding captured;
        private Frame closure;
        private Binding outer;
        private Map<PsiVariable, Binding> capturedLocals;

        Binding forOwner(PsiClass owner) {
            if (owner == null) return this;
            for (Binding b = this; b != null; b = b.outer) {
                if (b.type != null && (b.type.isEquivalentTo(owner) || b.type.isInheritor(owner, true))) return b;
            }
            return this;
        }
        private Map<PsiField, Binding> fields;
        private Map<Integer, Binding> elements;
        private boolean escaped;

        Binding(PsiClass type, PsiElement origin) {
            this.type = type;
            this.origin = origin;
        }

        PsiClass type() { return type; }
        boolean uncertain() { return this == UNCERTAIN; }
        PsiFunctionalExpression function() {
            return origin instanceof PsiFunctionalExpression f ? f : null;
        }

        boolean matches(PsiMethod invoked) {
            if (function() == null || invoked == null || !invoked.hasModifierProperty(PsiModifier.ABSTRACT))
                return false;
            var sam = LambdaUtil.getFunctionalInterfaceMethod(function().getFunctionalInterfaceType());
            return sam != null && (sam.isEquivalentTo(invoked) || MethodSignatureUtil.isSuperMethod(invoked, sam)
                    || MethodSignatureUtil.isSuperMethod(sam, invoked));
        }

        private boolean known() { return this != UNKNOWN && this != UNCERTAIN; }

        // Each evaluated new expression has its own identity. A factory can allocate
        // both ends of a decorator chain at the same PSI site. Aliases reuse this binding.
        private Object key() {
            return origin == null && type != null ? type : this;
        }
    }

    record CallContext(Object receiver, List<Object> arguments) {}
    record Callback(PsiMethod method, Binding receiver, int argumentOffset) {}
    private record DispatchKey(PsiClass receiver, PsiMethod declaration) {}
    private final Map<DispatchKey, PsiMethod> dispatch = new HashMap<>();
    private final Map<PsiMethod, Boolean> overridable = new HashMap<>();
    private final Map<PsiField, Binding> inferred = new HashMap<>();
    private final Binding globals = new Binding(null, null);
    private final boolean smart;

    ReceiverResolver(boolean smart) { this.smart = smart; }

    PsiMethod implementation(PsiClass type, PsiMethod declaration) {
        PsiClass owner = declaration.getContainingClass();
        if (owner == null || type == null || type.isEquivalentTo(owner)) return declaration;
        if (!type.isInheritor(owner, true)) return null;
        return dispatch.computeIfAbsent(new DispatchKey(type, declaration), key -> {
            var subst = TypeConversionUtil.getSuperClassSubstitutor(owner, type, PsiSubstitutor.EMPTY);
            return MethodSignatureUtil.findMethodBySignature(type, declaration.getSignature(subst), true);
        });
    }

    static boolean virtual(PsiMethod method) {
        return !method.isConstructor() && !method.hasModifierProperty(PsiModifier.STATIC)
                && !method.hasModifierProperty(PsiModifier.PRIVATE) && !method.hasModifierProperty(PsiModifier.FINAL);
    }

    boolean hasOverrides(PsiMethod method) {
        PsiClass owner = method.getContainingClass();
        if (owner == null || owner.hasModifierProperty(PsiModifier.FINAL) || MyPsiUtil.isExternal(owner)) return false;
        return overridable.computeIfAbsent(method, m -> OverridingMethodsSearch.search(m, true).findFirst() != null);
    }

    Callback callback(Binding receiver, PsiMethod invoked, PsiCallExpression site, Frame caller,
                      Function<PsiClass, PsiMethod> implicitConstructor) {
        if (!(receiver.function() instanceof PsiMethodReferenceExpression ref) || !receiver.matches(invoked)) return null;
        PsiElement resolved = ref.resolve();
        PsiMethod method = resolved instanceof PsiMethod m ? m : null;
        if (method == null && ref.isConstructor()) {
            PsiClass type = resolved instanceof PsiClass c ? c : ref.getQualifierType() == null ? null
                    : PsiUtil.resolveClassInClassTypeOnly(ref.getQualifierType().getType());
            if (type != null && type.getConstructors().length == 0) method = implicitConstructor.apply(type);
        }
        if (method == null) return null;
        if (method.isConstructor()) return new Callback(method, new Binding(method.getContainingClass(), site), 0);
        if (method.hasModifierProperty(PsiModifier.STATIC)) return new Callback(method, UNKNOWN, 0);
        boolean unbound = PsiMethodReferenceUtil.isStaticallyReferenced(ref);
        Binding self = receiver.captured;
        if (unbound) {
            if (site == null || site.getArgumentList() == null || site.getArgumentList().isEmpty()) return null;
            self = value(site.getArgumentList().getExpressions()[0], caller);
        }
        if (virtual(method) && !(ref.getQualifierExpression() instanceof PsiSuperExpression)) {
            if (self.uncertain() || self.type() == null && hasOverrides(method)) return null;
            PsiMethod override = implementation(self.type(), method);
            if (override != null && (MethodSignatureUtil.isSuperMethod(method, override)
                    || method.hasModifierProperty(PsiModifier.ABSTRACT))) method = override;
        }
        return new Callback(method, self, unbound ? 1 : 0);
    }

    static final class Frame {
        final Binding self;
        final boolean conditional;
        final Map<PsiVariable, Binding> locals = new HashMap<>();
        final Map<PsiExpression, Binding> values = new HashMap<>();
        private final List<Object> arguments = new ArrayList<>();
        private Binding returned;

        Frame(Binding self, boolean conditional) {
            this.self = self;
            this.conditional = conditional;
        }
        CallContext context() { return new CallContext(self.key(), List.copyOf(arguments)); }
        void returned(Binding value) {
            // Do not join distinct objects just because their declared type is the same.
            if (returned == null) returned = value;
            else if (returned != value) {
                if (returned.type() != null && returned.type().isEquivalentTo(value.type()))
                    returned = new Binding(value.type(), null);
                else returned = UNCERTAIN;
            }
        }
        Binding result() { return returned == null ? UNKNOWN : returned; }
    }

    Frame frame(PsiParameterList parameters, Binding self, PsiCallExpression site, Frame caller, int offset) {
        Frame next = new Frame(self, caller.conditional || conditional(site));
        if (self.capturedLocals != null) next.locals.putAll(self.capturedLocals);
        if (site == null || site.getArgumentList() == null || parameters.isEmpty()) return next;
        PsiParameter[] formal = parameters.getParameters();
        PsiExpression[] values = site.getArgumentList().getExpressions();
        for (int i = 0; i < formal.length; i++) {
            var p = formal[i];
            if (p.getType() instanceof PsiPrimitiveType) continue;
            int index = i + offset;
            Binding arg;
            if (p.isVarArgs() && !(values.length == index + 1 && values[index].getType() instanceof PsiArrayType
                    && p.getType().isAssignableFrom(values[index].getType()))) {
                arg = array(values, index, site, caller);
            } else if (index < values.length) arg = value(values[index], caller);
            else arg = UNKNOWN;
            next.locals.put(p, arg);
            next.arguments.add(arg.key());
        }
        return next;
    }

    Frame lambdaFrame(Binding binding, PsiCallExpression site, Frame caller) {
        var lambda = (PsiLambdaExpression)binding.function();
        var next = frame(lambda.getParameterList(), binding.closure.self, site, caller, 0);
        binding.closure.locals.forEach(next.locals::putIfAbsent);
        return next;
    }

    Binding resolve(PsiCallExpression site, Frame frame) {
        if (site instanceof PsiNewExpression fresh) return value(fresh, frame);
        if (!(site instanceof PsiMethodCallExpression call)) return UNKNOWN;
        PsiExpression receiver = PsiUtil.skipParenthesizedExprDown(call.getMethodExpression().getQualifierExpression());
        if (receiver == null || receiver instanceof PsiSuperExpression) return frame.self;
        return value(receiver, frame);
    }

    // Save an evaluated expression before visiting the next argument. Re-reading
    // a field or method reference later could otherwise change its captured object.
    Binding value(PsiExpression expression, Frame frame) {
        if (expression == null) return UNKNOWN;
        Binding known = frame.values.get(expression);
        if (known != null) return known;
        Binding result = evaluate(expression, frame);
        frame.values.put(expression, result);
        return result;
    }

    private Binding evaluate(PsiExpression expression, Frame frame) {
        if (expression instanceof PsiParenthesizedExpression p) return value(p.getExpression(), frame);
        if (expression instanceof PsiTypeCastExpression cast) return value(cast.getOperand(), frame);
        if (expression instanceof PsiThisExpression self) {
            if (self.getQualifier() == null) return frame.self;
            if (self.getQualifier().resolve() instanceof PsiClass owner) {
                Binding outer = frame.self.forOwner(owner);
                if (outer.type() != null && outer.type().isEquivalentTo(owner)) return outer;
            }
            return UNKNOWN;
        }
        if (expression instanceof PsiSuperExpression) return frame.self;
        if (expression instanceof PsiFunctionalExpression fn) {
            var result = new Binding(null, fn);
            if (fn instanceof PsiMethodReferenceExpression ref)
                result.captured = value(ref.getQualifierExpression(), frame);
            else result.closure = frame;
            return result;
        }
        if (expression instanceof PsiNewExpression init) {
            if (init.getArrayInitializer() != null) return value(init.getArrayInitializer(), frame);
            var type = created(init);
            var instance = new Binding(type, init);
            if (type != null && !type.hasModifierProperty(PsiModifier.STATIC)) {
                if (type instanceof PsiAnonymousClass || PsiUtil.isLocalClass(type)) {
                    instance.outer = frame.self;
                    instance.capturedLocals = new HashMap<>(frame.locals);
                } else if (type.getContainingClass() != null) {
                    instance.outer = init.getQualifier() == null ? frame.self.forOwner(type.getContainingClass())
                            : value(init.getQualifier(), frame);
                }
            }
            return instance;
        }
        if (expression instanceof PsiArrayInitializerExpression a) return array(a.getInitializers(), 0, a, frame);
        if (expression instanceof PsiArrayAccessExpression a) {
            Binding array = value(a.getArrayExpression(), frame);
            Integer index = index(a);
            if (array.elements == null || index == null) return UNCERTAIN;
            return array.elements.getOrDefault(index, UNCERTAIN);
        }
        if (expression instanceof PsiAssignmentExpression a) return value(a.getRExpression(), frame);
        if (expression instanceof PsiConditionalExpression choice) {
            Binding left = value(choice.getThenExpression(), frame);
            Binding right = value(choice.getElseExpression(), frame);
            return left == right ? left : UNCERTAIN;
        }
        if (!(expression instanceof PsiReferenceExpression ref) || !(ref.resolve() instanceof PsiVariable variable))
            return UNKNOWN;
        if (variable instanceof PsiField field) return readField(owner(field, ref, frame), field);
        return frame.locals.getOrDefault(variable, UNKNOWN);
    }

    private Binding array(PsiExpression[] items, int offset, PsiElement origin, Frame frame) {
        var array = new Binding(null, origin);
        array.elements = new HashMap<>();
        for (int i = offset; i < items.length; i++) {
            ProgressManager.checkCanceled();
            array.elements.put(i - offset, value(items[i], frame));
        }
        return array;
    }

    private static Integer index(PsiArrayAccessExpression expression) {
        var i = expression.getIndexExpression();
        if (i == null) return null;
        Object constant = JavaPsiFacade.getInstance(i.getProject()).getConstantEvaluationHelper()
                .computeConstantExpression(i);
        return constant instanceof Integer n && n >= 0 ? n : null;
    }

    private Binding owner(PsiField field, PsiReferenceExpression ref, Frame frame) {
        if (field.hasModifierProperty(PsiModifier.STATIC)) return globals;
        PsiExpression qualifier = ref.getQualifierExpression();
        return qualifier == null ? frame.self.forOwner(field.getContainingClass()) : value(qualifier, frame);
    }

    private Binding readField(Binding owner, PsiField field) {
        if (owner.fields != null && owner.fields.containsKey(field)) return owner.fields.get(field);
        if (owner.uncertain() || owner.escaped && !field.hasModifierProperty(PsiModifier.FINAL)) return UNCERTAIN;
        if (!smart) return UNKNOWN;
        Binding template = inferred.computeIfAbsent(field, this::fieldBinding);
        if (template.type() == null || !owner.known()) return template;
        // The same declaration on two instances must not share mutable state.
        var initial = new Binding(template.type(), field);
        setField(owner, field, initial);
        return initial;
    }

    private record Snapshot(Map<PsiField, Binding> fields, Map<Integer, Binding> elements, boolean escaped) {}
    private final Deque<Map<Binding, Snapshot>> previews = new ArrayDeque<>();

    void beginPreview() { previews.push(new IdentityHashMap<>()); }

    private void beforeMutation(Binding object) {
        if (!previews.isEmpty()) previews.peek().computeIfAbsent(object, b -> new Snapshot(
                b.fields == null ? null : new HashMap<>(b.fields),
                b.elements == null ? null : new HashMap<>(b.elements), b.escaped));
    }

    void endPreview() {
        previews.pop().forEach((b, snapshot) -> {
            b.fields = snapshot.fields();
            b.elements = snapshot.elements();
            b.escaped = snapshot.escaped();
        });
    }

    private void setField(Binding owner, PsiField field, Binding value) {
        if (!owner.known()) return;
        beforeMutation(owner);
        if (owner.fields == null) owner.fields = new HashMap<>();
        owner.fields.put(field, value);
    }

    void initialize(PsiField field, Frame frame) {
        setField(frame.self, field, value(field.getInitializer(), frame));
    }

    void assign(PsiAssignmentExpression write, Frame frame) {
        var lhs = PsiUtil.skipParenthesizedExprDown(write.getLExpression());
        Binding result = value(write.getRExpression(), frame);
        boolean branch = conditional(write);
        if (lhs instanceof PsiArrayAccessExpression a) {
            Binding array = value(a.getArrayExpression(), frame);
            if (!array.known()) return;
            beforeMutation(array);
            Integer index = index(a);
            if (index == null) array.elements = null;
            else {
                if (array.elements == null) array.elements = new HashMap<>();
                array.elements.put(index, branch || frame.conditional ? UNCERTAIN : result);
            }
        } else if (lhs instanceof PsiReferenceExpression ref && ref.resolve() instanceof PsiVariable variable) {
            if (variable instanceof PsiField field) {
                // A holder passed as an argument may escape or alias another parameter.
                var q = PsiUtil.skipParenthesizedExprDown(ref.getQualifierExpression());
                boolean indirect = q instanceof PsiReferenceExpression r && r.resolve() instanceof PsiParameter;
                setField(owner(field, ref, frame), field, branch || frame.conditional || indirect ? UNCERTAIN : result);
            } else frame.locals.put(variable, branch ? UNCERTAIN : result);
        }
    }

    private static boolean conditional(PsiElement site) {
        if (site == null) return false;
        for (PsiElement p = site.getParent(); p != null; p = p.getParent()) {
            if (p instanceof PsiMethod || p instanceof PsiLambdaExpression || p instanceof PsiClass) return false;
            if (p instanceof PsiIfStatement || p instanceof PsiLoopStatement || p instanceof PsiConditionalExpression
                    || p instanceof PsiSwitchBlock || p instanceof PsiTryStatement) return true;
            if (p instanceof PsiPolyadicExpression poly && (poly.getOperationTokenType() == JavaTokenType.ANDAND
                    || poly.getOperationTokenType() == JavaTokenType.OROR)) return true;
        }
        return false;
    }

    private void invalidate(Binding binding) {
        if (!binding.known()) return;
        var pending = new ArrayDeque<Binding>();
        var seen = Collections.newSetFromMap(new IdentityHashMap<Binding, Boolean>());
        pending.add(binding);
        while (!pending.isEmpty()) {
            ProgressManager.checkCanceled();
            Binding b = pending.removeFirst();
            if (!b.known() || !seen.add(b)) continue;
            beforeMutation(b);
            b.escaped = true;
            if (b.captured != null) pending.add(b.captured);
            if (b.outer != null) pending.add(b.outer);
            if (b.capturedLocals != null) pending.addAll(b.capturedLocals.values());
            if (b.closure != null && b.function() instanceof PsiLambdaExpression lambda) {
                // Invalidate only the objects a deferred closure actually references.
                for (var ref : PsiTreeUtil.findChildrenOfType(lambda, PsiReferenceExpression.class)) {
                    var target = ref.resolve();
                    if (target instanceof PsiLocalVariable || target instanceof PsiParameter)
                        pending.add(b.closure.locals.getOrDefault(target, UNKNOWN));
                    else if (ref.getQualifierExpression() == null && target instanceof PsiMember member)
                        pending.add(member.hasModifierProperty(PsiModifier.STATIC) ? globals : b.closure.self);
                }
            }
            if (b.fields != null) {
                pending.addAll(b.fields.values());
                b.fields.replaceAll((field, old) ->
                        field.hasModifierProperty(PsiModifier.FINAL) ? old : UNCERTAIN);
            }
            if (b.elements != null) {
                pending.addAll(b.elements.values());
                b.elements.clear();
            }
        }
    }

    // When expansion was impossible (unresolved, filtered, limit, external),
    // an escaped mutable object must not silently keep a previously inferred value.
    void skipped(PsiCallExpression call, Frame frame) {
        if (call == null) return;
        if (call.getArgumentList() != null) {
            for (PsiExpression arg : call.getArgumentList().getExpressions()) invalidate(value(arg, frame));
        }
        if (call instanceof PsiMethodCallExpression m) {
            PsiMethod method = m.resolveMethod();
            if (method == null || !method.hasModifierProperty(PsiModifier.STATIC))
                invalidate(resolve(call, frame));
            if (method == null || !MyPsiUtil.isExternal(method)) invalidate(globals);
        }
    }

    // A filtered property may still supply the receiver of the next call.
    void accessor(PsiMethod method, PsiCallExpression call, Frame frame) {
        if (method.getBody() == null || method.getBody().getStatementCount() != 1) {
            skipped(call, frame);
            return;
        }
        PsiStatement statement = method.getBody().getStatements()[0];
        Frame property = frame(method.getParameterList(), resolve(call, frame), call, frame, 0);
        if (statement instanceof PsiReturnStatement r && r.getReturnValue() instanceof PsiReferenceExpression ref)
            frame.values.put(call, value(ref, property));
        else if (statement instanceof PsiExpressionStatement e && e.getExpression() instanceof PsiAssignmentExpression write)
            assign(write, property);
        else skipped(call, frame);
    }

    // The SDK declaration can be external or unavailable even though the local implementation is known.
    PsiMethod localTarget(PsiCallExpression site, PsiMethod declaration, Frame frame) {
        if (!(site instanceof PsiMethodCallExpression call)) return null;
        Binding binding = resolve(call, frame);

        PsiClass type = binding.type();
        if (type == null || MyPsiUtil.isExternal(type)) return null;
        if (declaration != null) {
            PsiMethod actual = implementation(type, declaration);
            return actual != null && !actual.isEquivalentTo(declaration) ? actual : null;
        }
        if (!(type instanceof PsiAnonymousClass)) return null;
        String name = call.getMethodExpression().getReferenceName();
        if (name == null) return null;
        PsiMethod unique = null;
        for (PsiMethod candidate : type.findMethodsByName(name, false)) {
            if (candidate.getParameterList().getParametersCount() != call.getArgumentList().getExpressionCount()) continue;
            if (unique != null) return null;
            unique = candidate;
        }
        return unique;
    }

    private Binding fieldBinding(PsiField field) {
        PsiClass target = fieldTarget(field);
        if (target == null) return UNKNOWN;
        if (!field.hasModifierProperty(PsiModifier.FINAL)) {
            // Query.iterator() is scheduled for removal in newer IDEA versions.
            // Processor false short-circuits the search at the same first uncertain write.
            boolean allStable = com.intellij.psi.search.searches.ReferencesSearch.search(field).forEach(use -> {
                ProgressManager.checkCanceled();
                return !(use.getElement() instanceof PsiReferenceExpression ref && PsiUtil.isAccessedForWriting(ref)
                        && !PsiTreeUtil.isAncestor(field.getContainingClass(), ref, false));
            });
            if (!allStable) return UNCERTAIN;
        }
        return new Binding(target, field);
    }

    private static PsiClass created(PsiExpression value) {
        if (!(PsiUtil.skipParenthesizedExprDown(value) instanceof PsiNewExpression init)) return null;
        if (init.getAnonymousClass() != null) return init.getAnonymousClass();
        return PsiUtil.resolveClassInClassTypeOnly(init.getType());
    }

    private static PsiClass fieldTarget(PsiField field) {
        PsiClass owner = field.getContainingClass();
        if (owner == null || MyPsiUtil.isExternal(owner)) return null;
        PsiClass target = created(field.getInitializer());
        Set<PsiMethod> constructors = new HashSet<>();
        for (PsiAssignmentExpression assignment : PsiTreeUtil.findChildrenOfType(owner, PsiAssignmentExpression.class)) {
            if (!(assignment.getLExpression() instanceof PsiReferenceExpression ref) || !ref.isReferenceTo(field)) continue;
            PsiMethod method = PsiTreeUtil.getParentOfType(assignment, PsiMethod.class);
            if (ref.getQualifierExpression() != null && !(ref.getQualifierExpression() instanceof PsiThisExpression)) return null;
            if (method == null || !method.isConstructor() || method.getContainingClass() != owner
                    || !(assignment.getParent() instanceof PsiExpressionStatement statement)
                    || statement.getParent() != method.getBody()) return null;
            PsiClass assigned = created(assignment.getRExpression());
            if (assigned == null || (target != null && !assigned.isEquivalentTo(target))) return null;
            target = assigned;
            constructors.add(method);
        }
        if (field.getInitializer() == null && constructors.size() != owner.getConstructors().length) return null;
        return target;
    }
}
