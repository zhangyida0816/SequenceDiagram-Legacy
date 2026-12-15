// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram;

import java.util.EventListener;

public interface ModelTextListener extends EventListener {

    public void modelTextChanged(ModelTextEvent mte);
}

