package trialselfmutatingport;
public class Root {
 public void entry(){Holder h=new Holder();h.p=new Red(h);h.p.go();h.p.go();}

}
interface Port{void go();} class Red implements Port{Holder h; Red(Holder a){h=a;} public void go(){redLeaf();h.p=new Blue();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}} class Holder{Port p;void swap(){p=new Blue();}}
