// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.util;

import com.intellij.psi.*;
import java.util.ArrayDeque;
import local.sequence.legacy151.generator.filters.MethodFilter;

public class CallFinder extends JavaElementVisitor {
    private final ArrayDeque<PsiCallExpression> _exprStack = new ArrayDeque<>();

    private int _callsLeft;
    private final MethodFilter _methodFilter;
    private final PsiMethod _psiMethod;
    private PsiElement _psiElement;
    private boolean found = false;

    public CallFinder(int callsLeft, MethodFilter methodFilter, PsiMethod psiMethod) {
        _callsLeft = callsLeft;
        _methodFilter = methodFilter;
        _psiMethod = psiMethod;
    }

    public void visitElement(PsiElement psiElement) {
        if (!found)
            psiElement.acceptChildren(this);
    }

    public void visitReferenceExpression(PsiReferenceExpression psiReferenceExpression) {
        psiReferenceExpression.acceptChildren(this);
    }

    public PsiElement getPsiElement() {
        return _psiElement;
    }

    public void visitCallExpression(PsiCallExpression callExpression) {
        if (!(MyPsiUtil.isComplexCall(callExpression) || MyPsiUtil.isPipeline(callExpression))) {
            PsiMethod psiMethod = callExpression.resolveMethod();
            if (checkCurrentPsiElement(psiMethod, callExpression)) return;
        } else {
            _exprStack.push(callExpression);
        }
        super.visitCallExpression(callExpression);
        if (!found && !_exprStack.isEmpty() && (MyPsiUtil.isPipeline(callExpression) || MyPsiUtil.isComplexCall(callExpression))) {
            PsiCallExpression pop = _exprStack.pop();
            checkCurrentPsiElement(pop.resolveMethod(), pop);
        }
    }

    private boolean checkCurrentPsiElement(PsiMethod psiMethod, PsiElement psiElement) {
//        System.out.println("==> check " + _psiMethod.getName() + " with " + psiElement.getText() + "...");
        if (psiMethod == null)
            return false;
        if (_methodFilter.allow(psiMethod)) {
            _callsLeft--;
            if (psiMethod == _psiMethod) {
                System.out.println("found");
                _psiElement = psiElement;
                found = true;
            }

            if (_callsLeft == 0 && !found) {
                _psiElement = psiElement;
            }
        }
        return found;
    }
}
