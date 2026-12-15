// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram.app.actions;

import local.sequence.legacy151.diagram.Model;

public class ExampleAction extends ModifiedConfirmAction {

    public ExampleAction(Model model) {
        super("ExampleAction", model, true);
    }

    public boolean doIt() {
        getModel().setText(getResource("exampleModelText"), this);
        getModel().setModified(false);
        return true;
    }
}
