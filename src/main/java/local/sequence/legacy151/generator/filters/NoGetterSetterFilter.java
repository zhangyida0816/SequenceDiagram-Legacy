// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator.filters;

import com.intellij.psi.*;
import com.intellij.psi.util.PropertyUtil;

public class NoGetterSetterFilter implements MethodFilter {
    private boolean _noGetterSetters = true;

    private final boolean simpleOnly;

    public NoGetterSetterFilter(boolean noGetterSetters) {
        this(noGetterSetters, false);
    }

    public NoGetterSetterFilter(boolean noGetterSetters, boolean simpleOnly) {
        this.simpleOnly = simpleOnly;
        _noGetterSetters = noGetterSetters;
    }

    public boolean isNoGetterSetters() {
        return _noGetterSetters;
    }

    public void setNoGetterSetters(boolean noGetterSetters) {
        _noGetterSetters = noGetterSetters;
    }

    public boolean allow(PsiMethod psiMethod) {
        if (_noGetterSetters && isGetterSetter(psiMethod) && (!simpleOnly || directFieldAccess(psiMethod)))
            return false;
        return true;
    }

    private static boolean directFieldAccess(PsiMethod method) {
        PsiCodeBlock body = method.getBody();
        if (body == null || body.getStatementCount() != 1) return false;
        PsiStatement statement = body.getStatements()[0];
        if (statement instanceof PsiReturnStatement r) return ownField(r.getReturnValue());
        return statement instanceof PsiExpressionStatement e
                && e.getExpression() instanceof PsiAssignmentExpression a
                && a.getOperationTokenType() == JavaTokenType.EQ && ownField(a.getLExpression())
                && a.getRExpression() instanceof PsiReferenceExpression value
                && method.getParameterList().getParametersCount() == 1
                && value.isReferenceTo(method.getParameterList().getParameters()[0]);
    }

    private static boolean ownField(PsiExpression e) {
        return e instanceof PsiReferenceExpression ref && ref.resolve() instanceof PsiField
                && (ref.getQualifierExpression() == null || ref.getQualifierExpression() instanceof PsiThisExpression);
    }

    private boolean isGetterSetter(PsiMethod psiMethod) {
        return PropertyUtil.isSimplePropertyGetter(psiMethod) ||
              PropertyUtil.isSimplePropertySetter(psiMethod);
    }
}
