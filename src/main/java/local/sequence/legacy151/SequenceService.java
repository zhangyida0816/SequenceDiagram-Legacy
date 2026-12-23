// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151;

import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import local.sequence.legacy151.diagram.ModelTextListener;
import local.sequence.legacy151.generator.SequenceParams;
import org.jetbrains.annotations.NotNull;

/**
 * &copy; fanhuagang@gmail.com
 * Created by van on 2020/2/23.
 */
public interface SequenceService {
    String PLUGIN_NAME = "SequenceDiagram Legacy 1.5.6.2";

    static SequenceService getInstance(@NotNull Project project) {
        return project.getService(SequenceService.class);
    }

    void showSequence(SequenceParams params, PsiElement psiElement);

}
