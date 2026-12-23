package trialextraanonymousouter;
public class Root {
    public void entry(){ p=new Blue(); Job j=new Job(){public void run(){Root.this.p.go();}}; j.run(); }
    Port p;
}
interface Job { void run(); }
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
