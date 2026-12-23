package trialextrafactorylayers;
public class Root {
    public void entry(){ wrap(wrap(new Blue())).go(); }
    Port wrap(Port p){return new Wrap(p);}
}
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
class Wrap implements Port{final Port p; Wrap(Port p){this.p=p;} public void go(){p.go();}}
