package trialanonymousport;
public class Root {
 public void entry(){Port p=new Port(){public void go(){blueLeaf();}void blueLeaf(){}};p.go();}

}
interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}}
