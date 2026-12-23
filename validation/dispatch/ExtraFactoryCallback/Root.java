package trialextrafactorycallback;
public class Root {
    public void entry(){ Factory f=Blue::new; f.make().go(); }
}
interface Factory {Port make();}
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
