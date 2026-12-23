package trialthisdelegation;
public class Root {
 public void entry(){new Child();}

}
class Parent{Parent(){hook();}void hook(){baseLeaf();}void baseLeaf(){}} class Child extends Parent{Child(){this(1);}Child(int n){}void hook(){childLeaf();}void childLeaf(){}}
