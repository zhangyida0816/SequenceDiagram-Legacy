// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator.filters;

import com.intellij.psi.PsiMethod;

/**
 * &copy; fanhuagang@gmail.com
 * Created by van on 18/10/2016.
 */
public class ImplementClassFilter extends SingleClassFilter {
    public ImplementClassFilter(String className) {
        super(className);
    }

    @Override
    public boolean allow(PsiMethod psiMethod) {
        return !super.allow(psiMethod);
    }
}
