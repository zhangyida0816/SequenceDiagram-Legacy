package trialinheritedref;
public class Root {
 public void entry(){Base b=new Child();Job j=b::go;call(j);}
 void call(Job j){j.run();}
}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}} interface Job{void run();}
