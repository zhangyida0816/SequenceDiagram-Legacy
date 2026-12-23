package triallocalreassign;
public class Root {
 public void entry(){Base b=new Base();b=new Child();b.go();}

}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}}
