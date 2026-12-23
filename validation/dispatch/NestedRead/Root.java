package trialnestedread;
public class Root {
 public void entry(){Holder h=new Holder();h.p=new Red();{h.p=new Blue();h.p.go();}h.p.go();}

}
interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}} class Holder{Port p;void swap(){p=new Blue();}} interface Job{void run();}
