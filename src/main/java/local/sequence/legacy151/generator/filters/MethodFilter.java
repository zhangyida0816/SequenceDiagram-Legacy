// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator.filters;

import com.intellij.psi.PsiMethod;

public interface MethodFilter {
    boolean allow(PsiMethod psiMethod);
}
