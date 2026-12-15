// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram;

public class CallReturn extends Link {

    public CallReturn(ObjectInfo from, ObjectInfo to) {
        super(from, to);
    }

    public String getName() {
        // todo should return methodinfo return type name
        return "";
    }

    public String toString() {
        return "Returning " + getName() + " on " + _from + " to " + _to;
    }
}
