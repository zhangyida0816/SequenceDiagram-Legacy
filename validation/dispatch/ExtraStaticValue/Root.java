package trialextrastaticvalue;
public class Root {
    public void entry(){ current=new Red(); current.go(); replace(); current.go(); }
    static Port current; void replace(){current=new Blue();}
}
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
