// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator.filters;

import com.intellij.psi.PsiMethod;
import local.sequence.legacy151.util.MyPsiUtil;

public class ProjectOnlyFilter implements MethodFilter {
    private boolean _projectClasssesOnly = true;

    public ProjectOnlyFilter(boolean projectClasssesOnly) {
        _projectClasssesOnly = projectClasssesOnly;
    }

    public boolean isProjectClasssesOnly() {
        return _projectClasssesOnly;
    }

    public void setProjectClasssesOnly(boolean projectClasssesOnly) {
        _projectClasssesOnly = projectClasssesOnly;
    }

    public boolean allow(PsiMethod psiMethod) {
        if(_projectClasssesOnly && isInProject(psiMethod))
            return false;
        return true;
    }

    private boolean isInProject(PsiMethod psiMethod) {
        return MyPsiUtil.isInJarFileSystem(psiMethod) || MyPsiUtil.isInClassFile(psiMethod);
    }

}
