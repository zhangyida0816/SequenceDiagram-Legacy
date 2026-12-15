// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import icons.SequenceLegacy151Icons;
import local.sequence.legacy151.config.SequenceParamsState;
import local.sequence.legacy151.ui.OptionsUI;
import org.jetbrains.annotations.NotNull;

/**
 * Show Sequence generate options dialog.
 */
public class SequenceParamsEditor extends AnAction {

    public SequenceParamsEditor() {
        super("Settings", "Change default settings", SequenceLegacy151Icons.SETTING_ICON);
    }

    public void actionPerformed(@NotNull AnActionEvent event) {
        Project project = event.getProject();
        if (project == null) return;

        OptionsUI.OptionsDialogWrapper dialogWrapper = new OptionsUI.OptionsDialogWrapper(project);
        dialogWrapper.show();
        if (dialogWrapper.isOK()) {
            SequenceParamsState state = SequenceParamsState.getInstance();

            state.callDepth = dialogWrapper.getCallStackDepth();
            state.projectClassesOnly = dialogWrapper.isProjectClassesOnly();
            state.noGetterSetters = dialogWrapper.isNoGetterSetters();
            state.simpleAccessorsOnly = dialogWrapper.simpleAccessorsOnly();
            state.noPrivateMethods = dialogWrapper.isNoPrivateMethods();
            state.noConstructors = dialogWrapper.isNoConstructors();
            state.smartInterface = dialogWrapper.isSmartInterface();

        }
    }

}
