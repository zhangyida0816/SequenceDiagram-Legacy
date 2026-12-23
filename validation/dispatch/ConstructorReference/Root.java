package trialconstructorreference;
public class Root {
 public void entry(){Factory f=Box::new;f.create();}

}
interface Factory{Box create();} class Box{{initLeaf();}void initLeaf(){}}
