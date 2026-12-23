package trialextraanonymouscapture;
public class Root {
    public void entry(){ Port p=new Blue(); Job j=new Job(){public void run(){p.go();}}; j.run(); }
}
interface Job { void run(); }
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
