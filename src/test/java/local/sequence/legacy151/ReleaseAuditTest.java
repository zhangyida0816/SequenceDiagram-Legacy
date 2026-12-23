package local.sequence.legacy151;

import com.intellij.psi.*;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.generator.*;
import local.sequence.legacy151.generator.filters.*;
import local.sequence.legacy151.diagram.*;
import local.sequence.legacy151.config.SequenceParamsState;
import local.sequence.legacy151.ui.OptionsUI;
import java.nio.file.*;
import java.util.*;

public class ReleaseAuditTest extends LightJavaCodeInsightFixtureTestCase {
    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor(){ return JAVA_8; }
    private static final String PORT=" interface Port{void go();} class Red implements Port{public void go(){redLeaf();} void redLeaf(){}} class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}}";
    private static final String HOLDER=" class Holder {Port p; void swap(){p=new Blue();}}";
    private static final String BASE=" class Base{void go(){baseLeaf();} void baseLeaf(){}} class Child extends Base{@Override void go(){childLeaf();} void childLeaf(){}}";
    private static final String JOB=" interface Job{void run();default void reset(){rightLeaf();}default void rightLeaf(){}}";
    private Path folder()throws Exception{return Files.createDirectories(Path.of("build","release-audit",getName()));}
    private void log(String file,String s)throws Exception {Files.writeString(folder().resolve(file),s);}
    private SequenceParams options(){var p=SequenceParams.fromSettings();p.setMaxDepth(10);p.setSmartInterface(true);return p;}
    private CallStack tree(String code,SequenceParams p)throws Exception{
        String text="package audit; public class Root {"+code;
        log("Root.java",text);
        var c=myFixture.addClass(text);
        var g=new SequenceGenerator(p);
        long start=System.nanoTime();
        var t=g.generate(c.findMethodsByName("entry",false)[0]);
        long elapsed=System.nanoTime()-start;
        log("actual.txt",g.stats().summary(p.getMaxDepth())+"\n"+g.stats().details()+"\nelapsed ns "+elapsed);
        log("actual.puml",t.generatePuml());log("actual.sdt",t.generateSequence());
        assertFalse(Display.prepare(t.generateSequence()).diagram().isEmpty());
        return t;
    }
    private void check(String code,String required,String forbidden)throws Exception {check(code,required,forbidden,options());}
    private void check(String code,String required,String forbidden,SequenceParams p)throws Exception {
        log("expected.txt","required="+required+"\nforbidden="+forbidden);
        String s=tree(code,p).generatePuml();
        List<String> calls=s.lines().filter(l->l.contains(" -> ")).map(l->l.substring(l.indexOf(" : ")+3)).toList();
        for(String item:required.split(" ")) if(!item.isEmpty())assertTrue("missing "+item+" in "+calls,calls.contains(item));
        for(String item:forbidden.split(" ")) if(!item.isEmpty())assertFalse("unexpected "+item+" in "+calls,calls.contains(item));
    }
    public void testBoundReference()throws Exception{
        check("void entry(){Base x=new Child();Job j=x::go;j.run();}}"+BASE+JOB,"childLeaf","baseLeaf");
    }
    public void testUnboundReference()throws Exception{
        check("void entry(){Use u=Base::go;u.call(new Child());}} interface Use{void call(Base b);}"+BASE,"childLeaf","baseLeaf");
    }
    public void testReferenceDirectControl()throws Exception{
        check("void entry(){Child x=new Child();Job j=x::go;j.run();}}"+BASE+JOB,"childLeaf","baseLeaf");
    }
    public void testCapturedBeforeReassignment()throws Exception{
        check("void entry(){Base x=new Child();Job j=x::go;x=new Base();j.run();}}"+BASE+JOB,"childLeaf","baseLeaf");
    }
    public void testFieldViaReference()throws Exception{
        check("void entry(){Holder h=new Holder();h.p=new Red();Job j=h::swap;j.run();h.p.go();}}"+HOLDER+PORT+JOB,"swap","redLeaf");
    }
    public void testFieldViaLambda()throws Exception{
        check("void entry(){Holder h=new Holder();h.p=new Red();Job j=()->h.swap();j.run();h.p.go();}}"+HOLDER+PORT+JOB,"swap","redLeaf");
    }
    public void testStaticFieldWrite()throws Exception{
        check("void entry(){Store.p=new Red();Store.swap();Store.p.go();}} class Store{static Port p;static void swap(){p=new Blue();}}"+PORT,"swap","redLeaf");
    }
    public void testCallbackReassignment()throws Exception{
        check("void entry(){invoke(new Red());}void invoke(Port p){p=new Blue();p.go();}}"+PORT,"blueLeaf","redLeaf");
    }
    public void testReturnTypeDispatch()throws Exception{
        check("void entry(){make().go();}Base make(){return new Child();}}"+BASE,"childLeaf","baseLeaf");
    }
    public void testObjectInParameterControl()throws Exception{
        check("void entry(){invoke(new Child());}void invoke(Base b){b.go();}}"+BASE,"childLeaf","baseLeaf");
    }
    public void testNestedCallControl()throws Exception{
        check("void entry(){outer(new Blue());}void outer(Port p){inner(p);}void inner(Port q){q.go();}}"+PORT,"blueLeaf","redLeaf");
    }
    public void testImplicitSuper()throws Exception{
        check("void entry(){new Child();}} class Base{Base(){parentLeaf();}void parentLeaf(){}} class Child extends Base{}","parentLeaf","");
    }
    public void testImplicitSuperWithChildBody()throws Exception{
        check("void entry(){new Child();}} class Base{Base(){parentLeaf();}void parentLeaf(){}} class Child extends Base{Child(){childLeaf();}void childLeaf(){}}","childLeaf parentLeaf","");
    }
    public void testExplicitSuperControl()throws Exception{
        check("void entry(){new Child();}} class Base{Base(){parentLeaf();}void parentLeaf(){}} class Child extends Base{Child(){super();childLeaf();}void childLeaf(){}}","childLeaf parentLeaf","");
    }
    public void testSuperConstructorVirtualHook()throws Exception{
        check("void entry(){new Child();}} class Base{Base(){go();}void go(){baseLeaf();}void baseLeaf(){}} class Child extends Base{Child(){super();}void go(){childLeaf();}void childLeaf(){}}","childLeaf","baseLeaf");
    }
    public void testThisConstructorControl()throws Exception{
        String s=tree("void entry(){new C();}}class C{{first();}C(){this(1);third();}C(int n){second();}void first(){}void second(){}void third(){}}",options()).generatePuml();
        assertEquals(1L,s.lines().filter(x->x.endsWith(" : first")).count());
        assertTrue(s.indexOf(" : first")<s.indexOf(" : second")&&s.indexOf(" : second")<s.indexOf(" : third"));
    }
    public void testLambdaAliasDefault()throws Exception{
        check("void entry(){Job a=()->wrongLeaf();Job b=a;b.reset();}void wrongLeaf(){}}"+JOB,"rightLeaf","wrongLeaf");
    }
    public void testDefaultDirectControl()throws Exception{
        check("void entry(){Job a=()->wrongLeaf();a.reset();}void wrongLeaf(){}}"+JOB,"rightLeaf","wrongLeaf");
    }
    public void testGenericBridgeControl()throws Exception{
        check("void entry(){Base<String> v=new Child();v.send(\"x\");}} class Base<T>{void send(T t){wrongLeaf();}void wrongLeaf(){}}class Child extends Base<String>{void send(String s){rightLeaf();}void rightLeaf(){}}","rightLeaf","wrongLeaf");
    }
    public void testRepeatedForwarder()throws Exception{
        check("void entry(){forward(new Wrap());}static void forward(Port p){p.go();}}class Wrap implements Port{public void go(){Root.forward(new Blue());}}"+PORT,"blueLeaf","redLeaf");
    }
    public void testAliasReboundControl()throws Exception{
        check("void entry(){Port p=new Red();Port q=p;p=new Blue();q.go();}}"+PORT,"redLeaf","blueLeaf");
    }
    public void testInheritedDefaultIgnoresCallback()throws Exception{
        check("void entry(){Job j=this::wrongLeaf;j.reset();}void wrongLeaf(){}}"+JOB,"rightLeaf","wrongLeaf");
    }
    public void testCorruptStoredDepth()throws Exception{
        var p=SequenceParamsState.getInstance();int old=p.callDepth;
        try {p.callDepth=11;assertEquals(10,SequenceParams.fromSettings().getMaxDepth());new OptionsUI.DialogPanel();}
        finally{p.callDepth=old;}
    }
    public void testValidSettings()throws Exception{
        var p=SequenceParamsState.getInstance();int old=p.callDepth;
        try{for(int n:new int[]{1,5,10}){p.callDepth=n;assertEquals(n,SequenceParams.fromSettings().getMaxDepth());new OptionsUI.DialogPanel();}}finally{p.callDepth=old;}
    }
    public void testManualSelectionControl()throws Exception{
        var p=options();p.getInterfaceImplFilter().put("audit.Port",new ImplementClassFilter("audit.Blue"));
        check("void entry(){Port x=new Red();x.go();}}"+PORT,"blueLeaf","redLeaf",p);
    }
    public void testRoundTripExport()throws Exception{
        var t=tree("void entry(){处理();}void 处理(){}}",options());var m=new Model();
        assertTrue(m.readFromFile(folder().resolve("actual.sdt").toFile()));
        assertTrue(m.writeToFile(folder().resolve("copy.sdt").toFile()));
        var n=new Model();assertTrue(n.readFromFile(folder().resolve("copy.sdt").toFile()));
        assertEquals(m.getText(),n.getText());
        var png=new PngExporter(Display.prepare(n.getText()),java.awt.Color.WHITE);var image=folder().resolve("export.png");
        png.save(image,PngExporter.Mode.ORIGINAL);assertNotNull(javax.imageio.ImageIO.read(image.toFile()));
    }
    public void testMalformedPreserves()throws Exception{
        var t=tree("void entry(){leaf();}void leaf(){}}",options());var m=new Model();m.setText(t.generateSequence(),this);
        for(String s:new String[]{"(",t.generateSequence()+")",t.generateSequence()+t.generateSequence(),"({})","   "}){
            log("bad.sdt",s);assertFalse(m.readFromFile(folder().resolve("bad.sdt").toFile()));assertEquals(t.generateSequence(),m.getText());}
    }
    public void testDeletedSourceKeepsSnapshot()throws Exception{
        var c=myFixture.addClass("package audit;public class Root{void entry(){leaf();}void leaf(){}}");
        var method=c.findMethodsByName("entry",false)[0];
        var panel=new SequencePanel(new local.sequence.legacy151.impl.EmptySequenceNavigable(),method,options());panel.generate();
        var text=panel.generatePuml();assertTrue(text.contains(" : leaf"));
        com.intellij.openapi.command.WriteCommandAction.runWriteCommandAction(getProject(),(Runnable)method::delete);
        panel.regenerate();assertEquals(text,panel.generatePuml());
    }
    public void testKotlinUnusedLocal()throws Exception{
        String code="package audit\nfun wrongLeaf(){}\nfun rightLeaf(){}\nfun entry(){ fun unused(){ wrongLeaf() }; rightLeaf() }";
        log("Entry.kt",code);var file=(org.jetbrains.kotlin.psi.KtFile)myFixture.configureByText("Entry.kt",code);
        var entry=(org.jetbrains.kotlin.psi.KtNamedFunction)file.getDeclarations().get(2);
        var t=new KtSequenceGenerator(options()).generate(entry);
        log("actual.puml",t.generatePuml());Display.prepare(t.generateSequence());
        assertTrue(t.generatePuml().contains(" : rightLeaf"));assertFalse(t.generatePuml().contains(" : wrongLeaf"));
    }
}