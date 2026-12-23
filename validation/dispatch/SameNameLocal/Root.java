package trialsamenamelocal;
public class Root {
 public void entry(){one();two();}
 void one(){class Local{void go(){firstLeaf();}void firstLeaf(){}}new Local().go();} void two(){class Local{void go(){secondLeaf();}void secondLeaf(){}}new Local().go();}
}
