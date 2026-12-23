package trialextralambdafieldinitializer;
public class Root {
    public void entry(){ new Box().j.run(); }
}
class Box{ Job j=()->aLeaf(); void aLeaf(){} }
interface Job { void run(); }
