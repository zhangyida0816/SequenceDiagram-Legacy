package trialextralambdaarguments;
public class Root {
    public void entry(){ Action a=p->p.go(); a.call(new Red()); a.call(new Blue()); }
}
interface Action {void call(Port p);}
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
