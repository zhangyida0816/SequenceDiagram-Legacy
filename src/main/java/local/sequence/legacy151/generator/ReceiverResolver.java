package local.sequence.legacy151.generator;

import com.intellij.psi.*;
import com.intellij.psi.controlFlow.DefUseUtil;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiUtil;
import local.sequence.legacy151.util.MyPsiUtil;
import java.util.*;

// Per generation only. A type alone cannot identify two variables of the same interface.
final class ReceiverResolver {
    private final Map<PsiField, Optional<PsiClass>> fields = new HashMap<>();

    PsiClass resolve(PsiCallExpression site, boolean smart) {
        if (!(site instanceof PsiMethodCallExpression call)) return null;
        PsiExpression receiver = PsiUtil.skipParenthesizedExprDown(call.getMethodExpression().getQualifierExpression());
        if (receiver == null) return null;
        PsiClass declared = PsiUtil.resolveClassInClassTypeOnly(receiver.getType());
        if (declared != null && !MyPsiUtil.isAbstract(declared)) return declared;
        if (!(receiver instanceof PsiReferenceExpression ref) || !(ref.resolve() instanceof PsiVariable variable)) return null;
        if (variable instanceof PsiField field) {
            if (!smart) return null;
            return fields.computeIfAbsent(field, f -> Optional.ofNullable(fieldTarget(f))).orElse(null);
        }
        // Keep the original local-new inference even when Smart Interface is off.
        PsiMethod enclosing = PsiTreeUtil.getParentOfType(variable, PsiMethod.class);
        if (enclosing == null || enclosing.getBody() == null) return null;
        PsiElement[] defs = DefUseUtil.getDefs(enclosing.getBody(), variable, ref);
        if (defs.length != 1) return null;
        PsiElement definition = defs[0];
        if (definition == variable || definition == variable.getNameIdentifier()) return created(variable.getInitializer());
        if (!smart) return null;
        PsiAssignmentExpression assignment = PsiTreeUtil.getParentOfType(definition, PsiAssignmentExpression.class, false);
        return assignment == null ? null : created(assignment.getRExpression());
    }

    private static PsiClass created(PsiExpression value) {
        if (!(PsiUtil.skipParenthesizedExprDown(value) instanceof PsiNewExpression init)) return null;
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
