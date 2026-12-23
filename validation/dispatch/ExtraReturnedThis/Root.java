package trialextrareturnedthis;
public class Root {
    public void entry(){ new Chain().set(new Blue()).get().go(); }
}
class Chain{Port p; Chain set(Port p){this.p=p;return this;} Port get(){return p;}}
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
