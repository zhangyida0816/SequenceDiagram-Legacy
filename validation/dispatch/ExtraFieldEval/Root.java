package trialextrafieldeval;
public class Root {
    public void entry(){ Holder h=new Holder(new Red()); take(h.p,h.swap()); h.p.go(); }
    void take(Port p,Port q){p.go();}
}
class Holder {
    Port p;
    Holder(Port p){this.p=p;}
    Port getPort(){return p;}
    void setPort(Port p){this.p=p;}
    Port swap(){ Port old=p; p=new Blue(); return old; }
}
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
