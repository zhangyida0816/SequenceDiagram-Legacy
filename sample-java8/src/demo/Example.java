package demo;

public class Example {
    public static void main(String[] args) {
        Example ex = new Example();
        ex.deep(new Impl1());
        ex.step0();
        ex.multiple();
        ex.lambda();
        System.out.println("Java 8 OK");
    }
    void deep(Port1 p) { p.go1(); }
    void multiple() { Choice c = new Blue(); c.choose(); }
    void ambiguous(Choice c) { c.choose(); }
    void lambda() { Job j = () -> Worker.leaf(); j.run(); }
    void self() { self(); }
    void a() { b(); }
    void b() { a(); }
    void step0() { step1(); }
    void step1() { step2(); }
    void step2() { step3(); }
    void step3() { step4(); }
    void step4() { step5(); }
    void step5() { step6(); }
    void step6() { step7(); }
    void step7() { step8(); }
    void step8() { step9(); }
    void step9() { step10(); }
    void step10() { step11(); }
    void step11() { step12(); }
    void step12() {}
}
class Worker { static void leaf() {} }
interface Job { void run(); }
interface Choice { void choose(); }
class Blue implements Choice { public void choose() { Worker.leaf(); } }
class Red implements Choice { public void choose() { Example.main(null); } }
interface Port1 { void go1(); }
class Impl1 implements Port1 {
    Port2 next = new Impl2();
    public void go1() { next.go2(); }
}
interface Port2 { void go2(); }
class Impl2 implements Port2 {
    Port3 next = new Impl3();
    public void go2() { next.go3(); }
}
interface Port3 { void go3(); }
class Impl3 implements Port3 {
    Port4 next = new Impl4();
    public void go3() { next.go4(); }
}
interface Port4 { void go4(); }
class Impl4 implements Port4 {
    Port5 next = new Impl5();
    public void go4() { next.go5(); }
}
interface Port5 { void go5(); }
class Impl5 implements Port5 {
    Port6 next = new Impl6();
    public void go5() { next.go6(); }
}
interface Port6 { void go6(); }
class Impl6 implements Port6 {
    Port7 next = new Impl7();
    public void go6() { next.go7(); }
}
interface Port7 { void go7(); }
class Impl7 implements Port7 {
    Port8 next = new Impl8();
    public void go7() { next.go8(); }
}
interface Port8 { void go8(); }
class Impl8 implements Port8 {
    Port9 next = new Impl9();
    public void go8() { next.go9(); }
}
interface Port9 { void go9(); }
class Impl9 implements Port9 {
    public void go9() { Worker.leaf(); }
}
