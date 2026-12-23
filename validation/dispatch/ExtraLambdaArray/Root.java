package trialextralambdaarray;
public class Root {
    public void entry(){ Job[] jobs={()->aLeaf()}; jobs[0].run(); jobs[0].run(); }
    void aLeaf(){}
}
interface Job { void run(); }
