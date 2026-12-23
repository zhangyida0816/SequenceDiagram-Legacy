package trialanonymousinit;
public class Root {
 public void entry(){new Base(){ { initLeaf(); }void initLeaf(){} };}

}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}}
