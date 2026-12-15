// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator.filters;

import com.intellij.psi.PsiMethod;
import local.sequence.legacy151.Constants;

public class SingleClassFilter implements MethodFilter {
    private String _className;

    public SingleClassFilter(String className) {
        _className = className;
    }

    public boolean allow(PsiMethod psiMethod) {
        if(_className.equals(Constants.ANONYMOUS_CLASS_NAME) &&
              psiMethod.getContainingClass().getQualifiedName() == null)
            return false;
        if(psiMethod.getContainingClass().getQualifiedName() == null)
            return true;
        if(_className.equals(psiMethod.getContainingClass().getQualifiedName()))
            return false;
        return true;
    }
}
