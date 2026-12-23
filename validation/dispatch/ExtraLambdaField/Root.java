package trialextralambdafield;
public class Root {
    public void entry(){ Root h=this; h.j=()->aLeaf(); h.j.run(); }
    Job j; void aLeaf(){}
}
interface Job { void run(); }
