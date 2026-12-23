package trialcapturedfield;
public class Root {
 public void entry(){Base x=new Child(); Job j=x::go; x=new Base();j.run();}

}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}} interface Job{void run();}
