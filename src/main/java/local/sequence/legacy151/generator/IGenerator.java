// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator;

import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiMethod;

public interface IGenerator {
    CallStack generate(PsiElement psiElement);
}
