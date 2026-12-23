package trialimplicitparentinit;
public class Root {
 public void entry(){new Child();}

}
class Parent{{parentLeaf();}void parentLeaf(){}}class Child extends Parent{Child(){childLeaf();}void childLeaf(){}}
