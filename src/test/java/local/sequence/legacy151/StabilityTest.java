package local.sequence.legacy151;

import com.intellij.psi.*;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.generator.*;
import local.sequence.legacy151.generator.filters.*;
import local.sequence.legacy151.diagram.*;
import java.nio.file.*;
import java.util.List;

public class StabilityTest extends LightJavaCodeInsightFixtureTestCase {
    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor() { return JAVA_8; }
    private static final String PORT = " interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}}";
    private static final String HOLDER = "class Holder {Port p=new Red(); void swap(){p=new Blue();}}";
    private Path evidence(String ext) throws Exception {
        return Files.createDirectories(Path.of("build","stability",getName())).resolve(ext);
    }
    private PsiClass source(String code) throws Exception {
        var text="package audit; public class Root {"+code;
        Files.writeString(evidence("Root.java"),text);
        return myFixture.addClass(text);
    }
    private SequenceParams options(int depth, boolean smart){
        var p=SequenceParams.fromSettings();
        p.setMaxDepth(depth); p.setSmartInterface(smart);
        return p;
    }
    private CallStack analyze(PsiClass c,SequenceParams p,String name)throws Exception{
        var generator=new SequenceGenerator(p);
        var tree=generator.generate(c.findMethodsByName("entry",false)[0]);
        Files.writeString(evidence(name+".puml"),tree.generatePuml());
        Files.writeString(evidence(name+".sdt"),tree.generateSequence());
        Files.writeString(evidence(name+".txt"),generator.stats().summary(p.getMaxDepth())+"\n"+generator.stats().details());
        Display.prepare(tree.generateSequence());
        return tree;
    }
    private String diagram(String code)throws Exception{return analyze(source(code),options(10,true),"result").generatePuml();}
    private boolean has(String uml,String name){return uml.lines().anyMatch(s->s.endsWith(" : "+name));}
    public void testConcreteOverride()throws Exception {
        String s=diagram("void entry(){Base x=new Derived();x.go();}} class Base{void go(){baseLeaf();} void baseLeaf(){}} class Derived extends Base{@Override void go(){childLeaf();} void childLeaf(){}}");
        assertTrue(s,has(s,"childLeaf")&&!has(s,"baseLeaf"));
    }
    public void testMethodReferenceDefault()throws Exception {
        String s=diagram("void entry(){Job j=this::execute;j.reset();} void execute(){wrongLeaf();} void wrongLeaf(){}} interface Job{void run();default void reset(){rightLeaf();}default void rightLeaf(){}}");
        assertTrue(s,has(s,"rightLeaf")&&!has(s,"execute"));
    }
    public void testSamInvocationControl()throws Exception{
        String s=diagram("void entry(){Job j=this::execute;j.run();}void execute(){rightLeaf();}void rightLeaf(){}} interface Job{void run();}");
        assertTrue(s,has(s,"rightLeaf"));
    }
    public void testInterveningSetter()throws Exception{
        String s=diagram("void entry(){Holder h=new Holder();h.p=new Red();h.swap();h.p.go();}}"+HOLDER+PORT);
        assertTrue(s,has(s,"blueLeaf")&&!has(s,"redLeaf"));
    }
    public void testTwoHolders()throws Exception{
        String s=diagram("void entry(){Holder a=new Holder();Holder b=new Holder();a.p=new Red();b.p=new Blue();a.p.go();b.p.go();}}"+HOLDER+PORT);
        assertTrue(s,has(s,"redLeaf")&&has(s,"blueLeaf"));
    }
    public void testStraightWriteControl()throws Exception {
        String s=diagram("void entry(){Holder h=new Holder();h.p=new Red();h.p=new Blue();h.p.go();}}"+HOLDER+PORT);
        assertTrue(s,!has(s,"redLeaf")&&has(s,"blueLeaf"));
    }
    public void testReassignedReceiverControl()throws Exception{
        String s=diagram("void entry(){Holder h=new Holder();h.p=new Blue();h=new Holder();h.p.go();}}"+HOLDER+PORT);
        assertFalse(s,has(s,"blueLeaf"));
    }
    public void testDelegatedTemplate()throws Exception {
        String s=diagram("void entry(){Base b=new Blue();b.doWork();}} abstract class Base {final void doWork(){hook();}abstract void hook();} class Red extends Base {void hook(){redLeaf();}void redLeaf(){}} class Blue extends Base {void hook(){blueLeaf();}void blueLeaf(){}}");
        assertTrue(s,has(s,"blueLeaf")&&!has(s,"redLeaf"));
    }
    public void testCallbackArgument()throws Exception {
        String s=diagram("void entry(){call(this::leaf);} void call(Job j){j.run();}void leaf(){}} interface Job{void run();}");
        assertTrue(s,has(s,"leaf"));
    }
    public void testLambdaDefault()throws Exception {
        String s=diagram("void entry(){Job j=()->execute();j.reset();} void execute(){wrongLeaf();}void wrongLeaf(){}} interface Job{void run();default void reset(){rightLeaf();}default void rightLeaf(){}}");
        assertTrue(s,has(s,"rightLeaf")&&!has(s,"wrongLeaf"));
    }
    public void testImplicitInitializer()throws Exception {
        String s=diagram("void entry(){new Helper();}} class Helper{int v=init(); int init(){return 3;} {setup();} void setup(){}}");
        assertTrue(s,has(s,"init")&&has(s,"setup"));
    }
    public void testExplicitInitializer()throws Exception {
        String s=diagram("void entry(){new Helper();}} class Helper{int v=init();int init(){return 3;} {setup();}void setup(){} Helper(){ready();} void ready(){}}");
        assertTrue(s,has(s,"init")&&has(s,"setup")&&has(s,"ready"));
    }
    public void testBoundedCycle()throws Exception {
        PsiClass root=source("void entry(){Port p=new Loop();p.go();}} interface Port{void go();} class Loop implements Port{public void go(){Port self=this;self.go();}}");
        var low=analyze(root,options(2,true),"depth2");
        var high=analyze(root,options(10,true),"depth10");
        assertTrue("depth 2: "+low.generateText().lines().count()+", depth 10: "+high.generateText().lines().count(),
            low.generateText().lines().count()<=high.generateText().lines().count());
    }
    public void testSameNameConstructors()throws Exception {
        myFixture.addClass("package one; public class Box {public Box(){oneLeaf();}void oneLeaf(){}}");
        myFixture.addClass("package two; public class Box {public Box(){twoLeaf();}void twoLeaf(){}}");
        var c=source("void entry(){new one.Box();new two.Box();}}");
        var p=options(10,true);var tree=analyze(c,p,"before");var parser=new Parser();parser.parse(tree.generateSequence());
        var obj=parser.getObjects().stream().filter(o->o.getFullName().equals("one.Box")).findFirst().orElseThrow();
        var ctor=obj.getMethods().stream().filter(m->m.getName().equals("<<create>>")).findFirst().orElseThrow();
        Files.writeString(evidence("action.txt"),"object="+obj.getFullName()+", getRealName="+ctor.getRealName());
        p.exclude(new SingleMethodFilter(obj.getFullName(),ctor.getRealName(),ctor.getArgTypes()));
        var s=analyze(c,p,"after").generatePuml();
        assertTrue(s,!has(s,"oneLeaf")&&has(s,"twoLeaf"));
    }
    public void testOverloadsControl()throws Exception {
        var c=source("void entry(){f(1);f(true);}void f(int n){one();}void f(boolean b){two();}void one(){}void two(){}}");
        var p=options(10,true);p.exclude(new SingleMethodFilter("audit.Root","f",List.of("int")));
        var tree=analyze(c,p,"result");
        assertEquals("f(true)",tree.sourceAt("1.1").getText());
        assertTrue(has(tree.generatePuml(),"two")&&!has(tree.generatePuml(),"one"));
    }
    public void testStdSdtRoundTrip() throws Exception {
        var c=source("void entry(){处理();}void 处理(){}}");
        var tree=analyze(c,options(10,true),"original");
        var model=new Model();assertTrue(model.readFromFile(evidence("original.sdt").toFile()));
        assertTrue(model.writeToFile(evidence("roundtrip.sdt").toFile()));
        assertEquals(tree.generateSequence(),Files.readString(evidence("roundtrip.sdt")).stripTrailing());
    }
    public void testBadRecordPreservesModel() throws Exception{
        var c=source("void entry(){leaf();}void leaf(){}}");
        var tree=analyze(c,options(10,true),"original");
        var model=new Model(); model.setText(tree.generateSequence(),this);
        var file=evidence("bad.sdt");Files.writeString(file,tree.generateSequence().replace("\"_argTypes\":[]","\"_argTypes\":[null]"));
        assertFalse(model.readFromFile(file.toFile()));assertEquals(tree.generateSequence(),model.getText());
    }
    public void testTrueSuperControl() throws Exception{
        String s=diagram("void entry(){new Child().go();}} class Parent{void go(){first();}void first(){}} class Child extends Parent{void go(){super.go();second();}void second(){}}");
        assertTrue(s,has(s,"first")&&has(s,"second")&&s.indexOf(" : first")<s.indexOf(" : second"));
    }
    public void testLocalCast() throws Exception{
        String s=diagram("void entry(){Port p=(Port)new Blue();p.go();}}"+PORT);
        assertTrue(s,has(s,"blueLeaf")&&!has(s,"redLeaf"));
    }
    public void testLocalAlias() throws Exception{
        String s=diagram("void entry(){Port p=new Blue();Port q=p;q.go();}}"+PORT);
        assertTrue(s,has(s,"blueLeaf")&&!has(s,"redLeaf"));
    }
    public void testKotlinAnonymousFunction() throws Exception {
        String code="package audit\nfun leaf(){}\nfun entry(){ val action = fun() { leaf() }; action() }";
        Files.writeString(evidence("Entry.kt"),code);
        var file=(org.jetbrains.kotlin.psi.KtFile) myFixture.configureByText("Entry.kt",code);
        var entry=(org.jetbrains.kotlin.psi.KtNamedFunction)file.getDeclarations().get(1);
        var tree=new KtSequenceGenerator(options(10,true)).generate(entry);
        Files.writeString(evidence("result.sdt"),tree.generateSequence());
        assertFalse(Display.prepare(tree.generateSequence()).diagram().isEmpty());
    }
    public void testJavaDefaultControl() throws Exception {
        String s=diagram("void entry(){Job j=new Worker();j.reset();}} interface Job{void run();default void reset(){rightLeaf();}default void rightLeaf(){}} class Worker implements Job{public void run(){}}");
        assertTrue(s,has(s,"rightLeaf"));
    }
    public void testSameHolderAliasSwap() throws Exception {
        String s=diagram("void entry(){Holder a=new Holder();Holder b=a;a.p=new Red();b.swap();a.p.go();}}"+HOLDER+PORT);
        assertTrue(s,has(s,"blueLeaf")&&!has(s,"redLeaf"));
    }
    public void testEscapingHolder() throws Exception {
        String s=diagram("void entry(){Holder a=new Holder();a.p=new Red();change(a);a.p.go();}void change(Holder h){h.p=new Blue();}}"+HOLDER+PORT);
        assertFalse(s,has(s,"redLeaf"));
        assertTrue(Files.readString(evidence("result.txt")).contains("1 ambiguous"));
    }
    public void testBranchWrite() throws Exception {
        String s=diagram("void entry(boolean flag){Holder a=new Holder();a.p=new Red();if(flag)a.swap();a.p.go();}}"+HOLDER+PORT);
        assertFalse(s,has(s,"redLeaf")||has(s,"blueLeaf"));
    }
    public void testInheritedGenericSam() throws Exception {
        String s=diagram("void entry(){Job j=this::apply;j.run(1);j.reset();}void apply(Integer i){passed();}void passed(){}}"+
                "interface F<T>{void run(T t); default void reset(){cleared();}default void cleared(){}} interface Job extends F<Integer>{}");
        assertTrue(s,has(s,"cleared")&&s.lines().filter(l->l.endsWith(" : passed")).count()==1);
    }
    public void testCallbacksStayLocal() throws Exception {
        String s=diagram("void entry(){call(this::a);call(this::b);}void call(Job j){j.run();}void a(){}void b(){}} interface Job{void run();}");
        assertTrue(s,has(s,"a")&&has(s,"b")&&s.indexOf(" : a\n")<s.indexOf(" : b\n"));
    }
    public void testDelegatingConstructor() throws Exception {
        String s=diagram("void entry(){new Helper();}} class Helper{int n=first();static int x=ignore();static int ignore(){return 0;}"+
                "{second();}Helper(){this(1);fourth();}Helper(int x){third();}int first(){return 1;}void second(){}void third(){}void fourth(){}}");
        assertFalse(s,has(s,"ignore"));
        assertEquals(s,List.of("first","second","third","fourth"),s.lines().filter(l->l.matches(".* : (first|second|third|fourth)")).map(l->l.split(" : ")[1]).toList());
    }
    public void testSkippedImplicitInitializer() throws Exception {
        var c=source("void entry(){new Helper();}} class Helper{{setup();} void setup(){}}");
        var p=options(10,true);p.exclude(new NoConstructorsFilter(true));
        String s=analyze(c,p,"result").generatePuml();
        assertFalse(s,has(s,"setup")||has(s,"new"));
    }
    public void testGenericBase() throws Exception {
        String s=diagram("void entry(){Base<String> a=new Sub();a.save(\"a\");}}class Base<T>{void save(T t){wrong();}void wrong(){}}class Sub extends Base<String>{void save(String s){ok();}void ok(){}}");
        assertTrue(s,has(s,"ok")&&!has(s,"wrong"));
    }
    public void testInitializerLambda() throws Exception {
        String s=diagram("void entry(){new Helper();}} class Helper{Job j=()->leaf(); void leaf(){}} interface Job{void run();}");
        assertTrue(s,has(s,"leaf"));
    }
    public void testDefaultInvokesCallback() throws Exception {
        String s=diagram("void entry(){Job j=this::work;j.reset();}void work(){leaf();}void leaf(){}}"+
                "interface Job {void run(); default void reset(){run();}}");
        assertTrue(s,has(s,"reset")&&has(s,"run")&&has(s,"leaf"));
    }
    public void testDefaultInvokesLambda() throws Exception {
        String s=diagram("void entry(){Job j=()->leaf();j.reset();}void leaf(){}}"+
                "interface Job {void run(); default void reset(){run();}}");
        assertTrue(s,has(s,"run")&&s.lines().filter(l->l.endsWith(" : leaf")).count()==1);
    }
}
