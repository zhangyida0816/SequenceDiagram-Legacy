package trialrepeatedtype;
public class Root {
 public void entry(){run(new Wrap(new Wrap(new Blue())));}
 static void run(Port p){p.go();}
}
interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}} class Wrap implements Port{final Port next;Wrap(Port p){next=p;}public void go(){Root.run(next);}}
