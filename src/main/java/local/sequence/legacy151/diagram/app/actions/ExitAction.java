// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram.app.actions;

import local.sequence.legacy151.diagram.Model;

public class ExitAction extends ModifiedConfirmAction {

    public ExitAction(Model model) {
        super("ExitAction", model, false);
    }

    public boolean doIt() {
        System.exit(0);
        return true;
    }
}
