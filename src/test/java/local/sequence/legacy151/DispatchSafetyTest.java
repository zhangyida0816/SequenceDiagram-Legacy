package local.sequence.legacy151;

import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.config.SequenceParamsState;
import local.sequence.legacy151.generator.SequenceGenerator;
import local.sequence.legacy151.generator.SequenceParams;
import local.sequence.legacy151.generator.filters.NoConstructorsFilter;
import local.sequence.legacy151.generator.KtSequenceGenerator;
import local.sequence.legacy151.diagram.Display;

import java.util.List;

public class DispatchSafetyTest extends LightJavaCodeInsightFixtureTestCase {
    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor() { return JAVA_8; }

    private static final String TYPES = """
            class Base {void go(){baseLeaf();}void baseLeaf(){}}
            class Child extends Base {void go(){childLeaf();}void childLeaf(){}}
            interface Job {void run();}
            """;
    private static final String FIELDS = """
            interface Port {void go();}
            class Red implements Port {public void go(){redLeaf();} void redLeaf(){}}
            class Blue implements Port {public void go(){blueLeaf();} void blueLeaf(){}}
            class Holder {Port p; void swap(){p=new Blue();}}
            interface Job {void run();}
            """;

    private SequenceParams options() {
        var p = SequenceParams.fromSettings();
        p.setSmartInterface(true);
        p.setMaxDepth(10);
        return p;
    }

    private List<String> calls(String code, SequenceParams p) {
        var c = myFixture.addClass("package safety;public class Root {" + code);
        var tree = new SequenceGenerator(p).generate(c.findMethodsByName("entry",false)[0]);
        assertFalse(Display.prepare(tree.generateSequence()).diagram().isEmpty());
        return tree.generatePuml().lines().filter(l -> l.contains(" -> "))
                .map(l -> l.substring(l.indexOf(" : ") + 3)).toList();
    }

    public void testUnboundReceiverAndParameterPositions() {
        var result = calls("void entry(){Use f=Base::act;f.call(new Child(),new Blue());}}" +
                "interface Use{void call(Base b,Port p);} class Base{void act(Port p){fail();}void fail(){}}" +
                "class Child extends Base{void act(Port p){p.go();}}" + FIELDS, options());
        assertTrue(result.toString(),result.contains("blueLeaf")&&!result.contains("fail"));
    }

    public void testCallbackPassedToAnotherObject() {
        var result = calls("void entry(){Base b=new Child();new Caller().call(b::go);}}" +
                "class Caller{void call(Job j){j.run();}}" + TYPES, options());
        assertTrue(result.toString(),result.contains("childLeaf")&&!result.contains("baseLeaf"));
    }

    public void testSuperReferenceNotVirtual() {
        var result = calls("void entry(){new Sub().fire();}}class Sub extends Base{" +
                "void fire(){Job j=super::go;j.run();}void go(){wrong();}void wrong(){}}" + TYPES, options());
        assertTrue(result.toString(),result.contains("baseLeaf")&&!result.contains("wrong"));
    }

    public void testStaticReferenceKeepsFirstArgument() {
        assertTrue(calls("void entry(){Use f=Root::send;f.call(new Blue());}static void send(Port p){p.go();}}" +
                "interface Use{void call(Port p);}" + FIELDS,options()).contains("blueLeaf"));
    }

    public void testConstructorReference() {
        assertTrue(calls("void entry(){Factory f=Child::new;f.make();}}interface Factory{Child make();}" +
                "class Child{Child(){leaf();}void leaf(){}}", options()).contains("leaf"));
    }

    public void testSmartWriteCacheInvalidation() {
        var order=calls("void entry(){Holder a=new Holder();Holder b=new Holder();a.p=new Red();b.p=new Blue();" +
                "a.p.go();a.p.go();Job change=a::swap;change.run();a.p.go();b.p.go();a.p=new Red();a.p.go();}}" +
                FIELDS,options()).stream().filter(s->s.endsWith("Leaf")).toList();
        assertEquals(List.of("redLeaf","redLeaf","blueLeaf","blueLeaf","redLeaf"),order);
    }

    public void testReferenceWriteThroughAlias() {
        var result=calls("void entry(){Holder a=new Holder();a.p=new Red();Job change=a::swap;Job alias=change;" +
                "alias.run();a.p.go();}}" + FIELDS,options());
        assertTrue(result.toString(),result.contains("blueLeaf")&&!result.contains("redLeaf"));
    }

    public void testUncertainCallbackNeverRestoresStaleWrite() {
        var result=calls("void entry(boolean flag){Holder a=new Holder();a.p=new Red();Job change=a::swap;" +
                "if(flag)change.run();a.p.go();}}" + FIELDS,options());
        assertFalse(result.toString(), result.contains("blueLeaf")||result.contains("redLeaf"));
    }

    public void testFactoryOverride() {
        var result=calls("void entry(){Factory f=new Other();f.make().go();}}" +
                "class Factory{Base make(){return new Base();}}class Other extends Factory{Base make(){return new Child();}}"+
                TYPES,options());
        assertTrue(result.toString(),result.contains("childLeaf")&&!result.contains("baseLeaf"));
    }

    public void testAmbiguousFactory() {
        var result=calls("void entry(){make().go();}boolean flag;Base make(){if(flag)return new Child();return new Base();}}"+
                TYPES,options());
        assertFalse(result.toString(),result.contains("baseLeaf")||result.contains("childLeaf"));
    }

    public void testFluentFactory() {
        var result=calls("void entry(){Base x=new Child();x.same().go();}}"+
                "class Base{Base same(){return this;}void go(){bad();}void bad(){}}"+
                "class Child extends Base{void go(){good();}void good(){}}",options());
        assertTrue(result.toString(),result.contains("good")&&!result.contains("bad"));
    }

    public void testParentOrderAndVirtualHook() {
        var result=calls("void entry(){new Child();}}class Parent{Parent(){hook();}void hook(){bad();}void bad(){}}"+
                "class Middle extends Parent{}class Child extends Middle{{init();}Child(){finish();}"+
                "void hook(){good();}void good(){}void init(){}void finish(){}}",options());
        assertEquals(List.of("entry","new","new","new","hook","hook","good","init","finish"),result);
    }

    public void testImplicitParentObeysConstructorFilter() {
        var p=options();p.exclude(new NoConstructorsFilter(true));
        assertEquals(List.of("entry"),calls("void entry(){new Child();}}class Parent{Parent(){leaf();}void leaf(){}}"+
                "class Child extends Parent{}",p));
    }

    public void testForwardingStillDetectsTrueCycle() {
        var result=calls("void entry(){call(new Blue());}void call(Port p){p.go();call(p);}}" + FIELDS, options());
        assertEquals(1L,result.stream().filter("blueLeaf"::equals).count());
    }

    public void testForwardingRespectsDepth() {
        var p=options();p.setMaxDepth(3);
        var result=calls("void entry(){send(new Wrap());}static void send(Port p){p.go();}}" +
                "class Wrap implements Port{public void go(){Root.send(new Blue());}}" + FIELDS,p);
        assertEquals(List.of("entry","send","go","go","send"),result);
    }

    public void testLambdaAliasChain() {
        var result=calls("void entry(){Task a=()->bad();Task b=(a);Task c=b;c.clear();}void bad(){}}" +
                "interface Task{void run();default void clear(){ok();}default void ok(){}}",options());
        assertTrue(result.toString(),result.contains("ok")&&!result.contains("bad"));
    }

    public void testKotlinCalledLocal() {
        var file=(org.jetbrains.kotlin.psi.KtFile)myFixture.configureByText("Local.kt",
                "package safety\nfun leaf(){}\nfun entry(){ fun nested(){ leaf() }; nested() }");
        var entry=(org.jetbrains.kotlin.psi.KtNamedFunction)file.getDeclarations().get(1);
        String uml=new KtSequenceGenerator(options()).generate(entry).generatePuml();
        assertEquals(uml,1L,uml.lines().filter(l->l.endsWith(" : leaf")).count());
    }

    public void testPersistedDepth() {
        var saved=new SequenceParamsState();
        var restored=new SequenceParamsState();
        for(int n: new int[]{Integer.MIN_VALUE,0,1,5,10,11,Integer.MAX_VALUE}) {
            saved.callDepth=n;
            restored.loadState(saved);
            assertEquals(Math.max(1,Math.min(10,n)),restored.callDepth);
        }
    }
}
