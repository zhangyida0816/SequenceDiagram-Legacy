package local.sequence.legacy151;

import com.intellij.psi.*;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.generator.*;
import local.sequence.legacy151.generator.filters.*;
import local.sequence.legacy151.util.MyPsiUtil;
import java.nio.file.*;

public class ReviewTest extends LightJavaCodeInsightFixtureTestCase {
    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor() { return JAVA_8; }
    private Path evidence(String file) throws java.io.IOException {
        return Files.createDirectories(Path.of("build", "review-output")).resolve(file);
    }
    private SequenceParams opts(boolean smart) {
        var p = new SequenceParams();
        p.setSmartInterface(smart);
        p.setMaxDepth(10);
        p.getMethodFilter().addFilter(new ProjectOnlyFilter(true));
        p.getMethodFilter().addFilter(new NoGetterSetterFilter(true));
        return p;
    }
    private PsiClass source(String methods) {
        return myFixture.addClass("package audit; public class Root { " + methods + " }");
    }
    private String uml(PsiClass c, SequenceParams p, String id) throws Exception {
        var stack = new SequenceGenerator(p).generate(c.findMethodsByName("entry",false)[0]);
        var s = stack.generatePuml();
        Files.writeString(evidence(id + ".puml"),s);
        return s;
    }
    public void testPipelines() throws Exception {
        var c = source("void entry(){ first().second().third(); } Root first(){ return this; } Root second(){ return this; } void third(){}");
        var s = uml(c,opts(false),"pipeline");
        assertEquals(1L,s.lines().filter(l->l.endsWith(" : first")).count());
    }
    public void testLambda() throws Exception {
        var c = source("interface J {void run();} void entry() { J a=()->one(); J b=()->two(); after(); } void one(){} void two(){} void after(){}");
        var s = uml(c,opts(false),"lambdas");
        assertTrue(s.contains(" : two"));
    }
    public void testDispatch() throws Exception {
        var c = myFixture.addClass("package audit; public class Root {void entry(){ Port a=new Red(); Port b=new Blue(); a.go(); b.go(); }} interface Port{void go();} class Red implements Port { public void go(){redLeaf();} void redLeaf(){} } class Blue implements Port {public void go(){blueLeaf();} void blueLeaf(){}}");
        var s = uml(c,opts(true),"dispatch");
        assertTrue(s.contains(" : redLeaf") && s.contains(" : blueLeaf"));
    }
    public void testNavigation() throws Exception {
        var c = source("void entry(){ send(1); send(2); } void send(int n){}");
        var call = MyPsiUtil.findPsiCallExpression(opts(false).getMethodFilter(), c.findMethodsByName("entry",false)[0],c.findMethodsByName("send",false)[0],2);
        assertEquals("send(2)",call.getText());
    }
    public void testManual() throws Exception {
        var c = myFixture.addClass("package audit; public class Root {void entry(Port x){ Port b=new Blue(); x.go(); }} interface Port{void go();} class Red implements Port { public void go(){redLeaf();} void redLeaf(){} } class Blue implements Port {public void go(){blueLeaf();} void blueLeaf(){}}");
        var p=opts(false);
        p.getInterfaceImplFilter().put("audit.Port",new ImplementClassFilter("audit.Red"));
        assertTrue(uml(c,p,"manual").contains(" : redLeaf"));
    }
    public void testInnerClass() throws Exception {
        var c = source("interface J { void run(); } void entry(){ J j=new J(){public void run(){one();}}; after(); } void one(){} void after(){}");
        var s = uml(c,opts(false),"anonymous");
        assertTrue(s.contains("Root -> Root : after"));
    }
    public void testBranchLeak() throws Exception {
        var c = myFixture.addClass("package audit; public class Root {void entry(A a, B b){a.f();b.g();}} interface A{void f();} interface B {void g();} class Both implements A,B {public void f(){} public void g(){wrong();} void wrong(){} } class Other implements A,B {public void f(){} public void g(){right();} void right(){} }");
        var p=opts(false);
        p.getInterfaceImplFilter().put("audit.A",new ImplementClassFilter("audit.Both"));
        p.getInterfaceImplFilter().put("audit.B",new ImplementClassFilter("audit.Other"));
        var s = uml(c,p,"branches");
        assertFalse(s.contains(" : wrong"));
    }

    public void testExportMatchesPanel() throws Exception {
        var c = myFixture.addClass("package audit; public class Root {void entry(Port x){ x.go(); Port b=new Blue(); }} interface Port{void go();} class Red implements Port { public void go(){redLeaf();} void redLeaf(){} } class Blue implements Port {public void go(){blueLeaf();} void blueLeaf(){}}");
        var panel = new SequencePanel(null, c.findMethodsByName("entry",false)[0], opts(false));
        panel.generate();
        var original = panel.getModel().getText();
        var exported = panel.generatePuml();
        Files.writeString(evidence("panel.sdt"),original);
        Files.writeString(evidence("export.puml"),exported);
        assertEquals(original.contains("blueLeaf"),exported.contains("blueLeaf"));
    }
    public void testPackageBoundary() {
        var c = myFixture.addClass("package demo.ordering; public class Entry {public void go(){}}");
        assertTrue(new PackageFilter("demo.order", true).allow(c.findMethodsByName("go",false)[0]));
    }
    public void testSizeEstimate() throws Exception {
        var body=new StringBuilder(); var classes=new StringBuilder();
        for(int i=0;i<240;i++) {
            body.append("OrderService"+i+".processOrder();");
            classes.append("class OrderService"+i+" { static void processOrder(){} } ");
        }
        var c=myFixture.addClass("package audit; public class Root {void entry(){"+body+"}} "+classes);
        var tree=new SequenceGenerator(opts(false)).generate(c.findMethodsByName("entry",false)[0]);
        assertEquals(241L, tree.generateText().lines().count());
        var m = new local.sequence.legacy151.diagram.Model();
        m.setText(tree.generateSequence(),this);
        var display = new local.sequence.legacy151.diagram.Display(m,null);
        var g = new java.awt.image.BufferedImage(50,50,java.awt.image.BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            display.paintComponent(g);
            var size=display.getFullSize();
            Files.writeString(evidence("png-size.txt"),size.width+" x "+size.height+" x 4 = "+(4L*size.width*size.height)+" bytes");
        } finally {g.dispose(); display.dispose();}
    }
    public void testFilteredGetter() throws Exception {
        var c = source("void entry(){ getTotal(); } int getTotal(){ return calculate(); } int calculate(){return 3;}");
        var filtered = uml(c,opts(false),"getter-default");
        var other = new SequenceParams();
        other.setMaxDepth(10);
        other.setSmartInterface(false);
        var unfiltered = uml(c,other,"getter-included");
        assertTrue(unfiltered.contains(" : calculate"));
        assertFalse(filtered.contains(" : calculate"));
    }
}
