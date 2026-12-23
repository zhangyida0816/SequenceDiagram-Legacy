package trialgetteroverride;
public class Root {
 public void entry(){Base b=new Child();b.getName();}

}
class Base{String name;String getName(){return name;}}class Child extends Base{String getName(){childLeaf();return name;} void childLeaf(){}}
