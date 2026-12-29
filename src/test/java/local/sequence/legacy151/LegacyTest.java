package local.sequence.legacy151;

import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.psi.PsiClass;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.config.*;
import local.sequence.legacy151.diagram.Display;
import local.sequence.legacy151.diagram.Model;
import local.sequence.legacy151.generator.*;
import local.sequence.legacy151.generator.filters.*;
import local.sequence.legacy151.ui.Welcome;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;

public class LegacyTest extends LightJavaCodeInsightFixtureTestCase {
    private PsiClass example;
    private final Path out = Path.of("build/sample-output").toAbsolutePath();

    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor() { return JAVA_8; }

    @Override protected void setUp() throws Exception {
        super.setUp();
        example = myFixture.addClass(Files.readString(Path.of("sample-java8/src/demo/Example.java")));
        Files.createDirectories(out);
    }

    private SequenceParams options(int depth) {
        var p = new SequenceParams();
        p.setMaxDepth(depth);
        p.setSmartInterface(false);
        p.getMethodFilter().addFilter(new ProjectOnlyFilter(true));
        p.getMethodFilter().addFilter(new NoGetterSetterFilter(true));
        return p;
    }
    private CallStack tree(String name, SequenceParams p) {
        return new SequenceGenerator(p).generate(example.findMethodsByName(name, false)[0]);
    }
    public void testModernGeneratorAcceptsJavaOnly() {
        var params = options(5);
        assertTrue(GeneratorFactory.createGenerator(com.intellij.lang.java.JavaLanguage.INSTANCE, params) instanceof SequenceGenerator);
        try {
            GeneratorFactory.createGenerator(com.intellij.lang.Language.ANY, params);
            fail("Non-Java language must be rejected");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("Only Java"));
        }
    }

    public void testOrdinaryDepth() {
        for (int n : new int[]{1,5,10}) {
            var tree = tree("step0", options(n));
            assertEquals(n+1L, tree.generateText().lines().count());
            assertTrue(tree.generatePuml().contains(" : step" + n + "\n"));
        }
    }
    public void testNineInterfaces() throws Exception {
        for (int n : new int[]{1,5,10}) {
            var stack = tree("deep", options(n));
            var uml = stack.generatePuml();
            Files.writeString(out.resolve("deep-" + n + ".puml"), uml);
            assertEquals(uml, n == 10, uml.contains("Impl9 -> Worker : leaf"));
            assertEquals(uml, n * 2L, stack.generateText().lines().count());
        }
    }
    public void testSmartAndSelectedImplementation() {
        var p = options(10);
        p.setSmartInterface(true);
        var result = tree("multiple", p).generatePuml();
        assertTrue(result, result.contains("Blue -> Worker : leaf"));
        assertFalse(result.contains("Red : choose"));
        p = options(10);
        p.getInterfaceImplFilter().put("demo.Choice",new ImplementClassFilter("demo.Blue"));
        assertTrue(tree("ambiguous", p).generatePuml().contains("Blue -> Worker : leaf"));
    }
    public void testLambdaAndCycles() {
        assertTrue(tree("lambda",options(10)).generatePuml().contains("Worker : leaf"));
        assertEquals(1L, tree("self",options(10)).generateText().lines().count());
        assertEquals(2L, tree("a",options(10)).generateText().lines().count());
    }
    public void testWide() {
        var w = myFixture.addClass("package demo; public class Wide { public void wide() {" +
            "Worker.leaf();".repeat(600) + "} }");
        long start = System.nanoTime();
        var stack = new SequenceGenerator(options(10)).generate(w.getMethods()[0]);
        long count = stack.generateText().lines().count();
        System.out.println("Wide: " + count + " nodes, " + (System.nanoTime()-start)/1000000 + " ms");
        assertEquals(601L, count);
    }
    public void testNavigation() {
        var from = example.findMethodsByName("step0",false)[0];
        var to = example.findMethodsByName("step1",false)[0];
        var call = local.sequence.legacy151.util.MyPsiUtil.findPsiCallExpression(options(10).getMethodFilter(),from,to,1);
        assertNotNull(call);
        assertEquals("step1()",call.getText());
        assertEquals(from.getTextOffset()+from.getText().indexOf("step1()")-from.getText().indexOf("step0"),call.getTextOffset());
    }
    public void testUi() {
        assertTrue(ActionManager.getInstance().getAction("SequenceLegacy151.ShowDiagram") instanceof ShowSequenceAction);
        assertEquals(5,SequenceParamsState.getInstance().callDepth);
        var config = new SequenceSettingsConfigurable();
        try {
            assertNotNull(config.createComponent());
            config.reset();
        } finally { config.disposeUIResources(); }
        assertNotNull(new Welcome().getMainPanel());
    }
    public void testPanelExportAndLoad() throws Exception {
        var panel = new SequencePanel(null, example.findMethodsByName("deep",false)[0], options(10));
        panel.generate();
        assertTrue(panel.generatePuml().contains("Impl9 -> Worker : leaf"));
        var file = out.resolve("deep.sdt").toFile();
        assertTrue(panel.getModel().writeToFile(file));
        var restored = new Model();
        assertTrue(restored.readFromFile(file));
        // 1.5.1 normalizes each saved line to an LF on load.
        assertEquals(panel.getModel().getText() + "\n",restored.getText());
        var display = new Display(restored,null);
        var g = new BufferedImage(50,50,BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            display.paintComponent(g);
            display.getHeader().setSize(display.getHeader().getPreferredSize());
            var png = out.resolve("deep.png").toFile();
            display.saveImageToFile(png);
            var image = ImageIO.read(png);
            assertTrue(image.getWidth() > 200);
            assertTrue(image.getHeight() > 200);
        } finally { g.dispose(); display.dispose(); }
    }
}
