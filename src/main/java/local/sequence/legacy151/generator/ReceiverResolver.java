package local.sequence.legacy151.generator;

import com.intellij.psi.*;
import com.intellij.psi.controlFlow.DefUseUtil;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiUtil;
import local.sequence.legacy151.util.MyPsiUtil;
import java.util.*;

// Per generation only. A type alone cannot identify two variables of the same interface.
final class ReceiverResolver {
    record Binding(PsiClass type, PsiMethod reference, boolean uncertain) {}
    static final Binding UNKNOWN = new Binding(null, null, false);
    private static final Binding UNCERTAIN = new Binding(null, null, true);
    private final Map<PsiField, Binding> fields = new HashMap<>();

    Binding resolve(PsiCallExpression site, boolean smart) {
        if (!(site instanceof PsiMethodCallExpression call)) return UNKNOWN;
        PsiExpression receiver = PsiUtil.skipParenthesizedExprDown(call.getMethodExpression().getQualifierExpression());
        if (receiver == null) return UNKNOWN;
        if (receiver instanceof PsiMethodReferenceExpression) return binding(receiver);
        if (receiver instanceof PsiReferenceExpression ref && ref.resolve() instanceof PsiVariable variable) {
            if (variable instanceof PsiField field) {
                if (!smart) return UNKNOWN;
                Binding write = field.hasModifierProperty(PsiModifier.FINAL) ? UNKNOWN : precedingWrite(field, ref, call);
                if (write != UNKNOWN) return write;
                return fields.computeIfAbsent(field, this::fieldBinding);
            }
            PsiMethod enclosing = PsiTreeUtil.getParentOfType(variable, PsiMethod.class);
            if (enclosing != null && enclosing.getBody() != null) {
                PsiElement[] defs = DefUseUtil.getDefs(enclosing.getBody(), variable, ref);
                if (defs.length > 1) return UNCERTAIN;
                if (defs.length == 1) {
                    PsiElement def = defs[0];
                    if (def == variable || def == variable.getNameIdentifier()) {
                        Binding b = binding(variable.getInitializer());
                        if (b != UNKNOWN) return b;
                    } else if (smart) {
                        var assignment = PsiTreeUtil.getParentOfType(def, PsiAssignmentExpression.class, false);
                        if (assignment != null) return binding(assignment.getRExpression());
                    }
                }
            }
        }
        PsiClass declared = PsiUtil.resolveClassInClassTypeOnly(receiver.getType());
        return declared != null && !MyPsiUtil.isAbstract(declared) ? new Binding(declared, null, false) : UNKNOWN;
    }

    // The SDK declaration can be external or unavailable even though the local implementation is known.
    PsiMethod localTarget(PsiCallExpression site, PsiMethod declaration, boolean smart) {
        if (!(site instanceof PsiMethodCallExpression call)) return null;
        Binding binding = resolve(call, smart);
        if (binding.reference() != null) return binding.reference();
        PsiClass type = binding.type();
        if (type == null || MyPsiUtil.isExternal(type)) return null;
        if (declaration != null) {
            PsiMethod actual = type.findMethodBySignature(declaration, true);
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

    private static Binding binding(PsiExpression value) {
        value = PsiUtil.skipParenthesizedExprDown(value);
        if (value instanceof PsiMethodReferenceExpression reference) {
            if (reference.resolve() instanceof PsiMethod method) return new Binding(null, method, false);
            return UNCERTAIN;
        }
        if (value instanceof PsiLambdaExpression) return UNCERTAIN; // The lambda was already visited.
        PsiClass target = created(value);
        return target == null ? UNKNOWN : new Binding(target, null, false);
    }

    // A dominating straight-line write to the very same receiver wins over a declaration.
    // Index writes once per block. Repeated reads of one field in a wide method
    // should not rescan all earlier statements for each call.
    private final Map<PsiCodeBlock, Map<PsiVariable, NavigableMap<Integer, PsiReferenceExpression>>> writes = new HashMap<>();

    private Map<PsiVariable, NavigableMap<Integer, PsiReferenceExpression>> indexWrites(PsiCodeBlock block) {
        var result = new HashMap<PsiVariable, NavigableMap<Integer, PsiReferenceExpression>>();
        for (PsiReferenceExpression use : PsiTreeUtil.findChildrenOfType(block, PsiReferenceExpression.class)) {
            com.intellij.openapi.progress.ProgressManager.checkCanceled();
            if (PsiUtil.isAccessedForWriting(use) && use.resolve() instanceof PsiVariable variable)
                result.computeIfAbsent(variable, v -> new TreeMap<>()).put(use.getTextOffset(), use);
        }
        return result;
    }

    private Binding precedingWrite(PsiField field, PsiReferenceExpression ref, PsiExpression call) {
        PsiStatement statement = PsiTreeUtil.getParentOfType(call, PsiStatement.class);
        if (statement == null || !(statement.getParent() instanceof PsiCodeBlock)) return UNKNOWN;
        PsiExpression qualifier = ref.getQualifierExpression();
        PsiVariable object = qualifier instanceof PsiReferenceExpression q && q.resolve() instanceof PsiVariable v ? v : null;
        if (qualifier != null && !(qualifier instanceof PsiThisExpression) && object == null) return UNKNOWN;
        var index = writes.computeIfAbsent((PsiCodeBlock)statement.getParent(), this::indexWrites);
        var fieldWrites = index.get(field);
        if (fieldWrites == null) return UNKNOWN;
        int before = statement.getTextRange().getStartOffset();
        var last = fieldWrites.lowerEntry(before);
        if (last == null) return UNKNOWN;
        if (object != null) {
            var changes = index.get(object);
            if (changes != null && changes.subMap(last.getKey(), before).size() > 0) return UNCERTAIN;
        }
        PsiReferenceExpression lhs = last.getValue();
        var left = lhs.getQualifierExpression();
        boolean same = object == null ? left == null || left instanceof PsiThisExpression
                : left instanceof PsiReferenceExpression q && q.isReferenceTo(object);
        if (!same || !(lhs.getParent() instanceof PsiAssignmentExpression assignment)
                || !(assignment.getParent() instanceof PsiExpressionStatement st)
                || st.getParent() != statement.getParent()) return UNCERTAIN;
        Binding b = binding(assignment.getRExpression());
        return b == UNKNOWN ? UNCERTAIN : b;
    }

    private Binding fieldBinding(PsiField field) {
        PsiClass target = fieldTarget(field);
        if (target == null) return UNKNOWN;
        if (!field.hasModifierProperty(PsiModifier.FINAL)) {
            for (PsiReference use : com.intellij.psi.search.searches.ReferencesSearch.search(field)) {
                if (use.getElement() instanceof PsiReferenceExpression ref && PsiUtil.isAccessedForWriting(ref)
                        && !PsiTreeUtil.isAncestor(field.getContainingClass(), ref, false)) return UNCERTAIN;
            }
        }
        return new Binding(target, null, false);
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
