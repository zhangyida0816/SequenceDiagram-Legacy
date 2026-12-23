package trialnestedfactory;
public class Root {
 public void entry(){make().go();}
 Base make(){return create();} Base create(){return new Child();}
}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}}
