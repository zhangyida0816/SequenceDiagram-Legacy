package trialextralambdaconstructor;
public class Root {
    public void entry(){ new Box(()->aLeaf()).run(); }
    void aLeaf(){}
}
interface Job { void run(); }
class Box{Job j; Box(Job j){this.j=j;} void run(){j.run();}}
