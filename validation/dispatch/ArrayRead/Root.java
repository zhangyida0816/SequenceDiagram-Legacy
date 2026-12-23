package trialarrayread;
public class Root {
 public void entry(){Base[] arr={new Child()};arr[0].go();}

}
class Base{void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{void go(){childLeaf();}void childLeaf(){}}
