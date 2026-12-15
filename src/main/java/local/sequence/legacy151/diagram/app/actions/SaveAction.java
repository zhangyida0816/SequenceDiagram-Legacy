// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram.app.actions;

import local.sequence.legacy151.diagram.Model;

public class SaveAction extends ModifiedEnabledAction {

    public SaveAction(Model model) {
        super("SaveAction", model);
    }

    public boolean doIt() {
        if(getModel().getFile() != null) {
            return getModel().writeToFile(getModel().getFile());
        } else {
            // todo
            return false; //getModel().getSaveAsAction().doIt();
        }
    }
}
