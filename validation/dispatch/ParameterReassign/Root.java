package trialparameterreassign;
public class Root {
 public void entry(){change(new Base());}
 void change(Base b){b=new Child();b.go();}
}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}}
