// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram.app.actions;

import local.sequence.legacy151.diagram.Model;

public class NewAction extends ModifiedConfirmAction {

    public NewAction(Model model) {
        super("NewAction", model, true);
    }

    public boolean doIt() {
        getModel().loadNew();
        return true;
    }


}
