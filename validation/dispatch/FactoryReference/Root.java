package trialfactoryreference;
public class Root {
 public void entry(){Factory f=this::make;f.create().go();}
 Base make(){return new Child();}
}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}} interface Factory{Base create();}
