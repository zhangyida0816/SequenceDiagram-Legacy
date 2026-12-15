package local.sequence.legacy151;

import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.generator.*;
import local.sequence.legacy151.generator.filters.*;
import local.sequence.legacy151.diagram.*;
import local.sequence.legacy151.config.ColorMapEntry;
import java.util.List;
import java.nio.file.*;
import java.awt.Color;

public class EdgeTest extends LightJavaCodeInsightFixtureTestCase {
    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor() { return JAVA_8; }

    public void testKotlinToJavaDepth() {
        myFixture.addClass("package cross; public class Worker { public static void start(){step();} static void step(){leaf();} static void leaf(){} }");
        var file = (org.jetbrains.kotlin.psi.KtFile) myFixture.configureByText("Entry.kt",
                "package cross\nfun entry(){ Worker.start() }");
        var entry = (org.jetbrains.kotlin.psi.KtNamedFunction) file.getDeclarations().getFirst();
        for (int depth : new int[]{1,2,3}) {
            var options = SequenceParams.fromSettings();
            options.setMaxDepth(depth);
            var stack = new KtSequenceGenerator(options).generate(entry);
            assertEquals(stack.generatePuml(), depth + 1L, stack.generateText().lines().count());
            assertEquals(depth == 3,stack.generatePuml().contains(" : leaf"));
            assertFalse(Display.prepare(stack.generateSequence()).diagram().isEmpty());
        }
    }

    public void testDistinctAliases() {
        myFixture.addClass("package a; public class Service {public static void send(){}}");
        myFixture.addClass("package b; public class Service {public static void send(){}}");
        var root=myFixture.addClass("package c; public class Actor { void entry(){a.Service.send();b.Service.send();}}");
        var tree=new SequenceGenerator(SequenceParams.fromSettings()).generate(root.getMethods()[0]);
        var uml=tree.generatePuml();
        assertTrue(uml,uml.contains("participant \"a.Service\" as "));
        assertTrue(uml,uml.contains("participant \"b.Service\" as "));
        assertTrue(uml,uml.contains("participant \"c.Actor\" as "));
        assertEquals(2L,uml.lines().filter(l->l.endsWith(" : send")).distinct().count());
    }

    public void testExclusionsAreTransactional() {
        var root=myFixture.addClass("package c; public class Root {void entry(){go();} void go(){}}");
        var options=SequenceParams.fromSettings();
        var draft=options.copy();
        draft.exclude(new SingleMethodFilter("c.Root","go",List.of()));
        draft.getInterfaceImplFilter().put("c.I",new ImplementClassFilter("c.Impl"));
        assertNull(options.getInterfaceImplFilter().get("c.I"));
        assertTrue(new SequenceGenerator(options).generate(root.getMethods()[0]).generatePuml().contains(" : go"));
        assertFalse(new SequenceGenerator(draft).generate(root.getMethods()[0]).generatePuml().contains(" : go"));
    }

    public void testMalformedFilesKeepOriginal() throws Exception {
        var root=myFixture.addClass("package c; public class Root {void entry(){go();} void go(){}}");
        String text=new SequenceGenerator(SequenceParams.fromSettings()).generate(root.getMethods()[0]).generateSequence();
        var file=Files.createTempFile("legacy153",".sdt");
        var model=new Model();
        try {
            Files.writeString(file,text);
            assertTrue(model.readFromFile(file.toFile()));
            for (String bad:List.of(text+text,"({})","({\"_methodName\":\"bad\"})",text+")","garbage")) {
                Files.writeString(file,bad);
                assertFalse(model.readFromFile(file.toFile()));
                assertEquals(text+"\n",model.getText());
            }
        } finally { Files.deleteIfExists(file); }
    }

    public void testColorGlobs() {
        assertTrue(new ColorMapEntry("demo.*",Color.RED).matches("demo.Foo"));
        assertTrue(new ColorMapEntry("demo.Outer$Inner",Color.RED).matches("demo.Outer$Inner"));
        assertFalse(new ColorMapEntry("[",Color.RED).matches("demo.Foo"));
        assertFalse(new ColorMapEntry().matches("demo.Foo"));
    }

    public void testInheritedDefault() {
        var root=myFixture.addClass("package c; public class Root {void entry(){A a=new B();a.go();}} "+
                "interface A{default void go(){leaf();} static void leaf(){}} class B implements A{}");
        var uml=new SequenceGenerator(SequenceParams.fromSettings()).generate(root.getMethods()[0]).generatePuml();
        assertEquals(uml,1L,uml.lines().filter(l->l.endsWith(" : leaf")).count());
    }
    public void testAnonymousBodiesOnce() {
        var root=myFixture.addClass("package c; public class Root {void entry(){Job a=new Job(){public void run(){one();}};"+
            "Job b=new Job(){public void run(){two();}};a.run();b.run();} void one(){} void two(){}} interface Job{void run();}");
        var tree=new SequenceGenerator(SequenceParams.fromSettings()).generate(root.getMethods()[0]);
        var uml=tree.generatePuml();
        for (String name : List.of("one","two"))
            assertEquals(uml,1L,uml.lines().filter(l->l.endsWith(" : "+name)).count());
    }

    public void testNoFalseRecursionOnDecorator() {
        var root=myFixture.addClass("package c; public class Root {void entry(){A a=new W();a.go();}} "+
            "interface A{void go();} class W implements A{public void go(){A b=new End();b.go();}} "+
            "class End implements A{public void go(){leaf();} void leaf(){}}");
        int last=0;
        for(int depth=1;depth<=10;depth++) {
            var options=SequenceParams.fromSettings();options.setMaxDepth(depth);
            var generator=new SequenceGenerator(options);
            var tree=generator.generate(root.getMethods()[0]);
            int count=(int)tree.generateText().lines().count();
            assertTrue(tree.generatePuml(),count>=last);
            assertTrue(generator.stats().summary(depth).contains("Cycles 0"));
            last=count;
        }
        assertEquals(6,last);
    }
}
