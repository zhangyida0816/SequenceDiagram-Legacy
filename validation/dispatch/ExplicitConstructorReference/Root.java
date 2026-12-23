package trialexplicitconstructorreference;
public class Root {
 public void entry(){Factory f=Box::new;f.create();}

}
interface Factory{Box create();} class Box{Box(){initLeaf();}void initLeaf(){}}
