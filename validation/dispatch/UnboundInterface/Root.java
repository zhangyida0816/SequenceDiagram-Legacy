package trialunboundinterface;
public class Root {
 public void entry(){Use f=Port::go;f.run(new Blue());}

}
interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}} interface Use{void run(Port p);}
