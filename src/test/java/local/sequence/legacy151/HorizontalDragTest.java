package local.sequence.legacy151;

import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import com.intellij.ui.components.JBScrollPane;
import local.sequence.legacy151.diagram.Display;
import local.sequence.legacy151.diagram.Model;
import local.sequence.legacy151.generator.SequenceGenerator;
import local.sequence.legacy151.generator.SequenceParams;

import javax.swing.*;

public class HorizontalDragTest extends LightJavaCodeInsightFixtureTestCase {
    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor() { return JAVA_8; }

    private Display diagram(String body) {
        var root = myFixture.addClass("package drag; public class Start {" + body);
        var method = root.findMethodsByName("entry", false)[0];
        String text = new SequenceGenerator(SequenceParams.fromSettings()).generate(method).generateSequence();
        var display = new Display(new Model(), null);
        display.install(text, Display.prepare(text));
        return display;
    }

    private void checkScroll(Display display) {
        try {
            var pane = new JBScrollPane(display, JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,
                    JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS);
            pane.setColumnHeaderView(display.getHeader());
            var body = pane.getViewport();
            var header = pane.getColumnHeader();
            var bar = pane.getHorizontalScrollBar();
            for (int width : new int[]{180, 240, display.getPreferredSize().width + 100, 190}) {
                pane.setSize(width, 145);
                pane.doLayout();
                body.doLayout();
                header.doLayout();
                int end = Math.max(0, body.getViewSize().width - body.getExtentSize().width);
                if (width == 180) assertTrue("Fixture must scroll", end > 0);
                bar.setValueIsAdjusting(true);
                for (int target : new int[]{0, end, end + 50, end + 200, end, end / 2, 0}) {
                    bar.setValue(target);
                    // 滚动位置同步后，重新布局仍可能单独限制顶部的滚动位置。
                    body.doLayout();
                    header.doLayout();
                    assertEquals("scroll position", Math.min(target, end), body.getViewPosition().x);
                    assertEquals("header and lifeline origins at " + target,
                            body.getX() + display.getX(), header.getX() + display.getHeader().getX());
                }
                bar.setValueIsAdjusting(false);
            }
        } finally {
            display.dispose();
        }
    }

    public void testRightEdgeDragAndResize() {
        checkScroll(diagram("void entry(){new Intermediate().work();}} " +
                "class Intermediate {void work(){new LastParticipant().finish();}} " +
                "class LastParticipant {void finish(){}}"));
    }

    public void testSingleParticipant() {
        checkScroll(diagram("void entry(){veryLongSelfCallAtTheRightOfTheDiagram();}" +
                "void veryLongSelfCallAtTheRightOfTheDiagram(){}}"));
    }

    public void testTrailingSelfCall() {
        checkScroll(diagram("void entry(){new Last().work();}} class Last {" +
                "void work(){veryLongSelfCallAtTheRightOfTheDiagram();}" +
                "void veryLongSelfCallAtTheRightOfTheDiagram(){}}"));
    }
}
