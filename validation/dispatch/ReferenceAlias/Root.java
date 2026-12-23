package trialreferencealias;
public class Root {
 public void entry(){Job j=this::blueLeaf;Job b=j;b.run();}
 void blueLeaf(){}
}
interface Job{void run();}
