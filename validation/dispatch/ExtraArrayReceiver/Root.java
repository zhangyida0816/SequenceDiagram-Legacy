package trialextraarrayreceiver;
public class Root {
    public void entry(){ Op[] a={new R()}; a[0].accept(change(a)); a[0].accept(null); }
    Op change(Op[] a){return a[0]=new B();}
}
interface Op{void accept(Op other);} class R implements Op{public void accept(Op o){redLeaf();} void redLeaf(){}} class B implements Op{public void accept(Op o){blueLeaf();} void blueLeaf(){}}
