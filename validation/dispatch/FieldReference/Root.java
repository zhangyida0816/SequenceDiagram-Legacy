package trialfieldreference;
public class Root {
 public void entry(){box=new Child();Job j=box::go;box=new Base();j.run();}
 Base box;
}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}} interface Job{void run();}
