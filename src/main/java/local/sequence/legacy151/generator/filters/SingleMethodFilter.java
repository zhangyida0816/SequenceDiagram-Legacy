// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator.filters;

import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiMethod;
import local.sequence.legacy151.Constants;
import local.sequence.legacy151.util.MyPsiUtil;

import java.util.List;

public class SingleMethodFilter implements MethodFilter {
    private String _className;
    private String _methodName;
    private List<String> _argTypes;

    public SingleMethodFilter(String className, String methodName, List<String> argTypes) {
        _className = className;
        _methodName = methodName;
        _argTypes = argTypes;
    }

    public boolean allow(PsiMethod psiMethod) {
        PsiClass containingClass = psiMethod.getContainingClass();
        if(isSameClass(containingClass) && MyPsiUtil.isMethod(psiMethod, _methodName, _argTypes))
            return false;
        return true;
    }

    boolean allowsMethod(String className, String methodName, List<String> argTypes) {
        return !_className.equals(className) || !_methodName.equals(methodName) || !_argTypes.equals(argTypes);
    }

    private boolean isSameClass(PsiClass containingClass) {
        return _className.equals(Constants.ANONYMOUS_CLASS_NAME) &&
              containingClass.getQualifiedName() == null ||
              _className.equals(local.sequence.legacy151.generator.ClassDescription.identity(containingClass));
    }
}
