package trialreentrantplain;
public class Root {
 public void entry(){call(new Wrap());}
 static void call(Port p){p.go();}
}
interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}} class Wrap implements Port{public void go(){Root.call(new Blue());}}
