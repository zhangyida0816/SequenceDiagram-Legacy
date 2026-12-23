package trialfactorylocal;
public class Root {
 public void entry(){make().go();}
 Base make(){Base result=new Child();return result;}
}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}}
