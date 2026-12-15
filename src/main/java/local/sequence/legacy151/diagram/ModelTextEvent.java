// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram;

import java.util.EventObject;

public class ModelTextEvent extends EventObject {

    private String _text = null;

    ModelTextEvent(Object source, String text) {
        super(source);
        _text = text;
    }

    public String getText() {
        return _text;
    }
}
