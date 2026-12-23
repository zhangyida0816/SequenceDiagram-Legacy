package trialimplicithook;
public class Root {
 public void entry(){new Child();}

}
class Parent{Parent(){hook();}void hook(){baseLeaf();}void baseLeaf(){}} class Child extends Parent{Child(){}void hook(){childLeaf();}void childLeaf(){}}
