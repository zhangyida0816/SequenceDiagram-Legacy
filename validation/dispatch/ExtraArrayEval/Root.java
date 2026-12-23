package trialextraarrayeval;
public class Root {
    public void entry(){ Port[] a={new Red()}; take(a[0],change(a)); a[0].go(); }
    Port change(Port[] a){return a[0]=new Blue();} void take(Port p,Port q){p.go();}
}
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
