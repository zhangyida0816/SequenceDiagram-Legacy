package trialvarargs;
public class Root {
 public void entry(){pass(new Child());}
 void pass(Base...args){args[0].go();}
}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}}
