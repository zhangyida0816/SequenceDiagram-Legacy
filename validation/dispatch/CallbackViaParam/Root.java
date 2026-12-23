package trialcallbackviaparam;
public class Root {
 public void entry(){Holder h=new Holder();h.p=new Red();call(h::swap);h.p.go();}
 void call(Job j){j.run();}
}
interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}} class Holder{Port p;void swap(){p=new Blue();}} interface Job{void run();}
