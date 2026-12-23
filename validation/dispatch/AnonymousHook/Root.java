package trialanonymoushook;
public class Root {
 public void entry(){new Parent(){void hook(){childLeaf();}void childLeaf(){}};}

}
class Parent{Parent(){hook();}void hook(){baseLeaf();}void baseLeaf(){}}
