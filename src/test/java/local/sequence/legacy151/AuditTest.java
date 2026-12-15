package local.sequence.legacy151;

import com.intellij.psi.*;
import local.sequence.legacy151.config.*;
import javax.swing.JTable;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.generator.*;
import local.sequence.legacy151.generator.filters.*;
import local.sequence.legacy151.diagram.*;
import local.sequence.legacy151.util.MyPsiUtil;
import java.nio.file.*;
import java.util.*;

public class AuditTest extends LightJavaCodeInsightFixtureTestCase {
    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor() { return JAVA_8; }
    Path out() throws Exception { return Files.createDirectories(Path.of("build","audit-output")); }
    SequenceParams opts(){
        var p=SequenceParams.fromSettings();
        p.setMaxDepth(10); p.setSmartInterface(true);
        return p;
    }
    PsiClass source(String body) throws Exception {
        String code="package audit; public class Root {"+body;
        Files.writeString(out().resolve(getName()+".java"),code);
        return myFixture.addClass(code);
    }
    CallStack runTree(String body,SequenceParams p) throws Exception {
        var method=source(body).findMethodsByName("entry",false)[0];
        if(getName().equals("testDecorator")) {
            var p2=opts();p2.setMaxDepth(2);
            var g2=new SequenceGenerator(p2);
            var t2=g2.generate(method);
            Files.writeString(out().resolve("depth2.puml"),t2.generatePuml());
            Files.writeString(out().resolve("depth2.txt"),g2.stats().summary(2));
        }
        var g=new SequenceGenerator(p);
        var tree=g.generate(method);
        Files.writeString(out().resolve(getName()+".sdt"),tree.generateSequence());
        Files.writeString(out().resolve(getName()+".puml"),tree.generatePuml());
        Files.writeString(out().resolve(getName()+".txt"),g.stats().summary(p.getMaxDepth())+"\n"+g.stats().details());
        return tree;
    }
    String uml(String body) throws Exception {return runTree(body,opts()).generatePuml();}
    public void testDecorator() throws Exception {
        String s=uml("void entry(){Port p=new Wrap();p.go();}} interface Port{void go();} class Wrap implements Port {public void go(){Port delegate=new Real();delegate.go();}} class Real implements Port{public void go(){leaf();}void leaf(){}}");
        assertTrue(s,s.contains(" : leaf"));
    }
    public void testDefaultOverride() throws Exception {
        String s=uml("void entry(){Port p=new Real();p.go();}} interface Port{default void go(){base();} static void base(){}} class Real implements Port{public void go(){leaf();}void leaf(){}}");
        assertTrue(s,s.contains(" : leaf") && !s.contains(" : base"));
    }
    public void testAbstractSuper() throws Exception {
        String s=uml("void entry(){Port p=new Real();p.go();}} abstract class Port{public void go(){base();} void base(){}} class Real extends Port{public void go(){super.go();leaf();}void leaf(){}}");
        assertTrue(s,s.indexOf("Real : go")>=0 && s.indexOf(" : base")>s.indexOf("Real : go"));
    }
    public void testInheritedManual() throws Exception {
        var p=opts(); p.getInterfaceImplFilter().put("audit.Port",new ImplementClassFilter("audit.Real"));
        String s=runTree("void entry(Port p){p.go();}} interface Port{void go();} class Parent implements Port {public void go(){leaf();}void leaf(){}} class Real extends Parent{} class Other implements Port{public void go(){}}",p).generatePuml();
        var list=new local.sequence.legacy151.impl.JavaSequenceNavigable(getProject()).findImplementations("audit.Port");
        Files.writeString(out().resolve("manual-menu.txt"),list.toString());
        assertTrue(list.toString(),list.contains("audit.Real"));
        assertTrue(s,s.contains(" : leaf"));
    }
    public void testLocalUnused() throws Exception {
        String s=uml("void entry(){class Unused{void run(){never();}} after();} void after(){} void never(){}}");
        assertTrue(s,s.contains(" : after") && !s.contains(" : never"));
    }
    public void testAnonymousCalledOnce() throws Exception {
        String s=uml("void entry(){new Object(){void run(){leaf();}}.run();}void leaf(){}}");
        assertEquals(s,1L,s.lines().filter(l->l.endsWith(" : leaf")).count());
    }
    public void testNames() throws Exception {
        myFixture.addClass("package one; public class Service { public static void a(){} }");
        myFixture.addClass("package two; public class Service { public static void b(){} }");
        var tree=runTree("void entry(){one.Service.a();two.Service.b();}}",opts());
        var parser=new Parser();parser.parse(tree.generateSequence());
        var names=parser.getObjects().stream().map(ObjectInfo::getFullName).toList();
        Files.writeString(out().resolve("names.txt"),names.toString());
        assertTrue(names.toString(),names.containsAll(List.of("one.Service","two.Service")));
    }
    public void testActor() throws Exception {
        var tree=runTree("void entry(){Actor.fire();}} class Actor{static void fire(){}}",opts());
        var parser=new Parser();parser.parse(tree.generateSequence());
        var names=parser.getObjects().stream().map(ObjectInfo::getFullName).toList();
        assertTrue(names.toString(),names.contains("audit.Actor"));
    }
    public void testConstructorRemove() throws Exception {
        var p=opts();
        var mi=new MethodInfo(new ObjectInfo("audit.Foo",List.of(),1),null,List.of(),Constants.CONSTRUCTOR_METHOD_NAME,"audit.Foo",List.of("n"),List.of("int"),1,2);
        p.exclude(new SingleMethodFilter(mi.getObjectInfo().getFullName(),mi.getRealName(),mi.getArgTypes()));
        String s=runTree("void entry(){new Foo(2);}} class Foo{Foo(int n){leaf();} void leaf(){}}",p).generatePuml();
        assertFalse(s,s.contains(" : leaf"));
    }
    public void testFieldRewrittenOutside() throws Exception {
        String s=uml("void entry(){Holder h=new Holder();h.p=new Blue();h.p.go();}} class Holder{Port p=new Red();} interface Port{void go();} class Red implements Port{public void go(){}} class Blue implements Port{public void go(){}}");
        assertFalse(s,s.contains("Port -> Red : go"));
    }
    public void testFieldConditional() throws Exception {
        String s=uml("Port p; Root(boolean b){if(b)p=new Red();else p=new Blue();} void entry(){p.go();}} interface Port{void go();} class Red implements Port{public void go(){}} class Blue implements Port{public void go(){}}");
        assertFalse(s,s.contains("Port -> Red : go")||s.contains("Port -> Blue : go"));
    }
    public void testGenericOverride() throws Exception {
        String s=uml("void entry(){Port<String> p=new Real();p.go(\"ok\");}} interface Port<T>{void go(T v);} class Real implements Port<String>{public void go(String v){leaf();}void leaf(){}}");
        assertTrue(s,s.contains(" : leaf"));
    }
    public void testMissingClose() throws Exception {
        var tree=runTree("void entry(){ping();}void ping(){}}",opts());
        String text=tree.generateSequence();
        var file=out().resolve("truncated.sdt");
        Files.writeString(file,text.substring(0,text.length()-2));
        var model=new Model();var display=new Display(model,null);
        model.setText(text,this);
        try {
            boolean ok=model.readFromFile(file.toFile());
            assertFalse("Truncated diagram accepted",ok);
            assertEquals(text,model.getText());
        } finally {display.dispose();}
    }
    public void testBrokenJson() throws Exception {
        var tree=runTree("void entry(){ping();}void ping(){}}",opts());
        String text=tree.generateSequence();
        var file=out().resolve("invalid.sdt");
        Files.writeString(file,"({");
        var model=new Model();var display=new Display(model,null);
        model.setText(text,this);
        try{
            boolean ok=model.readFromFile(file.toFile());
            assertFalse(ok);assertEquals(text,model.getText());
        }finally{ Files.writeString(out().resolve("model-after-failure.txt"),model.getText()); display.dispose();}
    }
    public void testRepeatedOrder() throws Exception {
        var t=runTree("void entry(){first().call(1);first().call(2);}Root first(){return this;}void call(int n){}}",opts());
        var parser=new Parser();parser.parse(t.generateSequence());
        var labels=parser.getLinks().stream().filter(l->l instanceof Call).map(l->l.getMethodInfo().getNumbering().getName()).toList();
        assertEquals(List.of("1","1.1","1.2","1.3","1.4"),labels);
        assertEquals("first().call(2)",t.sourceAt(labels.get(4)).getText());
    }
    public void testMethodReference() throws Exception {
        String s=uml("void entry(){Job j=this::leaf; j.run();}void leaf(){}} interface Job{void run();}");
        assertTrue(s,s.contains(" : leaf"));
    }
    public void testCorrectDirectRecursion() throws Exception {
        String s=uml("void entry(){self();} void self(){self();leaf();}void leaf(){}}");
        assertEquals(s,1L,s.lines().filter(l->l.endsWith(" : leaf")).count());
    }

    JTable table(SequenceSettingsComponent c,String id) throws Exception {
        var f=SequenceSettingsComponent.class.getDeclaredField(id);
        f.setAccessible(true);return (JTable)f.get(c);
    }
    public void testSettingsCancel() throws Exception {
        var state=new SequenceSettingsState();
        state.getExcludeList().add(new ExcludeEntry("audit.Root",true));
        var form=new SequenceSettingsComponent();form.reset(state);
        var t=table(form,"_excludeTable");t.setValueAt(false,0,1);
        form.reset(state);
        assertEquals("Reset must discard uncommitted edit",Boolean.TRUE,t.getValueAt(0,1));
    }
    public void testSettingsApply() throws Exception {
        var state=new SequenceSettingsState();
        state.getExcludeList().add(new ExcludeEntry("audit.Root",true));
        var form=new SequenceSettingsComponent();form.reset(state);
        assertFalse("expected clean form before editing",form.isModified(state));
        var t=table(form,"_excludeTable");t.setValueAt(false,0,1);
        form.apply(state);
        assertFalse("Outstanding changes after apply",form.isModified(state));
    }
    public void testRemoveColor() throws Exception {
        var state=new SequenceSettingsState();
        state.getColorMappingList().add(new ColorMapEntry("a.*",java.awt.Color.BLUE));
        state.getColorMappingList().add(new ColorMapEntry("b.*",java.awt.Color.RED));
        state.getExcludeList().add(new ExcludeEntry("ignore.*",true));
        var form=new SequenceSettingsComponent();form.reset(state);
        var t=table(form,"_colorMapTable");
        table(form,"_excludeTable").setRowSelectionInterval(0,0);
        t.setRowSelectionInterval(1,1);
        form.actionPerformed(new java.awt.event.ActionEvent(t,1,"removeColorMapEntry"));
        assertEquals(1,t.getRowCount());assertEquals("a.*",t.getValueAt(0,0));
    }
    public void testInvalidColor() throws Exception {
        var state=SequenceSettingsState.getInstance();
        var original=state.getColorMappingList();
        try{
            state.setColorMappingList(new ArrayList<>(List.of(new ColorMapEntry("audit.*",java.awt.Color.BLUE))));
            var form=new SequenceSettingsComponent();form.reset(state);
            table(form,"_colorMapTable").setValueAt("[",0,0); form.apply(state);
            var t=runTree("void entry(){ping();}void ping(){}}",opts());
            var img=Display.prepare(t.generateSequence());
            new PngExporter(img,java.awt.Color.WHITE).save(out().resolve("color.png"),PngExporter.Mode.ORIGINAL);
        }finally{state.setColorMappingList(original);}
    }
    public void testImplicitConstructorStats() throws Exception {
        var c=source("void entry(){new Helper().ok();}} class Helper{void ok(){}}");
        var g=new SequenceGenerator(opts());g.generate(c.findMethodsByName("entry",false)[0]);
        assertTrue(g.stats().summary(10),g.stats().summary(10).contains("Unresolved calls 0"));
    }
    public void testEmptyDiagram() throws Exception {
        var file=out().resolve("empty.sdt");Files.writeString(file,"");
        var m=new Model();var d=new Display(m,null);
        try{
            var tree=runTree("void entry(){ping();}void ping(){}}",opts());
            m.setText(tree.generateSequence(),this);
            assertFalse("Empty diagram accepted",m.readFromFile(file.toFile()));
            assertEquals(tree.generateSequence(),m.getText());
        }finally{d.dispose();}
    }
    public void testTilesMatchOriginal() throws Exception {
        var tree=runTree("void entry(){"+"ping();".repeat(120)+"}void ping(){}}",opts());
        var e=new PngExporter(Display.prepare(tree.generateSequence()),java.awt.Color.WHITE);
        e.save(out().resolve("original.png"),PngExporter.Mode.ORIGINAL);
        var img=javax.imageio.ImageIO.read(out().resolve("original.png").toFile());
        var zip=out().resolve("check.zip");e.save(zip,PngExporter.Mode.TILES);
        int diff=0;
        try(var z=new java.util.zip.ZipFile(zip.toFile())){
            for(var entry:z.stream().toList()){
                var a=entry.getName().split("[-.]");
                int y0=(Integer.parseInt(a[1])-1)*2048,x0=(Integer.parseInt(a[3])-1)*2048;
                try(var stream=z.getInputStream(entry)){
                    var part=javax.imageio.ImageIO.read(stream);
                    for(int y=0;y<part.getHeight();y++)for(int x=0;x<part.getWidth();x++)
                        if(part.getRGB(x,y)!=img.getRGB(x+x0,y+y0))diff++;
                }
            }
        }
        assertEquals(0,diff);
    }
    public void testTwoAnonymousClasses() throws Exception {
        var t=runTree("void entry(){Runnable r=new Runnable(){public void run(){a();}}; Runnable s=new Runnable(){public void run(){b();}};r.run();s.run();} void a(){} void b(){}}",opts());
        var p=new Parser();p.parse(t.generateSequence());
        var names=p.getObjects().stream().map(ObjectInfo::getFullName).toList();
        assertTrue(names.toString(),names.size()>=4);
    }
}
