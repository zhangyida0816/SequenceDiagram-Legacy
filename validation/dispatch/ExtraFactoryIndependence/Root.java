package trialextrafactoryindependence;
public class Root {
    public void entry(){ Holder a=make(new Blue()), b=make(new Red()); a.p.go(); b.p.go(); }
    Holder make(Port p){return new Holder(p);}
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
