package trialanonymousfactory;
public class Root {
 public void entry(){make().go();}
 Base make(){return new Base(){void go(){childLeaf();}void childLeaf(){}};}
}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}}
