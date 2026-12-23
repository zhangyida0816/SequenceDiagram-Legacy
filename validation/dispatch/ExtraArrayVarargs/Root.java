package trialextraarrayvarargs;
public class Root {
    public void entry(){ Port[] a={new Red(),new Blue()}; replace(a); a[1].go(); }
    void replace(Port... a){a[1]=a[0];}
}
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
