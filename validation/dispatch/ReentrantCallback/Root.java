package trialreentrantcallback;
public class Root {
 public void entry(){wrap(this::finish);}
 void wrap(Job cb){cb.run();}void finish(){wrap(this::blueLeaf);}void blueLeaf(){}
}
interface Job{void run();}
