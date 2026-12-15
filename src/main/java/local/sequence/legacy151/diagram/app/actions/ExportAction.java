// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram.app.actions;

import local.sequence.legacy151.diagram.Display;
import local.sequence.legacy151.diagram.app.Sequence;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;

public class ExportAction extends SequenceAction {

    private Display _display = null;

    public ExportAction(Display display) {
        super("ExportAction", true);
        _display = display;
    }

    public void actionPerformed(ActionEvent e) {
        final JFileChooser chooser = new JFileChooser();
        chooser.setDialogType(JFileChooser.SAVE_DIALOG);
        chooser.setDialogTitle(getResource("dialogTitle"));

        int returnVal = chooser.showOpenDialog(Sequence.getInstance());
        if(returnVal == JFileChooser.APPROVE_OPTION) {
            export(chooser.getSelectedFile());
        }
    }

    private void export(File file) {
        try {
            _display.saveImageToFile(file);
        } catch(IOException e) {
            e.printStackTrace();
        }
    }
}
