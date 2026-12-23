package triallambdaargument;
public class Root {
 public void entry(){call(()->blueLeaf());}
 void call(Job j){j.run();}void blueLeaf(){}
}
interface Job{void run();}
