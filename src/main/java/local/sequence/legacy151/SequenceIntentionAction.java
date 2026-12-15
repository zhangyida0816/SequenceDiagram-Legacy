// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151;

import com.intellij.codeInsight.intention.PsiElementBaseIntentionAction;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.util.IncorrectOperationException;
import local.sequence.legacy151.config.SequenceParamsState;
import local.sequence.legacy151.generator.SequenceParams;
import local.sequence.legacy151.generator.filters.NoConstructorsFilter;
import local.sequence.legacy151.generator.filters.NoGetterSetterFilter;
import local.sequence.legacy151.generator.filters.NoPrivateMethodsFilter;
import local.sequence.legacy151.generator.filters.ProjectOnlyFilter;
import org.jetbrains.annotations.NotNull;

public class SequenceIntentionAction extends PsiElementBaseIntentionAction {
    public SequenceIntentionAction() {
    }

    @Override
    public
    @NotNull String getText() {
        return "Generate sequence diagram (Legacy 1.5.1)";
    }

    @Override
    public @NotNull String getFamilyName() {
        return "SequenceDiagram Legacy 1.5.1";
    }

    @Override
    public boolean isAvailable(@NotNull Project project, Editor editor, @NotNull PsiElement element) {
        return true;
    }

    @Override
    public void invoke(@NotNull Project project, Editor editor, @NotNull PsiElement element) throws IncorrectOperationException {
        ApplicationManager.getApplication().invokeLater(() -> {
            SequenceService plugin = project.getService(SequenceService.class);

            SequenceParamsState state = SequenceParamsState.getInstance();

            SequenceParams params = new SequenceParams();
            params.setMaxDepth(state.callDepth);
            params.setSmartInterface(state.smartInterface);
            params.getMethodFilter().addFilter(new ProjectOnlyFilter(state.projectClassesOnly));
            params.getMethodFilter().addFilter(new NoGetterSetterFilter(state.noGetterSetters));
            params.getMethodFilter().addFilter(new NoPrivateMethodsFilter(state.noPrivateMethods));
            params.getMethodFilter().addFilter(new NoConstructorsFilter(state.noConstructors));

            plugin.showSequence(params, element.getParent());
        });
    }
}
