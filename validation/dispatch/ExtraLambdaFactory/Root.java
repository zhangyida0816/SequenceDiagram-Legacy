package trialextralambdafactory;
public class Root {
    public void entry(){ job().run(); }
    Job job(){return ()->aLeaf();} void aLeaf(){}
}
interface Job { void run(); }
