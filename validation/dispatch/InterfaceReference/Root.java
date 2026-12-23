package trialinterfacereference;
public class Root {
 public void entry(){Port p=new Blue();Job j=p::go;j.run();}

}
interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}} interface Job{void run();}
