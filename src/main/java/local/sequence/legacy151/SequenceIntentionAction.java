// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151;

import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.util.IncorrectOperationException;
import local.sequence.legacy151.generator.SequenceParams;
import org.jetbrains.annotations.NotNull;

public class SequenceIntentionAction extends PsiElementBaseIntentionAction {
    public SequenceIntentionAction() {
    }

    @Override
    public
    @NotNull String getText() {
        return "Generate sequence diagram (Legacy 1.5.3)";
    }

    @Override
    public @NotNull String getFamilyName() {
        return "SequenceDiagram Legacy 1.5.3";
    }

    @Override
    public boolean isAvailable(@NotNull Project project, Editor editor, @NotNull PsiElement element) {
        return true;
    }

    @Override
    public void invoke(@NotNull Project project, Editor editor, @NotNull PsiElement element) throws IncorrectOperationException {
        ApplicationManager.getApplication().invokeLater(() -> {
            SequenceService plugin = project.getService(SequenceService.class);

            SequenceParams params = SequenceParams.fromSettings();

            plugin.showSequence(params, element.getParent());
        });
    }
}
