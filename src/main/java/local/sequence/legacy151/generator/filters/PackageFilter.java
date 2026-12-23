// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator.filters;

import com.intellij.psi.PsiMethod;
import local.sequence.legacy151.util.MyPsiUtil;

public class PackageFilter implements MethodFilter {
    private String _packageName;
    private boolean _recursive;

    public PackageFilter(String packageName) {
        this(packageName, false);
    }

    public PackageFilter(String packageName, boolean recursive) {
        _packageName = packageName;
        _recursive = recursive;
    }

    public boolean allow(PsiMethod psiMethod) {
        return allowsPackage(MyPsiUtil.getPackageName(psiMethod));
    }

    boolean allowsPackage(String packageName) {
        if(packageName == null)
            return true;
        if (_recursive) {
            return !packageName.equals(_packageName) && !packageName.startsWith(_packageName + ".");
        }
        else {
            return !packageName.equals(_packageName);
        }
    }
}
