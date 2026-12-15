package local.sequence.legacy151;

import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.generator.*;
import local.sequence.legacy151.diagram.*;
import java.nio.file.*;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

public class StressTest extends LightJavaCodeInsightFixtureTestCase {
    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor() { return JAVA_8; }

    public void testCanceledWrite() throws Exception {
        var target=Files.createTempFile(Path.of("build"),"cancel",".puml");
        Files.writeString(target,"original");
        try {
            SafeFiles.replace(target, tmp -> {
                Files.writeString(tmp,"partial");
                throw new ProcessCanceledException();
            });
            fail("Cancellation was swallowed");
        } catch (ProcessCanceledException expected) {
            assertEquals("original", Files.readString(target));
        } finally { Files.deleteIfExists(target); }
    }

    public void testOversize() throws Exception {
        var body=new StringBuilder(); var classes=new StringBuilder();
        for(int i=0;i<240;i++) {
            body.append("OrderService"+i+".processOrder();");
            classes.append("class OrderService"+i+" { static void processOrder(){} } ");
        }
        var c=myFixture.addClass("package audit; public class Root {void entry(){"+body+"}} "+classes);
        var tree=new SequenceGenerator(SequenceParams.fromSettings()).generate(c.findMethodsByName("entry",false)[0]);
        assertEquals(241L, tree.generateText().lines().count());
        var layout=Display.prepare(tree.generateSequence());
        var png=new PngExporter(layout,java.awt.Color.WHITE);
        assertFalse(png.fits());
        var dir=Files.createDirectories(Path.of("build","stress-output"));
        var target=dir.resolve("protected.txt");
        Files.writeString(target,"original");
        try {
            png.save(target,PngExporter.Mode.ORIGINAL);
            fail("Oversize original should have been rejected");
        } catch(java.io.IOException expected) {
            assertTrue(expected.getMessage(),expected.getMessage().contains("heap"));
            assertEquals("original",Files.readString(target));
        }
        var scaled=dir.resolve("scaled.png");
        png.save(scaled,PngExporter.Mode.FIT);
        var small=ImageIO.read(scaled.toFile());
        assertTrue(4L*small.getWidth()*small.getHeight()<png.bytes());
        var tiles=dir.resolve("tiles.zip");
        png.save(tiles,PngExporter.Mode.TILES);
        try(var zip=new ZipFile(tiles.toFile())) {
            long pixels=0;
            for(var item:zip.stream().toList()) {
                try(var in=zip.getInputStream(item)) {
                    var pic=ImageIO.read(in);
                    pixels+=(long)pic.getWidth()*pic.getHeight();
                    pic.flush();
                }
            }
            assertEquals(png.bytes(),4*pixels);
            System.out.println("Oversize: "+png.bytes()+" bytes, scaled "+small.getWidth()+" x "+small.getHeight()+
                    ", "+zip.size()+" tiles, "+pixels+" pixels");
        }
    }
}
