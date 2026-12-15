// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram.app.actions;

import local.sequence.legacy151.diagram.Model;
import local.sequence.legacy151.diagram.app.Sequence;

import javax.swing.*;
import java.io.File;

public class SaveAsAction extends ModifiedEnabledAction {

    public SaveAsAction(Model model) {
        super("SaveAsAction", model);
    }

    public boolean doIt() {
        final JFileChooser chooser = new JFileChooser();
        chooser.setDialogType(JFileChooser.SAVE_DIALOG);
        chooser.setDialogTitle(getResource("dialogTitle"));

        int returnVal = chooser.showSaveDialog(Sequence.getInstance());
        if(returnVal == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            return getModel().writeToFile(file);
        } else {
            return false;
        }
    }
}
