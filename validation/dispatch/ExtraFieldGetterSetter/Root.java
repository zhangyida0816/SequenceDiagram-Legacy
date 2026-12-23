package trialextrafieldgettersetter;
public class Root {
    public void entry(){ Holder h=new Holder(new Red()); h.getPort().go(); h.setPort(new Blue()); h.getPort().go(); }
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
