package trialsamenametypes;
public class Root {
 public void entry(){new A.Handler().go();new B.Handler().go();}

}
class A{static class Handler{void go(){firstLeaf();}void firstLeaf(){}}}class B{static class Handler{void go(){secondLeaf();}void secondLeaf(){}}}
