package trialselfmutatingowner;
public class Root {
 public void entry(){p=new Red(this);p.go();p.go();}
 Port p;
}
interface Port{void go();} class Red implements Port{Root h; Red(Root a){h=a;} public void go(){redLeaf();h.p=new Blue();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}}
