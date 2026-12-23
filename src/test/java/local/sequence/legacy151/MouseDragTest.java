package local.sequence.legacy151;

import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.diagram.Display;
import local.sequence.legacy151.generator.SequenceGenerator;
import local.sequence.legacy151.generator.SequenceParams;
import local.sequence.legacy151.ui.MyButtonlessScrollBarUI;

import javax.swing.*;
import java.awt.event.MouseEvent;

public class MouseDragTest extends LightJavaCodeInsightFixtureTestCase {
    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor() { return JAVA_8; }

    private static void send(JScrollBar bar, int event, int x) {
        int button = event == MouseEvent.MOUSE_DRAGGED ? MouseEvent.NOBUTTON : MouseEvent.BUTTON1;
        int mask = event == MouseEvent.MOUSE_RELEASED ? 0 : MouseEvent.BUTTON1_DOWN_MASK;
        bar.dispatchEvent(new MouseEvent(bar, event, System.currentTimeMillis(), mask, x,
                bar.getHeight() / 2, 1, false, button));
    }

    public void testDragThumbPastRightEdgeAndBack() {
        var root = myFixture.addClass("package drag; public class Root {" +
                "void entry(){new First().one();}} class First {void one(){new Second().two();}}" +
                "class Second {void two(){new FinalParticipant().three();}} class FinalParticipant {void three(){}}");
        var tree = new SequenceGenerator(SequenceParams.fromSettings()).generate(root.findMethodsByName("entry", false)[0]);
        String text = tree.generateSequence();
        // 使用插件实际的滚动条和右下角按钮。默认的 JBScrollBar 可能覆盖画布，
        // 导致测试漏掉竖向滚动条单独占位时顶部和主体的可见宽度差。
        var panel = new SequencePanel(null, null, SequenceParams.fromSettings());
        var pane = (JScrollPane) java.util.Arrays.stream(panel.getComponents())
                .filter(JScrollPane.class::isInstance).findFirst().orElseThrow();
        var display = (Display) pane.getViewport().getView();
        try {
            display.install(text, Display.prepare(text));
            pane.setColumnHeaderView(display.getHeader());
            checkDrag(pane, 210);
            var vertical = pane.getVerticalScrollBar();
            vertical.setOpaque(true);
            for (int width : new int[]{9, 13, 21}) {
                vertical.setPreferredSize(new java.awt.Dimension(width, 80));
                checkDrag(pane, 220 + width);
                assertEquals(width, vertical.getWidth());
            }
            vertical.setOpaque(false);
            checkDrag(pane, 240);
        } finally {
            display.dispose();
        }
    }

    private void checkDrag(JScrollPane pane, int width) {
        var bar = pane.getHorizontalScrollBar();
        pane.setSize(width, 150);
        pane.doLayout();
        var body = pane.getViewport();
        var header = pane.getColumnHeader();
        body.doLayout();
        header.doLayout();
        bar.doLayout();
        int end = body.getViewSize().width - body.getExtentSize().width;
        assertTrue(end > 0);
        assertEquals("effective horizontal range", end,
                header.getViewSize().width - header.getExtentSize().width);
        for (int i = 0; i < 5; i++) {
            var thumb = ((MyButtonlessScrollBarUI) bar.getUI()).getThumbBounds();
            assertTrue(thumb.width > 0);
            send(bar, MouseEvent.MOUSE_PRESSED, (int) thumb.getCenterX());
            for (int extra : new int[]{0, 10, 100, 400, 10, 0}) {
                send(bar, MouseEvent.MOUSE_DRAGGED, bar.getWidth() + extra);
                body.doLayout();
                header.doLayout();
                assertEquals(end, body.getViewPosition().x);
                assertEquals(end, header.getViewPosition().x);
            }
            send(bar, MouseEvent.MOUSE_DRAGGED, -100);
            send(bar, MouseEvent.MOUSE_RELEASED, -100);
            assertEquals(0, body.getViewPosition().x);
            assertEquals(0, header.getViewPosition().x);
        }
    }
}
