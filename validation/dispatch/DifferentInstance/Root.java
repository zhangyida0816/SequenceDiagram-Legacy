package trialdifferentinstance;
public class Root {
 public void entry(){Holder h=new Holder();h.p=new Red();Holder h2=new Holder();h2.swap();h.p.go();}

}
interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}} class Holder{Port p;void swap(){p=new Blue();}} interface Job{void run();}
