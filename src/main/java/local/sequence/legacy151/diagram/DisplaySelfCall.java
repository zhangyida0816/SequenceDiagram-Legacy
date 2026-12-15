// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram;

public class DisplaySelfCall extends DisplaySelfLink {

    DisplaySelfCall(Link link, DisplayObject from, DisplayObject to, int seq) {
        super(link, from, to, seq);
        from.addCall(this);
    }

    public String toString() {
        return "DisplaySelfCall " + _link.getName() + " from " + _from + " to " + _to + " seq " + _seq;
    }
}

