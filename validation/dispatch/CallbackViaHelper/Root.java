package trialcallbackviahelper;
public class Root {
 public void entry(){Holder h=new Holder();h.p=new Red();Wrapper w=new Wrapper(h::swap);w.run();h.p.go();}

}
interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}} class Holder{Port p;void swap(){p=new Blue();}} interface Job{void run();} class Wrapper{Job j;Wrapper(Job x){j=x;}void run(){j.run();}}
