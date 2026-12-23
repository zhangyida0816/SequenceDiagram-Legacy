package trialoverload;
public class Root {
 public void entry(){Base b=new Child();b.go("OK");}

}
class Base{void go(Object o){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(String s){childLeaf();}void childLeaf(){}}
