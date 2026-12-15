// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram.app.actions;

import local.sequence.legacy151.diagram.Model;
import local.sequence.legacy151.diagram.app.Sequence;

import javax.swing.*;
import java.awt.event.ActionEvent;

public abstract class ModifiedConfirmAction extends ModelAction {

    protected ModifiedConfirmAction(String resourcePrefix, Model model, boolean withIcon) {
        super(resourcePrefix, model, withIcon);
    }

    public void actionPerformed(ActionEvent e) {
        if(confirmed())
            doIt();
    }

    boolean confirmed() {
        if(getModel().isModified()) {
            int ret = JOptionPane.showConfirmDialog(Sequence.getInstance(),
                  getResource("confirmMessage"),
                  getResource("confirmTitle"),
                  JOptionPane.YES_NO_CANCEL_OPTION);
            if(ret == JOptionPane.CANCEL_OPTION)
                return false;
            if(ret == JOptionPane.YES_OPTION)
            // todo
//                if (!getModel().getSaveAction().doIt())
                return false;
        }
        return true;
    }
}
