// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator.filters;

import com.intellij.psi.PsiMethod;

public class NoPrivateMethodsFilter implements MethodFilter {
    private boolean _noPrivateMethods = false;

    public NoPrivateMethodsFilter(boolean noPrivateMethods) {
        _noPrivateMethods = noPrivateMethods;
    }

    public boolean isNoPrivateMethods() {
        return _noPrivateMethods;
    }

    public void setNoPrivateMethods(boolean noPrivateMethods) {
        _noPrivateMethods = noPrivateMethods;
    }

    public boolean allow(PsiMethod psiMethod) {
        if(_noPrivateMethods && isPrivateMethod(psiMethod))
            return false;
        return true;
    }

    private boolean isPrivateMethod(PsiMethod psiMethod) {
        return psiMethod.getModifierList().hasModifierProperty("private");
    }

}
