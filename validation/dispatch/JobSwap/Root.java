package trialjobswap;
public class Root {
 public void entry(){Holder h=new Holder();h.p=new Red();Job j=h::swap;j.run();h.p.go();}

}
interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}} class Holder{Port p;void swap(){p=new Blue();}} interface Job{void run();}
