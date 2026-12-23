package trialconstructorparam;
public class Root {
 public void entry(){new Holder(new Blue()).run();}

}
interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}} class Holder{final Port p;Holder(Port input){p=input;}void run(){p.go();}}
