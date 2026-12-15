// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator.filters;

import com.intellij.psi.PsiMethod;

public class NoConstructorsFilter implements MethodFilter {
    private boolean _noConstructors = false;

    public NoConstructorsFilter(boolean noConstructors) {
        _noConstructors = noConstructors;
    }

    public boolean isNoConstructors() {
        return _noConstructors;
    }

    public void setNoConstructors(boolean noConstructors) {
        _noConstructors = noConstructors;
    }

    public boolean allow(PsiMethod psiMethod) {
        if(_noConstructors && psiMethod.isConstructor())
            return false;
        return true;
    }
}
