package trialextralambdacast;
public class Root {
    public void entry(){ ((Job) ()->aLeaf()).run(); }
    void aLeaf(){}
}
interface Job { void run(); }
