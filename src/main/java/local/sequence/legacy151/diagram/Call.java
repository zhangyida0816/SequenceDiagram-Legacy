// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram;

import local.sequence.legacy151.config.SequenceSettingsState;

public class Call extends Link {

    public Call(ObjectInfo from, ObjectInfo to) {
        super(from, to);
    }

    public String getName() {
        if(getMethodInfo() == null)
            return super.getName();
        if(SequenceSettingsState.getInstance().SHOW_CALL_NUMBERS)
            return getMethodInfo().getNumbering().getName() + ':' + super.getName();
        else
            return super.getName();
    }

    public String toString() {
        return "Calling " + getName() + " on " + _to + " from " + _from;
    }
}
