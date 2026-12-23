package trialextralambdacapture;
public class Root {
    public void entry(){ make(new Red()).run(); make(new Blue()).run(); }
    Job make(Port p){return ()->p.go();}
}
interface Job { void run(); }
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
