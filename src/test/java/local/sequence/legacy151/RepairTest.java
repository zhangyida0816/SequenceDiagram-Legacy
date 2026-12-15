package local.sequence.legacy151;

import com.intellij.psi.PsiClass;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.config.SequenceParamsState;
import local.sequence.legacy151.diagram.*;
import local.sequence.legacy151.generator.*;
import local.sequence.legacy151.generator.filters.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import java.awt.Color;

public class RepairTest extends LightJavaCodeInsightFixtureTestCase {
    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor() { return JAVA_8; }

    private PsiClass source(String code) {
        return myFixture.addClass("package repair; public class Root {" + code + "}" +
                "interface Port {void go();} class Red implements Port {public void go(){}} " +
                "class Blue implements Port {public void go(){}}");
    }

    private CallStack tree(PsiClass c) {
        return new SequenceGenerator(SequenceParams.fromSettings()).generate(c.findMethodsByName("entry",false)[0]);
    }

    public void testReassignment() {
        var c = source("void entry(){Port p=new Red(); p.go(); p=new Blue(); p.go();}");
        var p = SequenceParams.fromSettings();
        p.setSmartInterface(true);
        var result = new SequenceGenerator(p).generate(c.findMethodsByName("entry",false)[0]).generatePuml();
        assertTrue(result, result.contains("Port -> Red : go") && result.contains("Port -> Blue : go"));
    }

    public void testFieldAndConstructor() {
        var c = source("Port r=new Red(); Port b; Root(){this.b=new Blue();} void entry(){ r.go(); b.go(); }");
        var p = SequenceParams.fromSettings();
        p.setSmartInterface(true);
        var result = new SequenceGenerator(p).generate(c.findMethodsByName("entry",false)[0]).generatePuml();
        assertTrue(result, result.contains("Port -> Red : go") && result.contains("Port -> Blue : go"));
    }

    public void testDirectAccessors() {
        var c = source("int n; int getN(){return n;} void setN(int x){this.n=x;} int getTotal(){return calculate();} " +
                "int calculate(){return 1;} void entry(){setN(getN()); getTotal();}");
        String result = tree(c).generatePuml();
        assertFalse(result.contains(" : setN"));
        assertFalse(result.contains(" : getN"));
        assertTrue(result,result.contains(" : calculate"));
    }

    public void testScopeAndPointer() {
        var c=source("interface Work {void run();} void entry(){Work a=()->one();Work b=()->two();send(1);send(2);} " +
                "void one(){} void two(){} void send(int n){}");
        var stack=tree(c);
        assertEquals("one()",stack.sourceAt("1.1.1").getText());
        assertEquals("two()",stack.sourceAt("1.2.1").getText());
        assertEquals("send(2)",stack.sourceAt("1.4").getText());
    }

    public void testRegenerate() {
        var c=source("void entry(Port p){p.go(); one(); hidden();} void one(){two();} void two(){} void hidden(){}");
        var opts=SequenceParams.fromSettings();
        opts.setMaxDepth(1);
        opts.getInterfaceImplFilter().put("repair.Port", new ImplementClassFilter("repair.Red"));
        opts.exclude(new SingleMethodFilter("repair.Root","hidden", java.util.List.of()));
        var panel=new SequencePanel(null,c.findMethodsByName("entry",false)[0],opts);
        panel.generate();
        assertFalse(panel.generatePuml().contains(" : two"));
        var state=SequenceParamsState.getInstance();
        int depth=state.callDepth;
        try {
            state.callDepth=10;
            panel.regenerate();
            var uml=panel.generatePuml();
            assertTrue(uml,uml.contains(" : two") && uml.contains("Port -> Red : go"));
            assertFalse(uml.contains(" : hidden"));
        } finally { state.callDepth=depth; }
    }

    public void testRepeatedBranchesAndLargeTree() {
        var c=source("void entry(){left();right();" + "common();".repeat(1001) +
                "} void left(){common();} void right(){common();} void common(){leaf();} void leaf(){}");
        var uml=tree(c).generatePuml();
        assertEquals(1003L,uml.lines().filter(line->line.endsWith(" : leaf")).count());
    }

    public void testSafeFileFailure() throws Exception {
        Path file=Files.createTempFile(Path.of("build"),"prior",".puml");
        Files.writeString(file,"keep");
        try {
            SafeFiles.replace(file,p -> { Files.writeString(p,"partial"); throw new IOException("stop"); });
            fail();
        } catch (IOException expected) { assertEquals("keep",Files.readString(file)); }
        try { SafeFiles.writeText(file,""); fail(); }
        catch(IOException expected) { assertEquals("keep", Files.readString(file)); }
        Files.delete(file);
    }

    public void testTileAndScale() throws Exception {
        var c=source("void entry(){" + "ping();".repeat(120) + "} void ping(){}");
        var layout=Display.prepare(tree(c).generateSequence());
        var png=new PngExporter(layout, Color.WHITE);
        Path dir=Files.createDirectories(Path.of("build","review-output"));
        var tiles=dir.resolve("tiles.zip");
        png.save(tiles,PngExporter.Mode.TILES);
        try (var zip=new ZipFile(tiles.toFile())) {
            assertTrue(zip.size()>1);
            long pixels=0;
            for(var item:zip.stream().toList()) {
                try (var in=zip.getInputStream(item)) {
                    var image=ImageIO.read(in);
                    pixels+=(long)image.getWidth()*image.getHeight();
                }
            }
            assertEquals(png.bytes(),pixels*4);
        }
        var scaled=dir.resolve("scaled.png");
        png.save(scaled,PngExporter.Mode.FIT);
        assertNotNull(ImageIO.read(scaled.toFile()));
    }
}
