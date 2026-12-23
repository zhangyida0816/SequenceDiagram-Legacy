package trialinheritedinterface;
public class Root {
 public void entry(){Port p=new Blue();p.go();}

}
interface Port{void go();}class Parent{public void go(){blueLeaf();}void blueLeaf(){}}class Blue extends Parent implements Port{}
