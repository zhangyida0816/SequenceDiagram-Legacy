package trialextraoutermember;
public class Root {
    public void entry(){ p=new Red(); new Nested().run(); }
    Port p; class Nested{void run(){p.go();}}
}
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
