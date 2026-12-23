package trialextravarargref;
public class Root {
    public void entry(){ Action f=this::run; f.call(new Red(),new Blue()); }
    void run(Port... p){p[1].go();}
}
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
interface Action{void call(Port p,Port q);}
