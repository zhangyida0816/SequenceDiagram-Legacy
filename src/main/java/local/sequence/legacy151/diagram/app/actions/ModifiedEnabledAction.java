// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram.app.actions;

import com.intellij.openapi.diagnostic.Logger;
import local.sequence.legacy151.diagram.Model;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

public abstract class ModifiedEnabledAction extends ModelAction implements PropertyChangeListener {

    private static final Logger LOGGER = Logger.getInstance(ModifiedEnabledAction.class);

    ModifiedEnabledAction(String resourcePrefix, Model model) {
        super(resourcePrefix, model);
        setEnabled(false);
        model.addPropertyChangeListener("modified", this);
    }

    public void propertyChange(PropertyChangeEvent evt) {
        if(!evt.getPropertyName().equals("modified"))
            return;
        Boolean modified = (Boolean)evt.getNewValue();
        if(LOGGER.isDebugEnabled())
            LOGGER.debug("propertyChange(...) modified is " +
                  modified);
        setEnabled(modified);
    }
}
