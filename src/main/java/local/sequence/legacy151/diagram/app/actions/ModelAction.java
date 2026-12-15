// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram.app.actions;

import local.sequence.legacy151.diagram.Model;

import java.awt.event.ActionEvent;

public abstract class ModelAction extends SequenceAction {

    private Model _model = null;

    ModelAction(String resourcePrefix, Model model) {
        this(resourcePrefix, model, true);
    }

    ModelAction(String resourcePrefix, Model model, boolean withIcon) {
        super(resourcePrefix, withIcon);
        _model = model;
    }

    protected Model getModel() {
        return _model;
    }

    public void actionPerformed(ActionEvent e) {
        doIt();
    }

    public abstract boolean doIt();
}
