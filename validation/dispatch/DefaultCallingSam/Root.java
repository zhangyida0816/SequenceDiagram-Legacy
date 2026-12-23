package trialdefaultcallingsam;
public class Root {
 public void entry(){Job j=this::blueLeaf;j.invoke();}
 void blueLeaf(){}
}
interface Job{void run();default void invoke(){run();}}
