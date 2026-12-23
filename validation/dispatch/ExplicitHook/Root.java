package trialexplicithook;
public class Root {
 public void entry(){new Child();}

}
class Parent{Parent(){hook();}void hook(){baseLeaf();}void baseLeaf(){}} class Child extends Parent{Child(){super();}void hook(){childLeaf();}void childLeaf(){}}
