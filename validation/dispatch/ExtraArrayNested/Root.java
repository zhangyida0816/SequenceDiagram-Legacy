package trialextraarraynested;
public class Root {
    public void entry(){ Port[][] a={{new Red(),new Blue()}}; a[0][1].go(); }
}
interface Port { void go(); }
class Red implements Port { public void go(){redLeaf();} void redLeaf(){} }
class Blue implements Port { public void go(){blueLeaf();} void blueLeaf(){} }
