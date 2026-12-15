// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.util;

import com.intellij.psi.*;
import local.sequence.legacy151.generator.filters.MethodFilter;

public class CallFinder extends JavaElementVisitor {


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

    @Override public void visitCallExpression(PsiCallExpression call) {
        call.acceptChildren(this);
        if (found) return;
        PsiMethod target = call.resolveMethod();
        if (target == null || !_methodFilter.allow(target)) return;
        _callsLeft--;
        if (_psiMethod.isEquivalentTo(target)) {
            if (_psiElement == null || _callsLeft == 0) _psiElement = call;
            found = _callsLeft == 0;
        }
    }
}
