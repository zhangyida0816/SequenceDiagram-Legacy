package trialinterfacedefault;
public class Root {
 public void entry(){Port p=new Blue();p.dispatch();}

}
interface Port{void go();default void dispatch(){go();}} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}}
