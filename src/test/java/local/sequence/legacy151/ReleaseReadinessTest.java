package local.sequence.legacy151;

import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.diagram.*;
import local.sequence.legacy151.generator.*;
import local.sequence.legacy151.generator.filters.*;
import local.sequence.legacy151.impl.JavaSequenceNavigable;
import local.sequence.legacy151.util.MyPsiUtil;
import org.jetbrains.kotlin.psi.KtFile;
import org.jetbrains.kotlin.psi.KtNamedFunction;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;

public class ReleaseReadinessTest extends LightJavaCodeInsightFixtureTestCase {
    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor() { return JAVA_8; }

    private Path folder() throws Exception {
        return Files.createDirectories(Path.of("build", "release-surface", getName()));
    }

    private CallStack kotlin(String code, SequenceParams params) throws Exception {
        var file = (KtFile) myFixture.configureByText("Entry.kt", "package surface\n" + code);
        var tree = new KtSequenceGenerator(params).generate((KtNamedFunction) file.getDeclarations().getFirst());
        assertFalse(Display.prepare(tree.generateSequence()).diagram().isEmpty());
        Files.writeString(folder().resolve("actual.puml"), tree.generatePuml());
        return tree;
    }

    private List<String> names(CallStack tree) {
        return tree.generatePuml().lines().filter(s -> s.contains(" -> "))
                .map(s -> s.substring(s.indexOf(" : ") + 3)).toList();
    }

    public void testKotlinLocalClassAndFunction() throws Exception {
        var tree = kotlin("fun entry(){ class Local {fun unused(){bad()}}; fun other(){bad()}; ok() }\n" +
                "fun bad(){}\nfun ok(){}", SequenceParams.fromSettings());
        assertEquals(List.of("entry", "ok"), names(tree));
        assertEquals("ok()", tree.sourceAt("1.1").getText());
    }

    public void testKotlinPrivateFilter() throws Exception {
        var params = SequenceParams.fromSettings();
        params.exclude(new NoPrivateMethodsFilter(true));
        var tree = kotlin("fun entry(){ hidden(); visible() }\nprivate fun hidden(){}\nfun visible(){}", params);
        assertEquals(List.of("entry", "visible"), names(tree));
    }

    public void testKotlinConstructorFilter() throws Exception {
        var params = SequenceParams.fromSettings();
        params.exclude(new NoConstructorsFilter(true));
        var tree = kotlin("fun entry(){ Example(); Two(4); visible() }\nclass Example\n" +
                "class Two(val n:Int)\nfun visible(){}", params);
        assertEquals(List.of("entry", "visible"), names(tree));
    }

    public void testKotlinSameNameLocalFunctions() throws Exception {
        var tree = kotlin("fun entry(){ fun go(){ fun go(){leaf()}; go() }; go() }\nfun leaf(){}",
                SequenceParams.fromSettings());
        assertEquals(List.of("entry", "go", "go", "leaf"), names(tree));
    }

    public void testKotlinDefaultsOnlyWhenOmitted() throws Exception {
        var tree = kotlin("fun entry(){ send(7); send(); send(n=3) }\n" +
                "fun send(n:Int=defaultValue()){visible()}\nfun defaultValue():Int=0\nfun visible(){}",
                SequenceParams.fromSettings());
        assertEquals(List.of("entry","send","visible","send","defaultValue","visible","send","visible"), names(tree));
    }

    public void testKotlinTrueRecursion() throws Exception {
        var tree = kotlin("fun entry(){ loop() }\nfun loop(){loop(); after()}\nfun after(){}",
                SequenceParams.fromSettings());
        assertEquals(List.of("entry", "loop", "after"), names(tree));
    }

    public void testKotlinActualConstructorInitializer() throws Exception {
        var tree = kotlin("fun entry(){ Example() }\nclass Example { init {leaf()} }\nfun leaf(){}",
                SequenceParams.fromSettings());
        assertEquals(List.of("entry", "new", "leaf"), names(tree));
    }

    public void testJavaSourceOrderAndPointers() {
        var m = myFixture.addClass("package surface; public class Root{void entry(){Job j=this::leaf;j.run();j.run();}" +
                "void leaf(){}}interface Job{void run();}").getMethods()[0];
        var tree = new SequenceGenerator(SequenceParams.fromSettings()).generate(m);
        assertTrue(tree.sourceAt("1.1").getTextOffset() < tree.sourceAt("1.2").getTextOffset());
        assertEquals("j.run()", tree.sourceAt("1.2").getText());
        assertEquals(List.of("entry","run","leaf","run","leaf"), names(tree));
    }

    public void testJavaFilters() {
        var params = SequenceParams.fromSettings();
        params.exclude(new NoConstructorsFilter(true));
        params.exclude(new NoPrivateMethodsFilter(true));
        var m = myFixture.addClass("package surface; public class Root{void entry(){new A(); hidden();visible();}" +
                "private void hidden(){} void visible(){}}class A{A(){}}").getMethods()[0];
        assertEquals(List.of("entry", "visible"), names(new SequenceGenerator(params).generate(m)));
    }

    public void testAtomicWriteFailure() throws Exception {
        Path target = folder().resolve("旧图.sdt");
        Files.writeString(target,"previous");
        try {
            SafeFiles.replace(target, tmp -> { Files.writeString(tmp, "partial"); throw new IOException("write failed"); });
            fail("Expected a failed write");
        } catch (IOException expected) { assertEquals("write failed", expected.getMessage()); }
        assertEquals("previous", Files.readString(target));
        try (var paths = Files.list(folder())) { assertEquals(1L, paths.count()); }
    }

    public void testSavedDiagramRestoresTreeAndNavigation() throws Exception {
        var root = myFixture.addClass("package surface;public class Root{void entry(){调用();}void 调用(){}}");
        var entry = root.findMethodsByName("entry",false)[0];
        var tree = new SequenceGenerator(SequenceParams.fromSettings()).generate(entry);
        var path = folder().resolve("历史.sdt");
        SafeFiles.writeText(path, "\uFEFF" + tree.generateSequence() + "\r\n");
        var params = SequenceParams.fromSettings();
        var panel = new SequencePanel(new JavaSequenceNavigable(getProject()),null,params);
        assertTrue(panel.loadDiagram(path.toFile()));
        assertEquals(tree.generateSequence(), panel.getModel().getText().stripTrailing());
        assertEquals(tree.generatePuml(), panel.generatePuml());
        var layout = Model.prepareLoad(path.toFile()).layout();
        var png = folder().resolve("历史.png");
        new PngExporter(layout, Color.WHITE).save(png,PngExporter.Mode.ORIGINAL);
        assertEquals(layout.fullSize().width, ImageIO.read(png.toFile()).getWidth());
        var method = MyPsiUtil.findPsiMethod(com.intellij.psi.PsiManager.getInstance(getProject()),
                "surface.Root", "调用", List.of());
        assertNotNull(method);
        assertEquals("调用()", MyPsiUtil.findPsiCallExpression(params.getMethodFilter(),entry,method,1).getText());
    }

    public void testJavaImplicitParentField() {
        var m = myFixture.addClass("package surface;public class Root{void entry(){new Child();}}" +
                "class Parent{int x=init();int init(){return 1;}}class Child extends Parent{Child(){super();}}")
                .getMethods()[0];
        var tree = new SequenceGenerator(SequenceParams.fromSettings()).generate(m);
        assertEquals(List.of("entry","new","new","init"), names(tree));
    }

    public void testRepeatedTypeAtEveryDepth() throws Exception {
        var root = myFixture.addClass(Files.readString(Path.of("validation/dispatch/RepeatedType/Root.java")));
        var entry = root.findMethodsByName("entry",false)[0];
        for (int level = 1; level <= 10; level++) {
            var p = SequenceParams.fromSettings();
            p.setMaxDepth(level);
            var g = new SequenceGenerator(p);
            var tree = g.generate(entry);
            Files.writeString(folder().resolve(level + ".puml"), tree.generatePuml());
            assertEquals("level " + level,level >= 7, names(tree).contains("blueLeaf"));
            assertTrue(g.stats().summary(level).contains("Cycles 0"));
            assertEquals(level > 7, g.stats().summary(level).contains("At limit 0"));
        }
    }

    public void testDemoMatchesJdk8() throws Exception {
        var c = myFixture.addClass(Files.readString(Path.of("sample-java8/src/demo/ReleaseDemo.java")));
        var p = SequenceParams.fromSettings();
        p.setMaxDepth(10);
        p.setSmartInterface(true);
        var g = new SequenceGenerator(p);
        var tree = g.generate(c.findMethodsByName("entry",false)[0]);
        Files.writeString(folder().resolve("actual.puml"),tree.generatePuml());
        Files.writeString(folder().resolve("actual.sdt"),tree.generateSequence());
        Files.writeString(folder().resolve("summary.txt"),g.stats().summary(10));
        assertEquals(List.of("redLeaf","blueLeaf","childLeaf","childLeaf","childLeaf","getterLeaf","parentLeaf","blueLeaf"),
                names(tree).stream().filter(n -> n.endsWith("Leaf")).toList());
        assertTrue(g.stats().summary(10).contains("Cycles 0"));
    }

    public void testKotlinPackageExclude() throws Exception {
        var params = SequenceParams.fromSettings();
        params.exclude(new PackageFilter("surface", false));
        assertEquals(List.of("entry"), names(kotlin("fun entry(){ excluded() }\nfun excluded(){}", params)));
    }

    public void testKotlinClassExcludeWithConstructor() throws Exception {
        var params = SequenceParams.fromSettings();
        params.exclude(new SingleClassFilter("surface.Box"));
        var tree = kotlin("fun entry(){ Box(1).call(); visible() }\nclass Box(val n:Int){fun call(){}}\nfun visible(){}", params);
        assertEquals(List.of("entry","visible"), names(tree));
    }

    public void testKotlinOverloadExcludeAndDeclaration() throws Exception {
        var params = SequenceParams.fromSettings();
        params.exclude(new SingleMethodFilter("surface.Entry_kt","send",List.of("Int")));
        var tree = kotlin("fun entry(){ send(1); send() }\nfun send(n:Int){}\nfun send(){}", params);
        assertEquals(List.of("entry","send"), names(tree));
        assertEquals("send()", tree.sourceAt("1.1").getText());
        assertEquals("fun send(){}", tree.declarationAt("1.1").getText());
    }

    public void testHeaderFitsContent() {
        var cls = myFixture.addClass("package surface;public class Root{void entry(){A.a();B.b();C.c();}}" +
                "class A{static void a(){}}class B{static void b(){}}class C{static void c(){}}");
        var tree = new SequenceGenerator(SequenceParams.fromSettings()).generate(cls.getMethods()[0]);
        var layout = Display.prepare(tree.generateSequence());
        var header = layout.diagram().getPreferredHeaderSize();
        assertTrue(header.width > 0 && header.width <= layout.body().width);
    }

    public void testNestedFilePreservesCurrentDiagram() throws Exception {
        var cls = myFixture.addClass("package surface;public class Root{void entry(){}}");
        var tree = new SequenceGenerator(SequenceParams.fromSettings()).generate(cls.getMethods()[0]);
        var path = folder().resolve("deep.sdt");
        var model = new Model();
        model.setText(tree.generateSequence(),this);
        String one = "(" + tree.getMethod().toJson() + " ";
        Files.writeString(path, one.repeat(257) + ")".repeat(257));
        assertFalse(model.readFromFile(path.toFile()));
        assertEquals(tree.generateSequence(), model.getText());
        Files.writeString(path, one.repeat(64) + ")".repeat(64));
        var restored = Model.prepareLoad(path.toFile());
        assertEquals(64, names(restored.tree()).size());
    }

    public void testInvalidLabelAndMultipleRoots() throws Exception {
        var cls = myFixture.addClass("package surface;public class Root{void entry(){}}");
        var tree = new SequenceGenerator(SequenceParams.fromSettings()).generate(cls.getMethods()[0]);
        var path = folder().resolve("invalid.sdt");
        var model = new Model();
        String good = tree.generateSequence();
        model.setText(good,this);
        for (String bad : List.of(good + good, good.replace("entry","one\\ntwo"),
                good.replace("surface.Root","line\\rbreak"), good.substring(1), "   ", "({})")) {
            Files.writeString(path, bad);
            assertFalse(bad, model.readFromFile(path.toFile()));
            assertEquals(good, model.getText());
        }
    }

    public void testPreviewCountersAndSource() {
        var cls = myFixture.addClass("package surface;public class Root{void entry(){Job[] j={()->leaf()}; j[0].run();}" +
                "void leaf(){}}interface Job{void run();}");
        var generator = new SequenceGenerator(SequenceParams.fromSettings());
        var tree = generator.generate(cls.getMethods()[0]);
        assertEquals(List.of("entry","run","λ→","leaf"), names(tree));
        assertTrue(generator.stats().summary(5).contains("Nodes 4 "));
        assertEquals("j[0].run()",tree.sourceAt("1.1").getText());
        assertEquals("leaf()",tree.sourceAt("1.1.1.1").getText());
        var params = SequenceParams.fromSettings();
        params.setMaxDepth(1);
        tree = new SequenceGenerator(params).generate(cls.getMethods()[0]);
        assertEquals(List.of("entry","run"),names(tree));
    }

    public void testUnusedPreviewCannotRewriteField() {
        var cls = myFixture.addClass("package surface;public class Root{Port p; void entry(){p=new Red();" +
                "Job j=()->p=new Blue();p.go();}}interface Job{void run();}interface Port{void go();}" +
                "class Red implements Port{public void go(){redLeaf();}void redLeaf(){}}" +
                "class Blue implements Port{public void go(){blueLeaf();}void blueLeaf(){}}");
        var generator = new SequenceGenerator(SequenceParams.fromSettings());
        var tree = generator.generate(cls.findMethodsByName("entry",false)[0]);
        assertEquals(List.of("entry","λ→","go","go","redLeaf"),names(tree));
        assertTrue(generator.stats().summary(5).contains("Nodes 5 "));
    }

    public void testUnknownArrayElementNotTreatedAsBase() {
        var cls = myFixture.addClass("package surface;public class Root{void entry(int i){" +
                "Base[] a={new Base(),new Child()};a[i].go();}}" +
                "class Base{void go(){baseLeaf();}void baseLeaf(){}}" +
                "class Child extends Base{void go(){childLeaf();}void childLeaf(){}}");
        var generator = new SequenceGenerator(SequenceParams.fromSettings());
        var tree = generator.generate(cls.getMethods()[0]);
        assertEquals(List.of("entry","go"),names(tree));
        assertTrue(generator.stats().summary(5).contains("Unresolved calls 1"));
    }

    private void assertHiddenWriteIsNotStale(String body, String members) {
        var c = myFixture.addClass("package surface; public class Root {void entry(){" + body + "}" + members +
                "}class H{Port p;} interface Port{void go();}" +
                "class Red implements Port{public void go(){redLeaf();} void redLeaf(){}}" +
                "class Blue implements Port{public void go(){blueLeaf();} void blueLeaf(){}}");
        var p = SequenceParams.fromSettings();
        p.exclude(new NoPrivateMethodsFilter(true));
        var generator = new SequenceGenerator(p);
        var tree = generator.generate(c.findMethodsByName("entry",false)[0]);
        assertFalse(tree.generatePuml(), names(tree).contains("redLeaf"));
        assertFalse(names(tree).contains("hidden"));
        assertTrue(generator.stats().summary(5), generator.stats().summary(5).contains("1 ambiguous"));
    }

    public void testHiddenImplicitReceiver() {
        assertHiddenWriteIsNotStale("p=new Red();hidden();p.go();",
                "Port p;private void hidden(){p=new Blue();}");
    }

    public void testHiddenStatic() {
        assertHiddenWriteIsNotStale("p=new Red();hidden();p.go();",
                "static Port p;private static void hidden(){p=new Blue();}");
    }

    public void testHiddenArrayAliasing() {
        assertHiddenWriteIsNotStale("H h=new H();h.p=new Red(); H[] a={h};hidden(a);h.p.go();",
                "private void hidden(H[] a){a[0].p=new Blue();}");
    }

    public void testHiddenClosure() {
        assertHiddenWriteIsNotStale("H h=new H();h.p=new Red();hidden(()->h.p=new Blue());h.p.go();",
                "interface Job{void run();}private void hidden(Job j){j.run();}");
    }

    public void testHistoricalAmbiguousOffsetFallsBackToDeclaration() {
        var c = myFixture.addClass("package surface; public class Root{void entry(){go();go();} void go(){}}");
        var entry = c.findMethodsByName("entry",false)[0];
        var go = c.findMethodsByName("go",false)[0];
        var filter = SequenceParams.fromSettings().getMethodFilter();
        var first = MyPsiUtil.findPsiCallExpression(filter, entry, go, 1);
        var second = MyPsiUtil.findPsiCallExpression(filter, entry, go, 2);
        assertTrue(first.getTextOffset() < second.getTextOffset());
        assertNull(MyPsiUtil.findPsiCallExpression(filter,entry,go,3));
    }
}
