package trialinterfacefactory;
public class Root {
 public void entry(){Factory f=new Creator();f.create().go();}

}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}} interface Factory{Base create();}class Creator implements Factory{public Base create(){return new Child();}}
