package trialgenericidentity;
public class Root {
 public void entry(){identity(new Child()).go();}
 <T extends Base> T identity(T b){return b;}
}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}}
