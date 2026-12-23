// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram;

import com.intellij.ui.JBColor;
import com.intellij.util.ui.ImageUtil;
import com.intellij.util.ui.UIUtil;
import local.sequence.legacy151.config.ConfigListener;
import local.sequence.legacy151.config.SequenceSettingsState;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;

public class Display extends JComponent implements ModelTextListener, Scrollable, ConfigListener {
    private int _inset = 5;

    private final Model _model;
    private SequenceListener _listener;

    private boolean _initialized = false;
    private final DisplayHeader _displayHeader;
    private Diagram _diagram;
    private Prepared pending;
    private final DisplayMouseAdapter displayMouseAdapter = new DisplayMouseAdapter();

    public record Prepared(Diagram diagram, Dimension body) {
        public Dimension fullSize() {
            Dimension header = diagram.getPreferredHeaderSize();
            return new Dimension(body.width, Math.addExact(header.height, body.height));
        }
    }

    // Use a detached diagram and offscreen font metrics, never a live Swing component on a worker.
    public static Prepared prepare(String text) {
        return prepare(text, new Parser());
    }

    static Prepared prepare(String text, Parser parser) {
        Diagram diagram = new Diagram();
        diagram.build(text, parser);
        Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            setupGraphics(g);
            return new Prepared(diagram, diagram.layoutObjects(g, 5));
        } finally { g.dispose(); }
    }

    public void install(Model.Loaded data) {
        pending = data.layout();
        try { _model.accept(data); }
        finally { pending = null; }
    }

    public void install(String text, Prepared prepared) {
        pending = prepared;
        try { _model.setText(text, this); }
        finally { pending = null; }
    }

    public Display(Model model, SequenceListener listener) {
        _model = model;
        _diagram = new Diagram();
        _listener = listener;
        if (_listener == null)
            _listener = new NullListener();

        setPreferredSize(new Dimension(200, 200));
        setFocusable(true);
        setBackground(JBColor.background());

        addMouseListener(displayMouseAdapter);
        _model.addModelTextListener(this);

        _displayHeader = new DisplayHeader();
        _displayHeader.addMouseListener(displayMouseAdapter);
        _displayHeader.setBackground(getBackground());

        setToolTipText(" ");

        setQuery(model.getText());
    }

    public void dispose() {
        _model.removeModelTextListener(this);
    }

    public void modelTextChanged(ModelTextEvent event) {
        setQuery(event.getText());
    }

    private void setQuery(String query) {
        displayMouseAdapter.selectedScreenObject = null;
        if (pending == null) {
            _diagram.build(query);
            _initialized = false;
        } else {
            _diagram = pending.diagram();
            setPreferredSize(pending.body());
            _initialized = true;
        }
        revalidate();
        repaint();
    }

    public synchronized void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g;
        setupGraphics(g2);

        Insets insets = getInsets();
        g2.translate(insets.left, insets.top);

        if (!_initialized)
            layout(g2);

        _diagram.paint(g2);
    }

    static void setupGraphics(Graphics2D g2) {
        SequenceSettingsState sequenceSettingsState = SequenceSettingsState.getInstance();
        g2.setFont(new Font(sequenceSettingsState.FONT_NAME, Font.PLAIN, sequenceSettingsState.FONT_SIZE));
        if (sequenceSettingsState.USE_ANTIALIASING) {
            HashMap<Object, Object> hintsMap = new HashMap<>();
            hintsMap.put(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.addRenderingHints(hintsMap);
        }
    }

    public String getToolTipText(MouseEvent event) {
        ScreenObject screenObject = _diagram.findScreenObjectByXY(event.getX(), event.getY());
        if (screenObject == null)
            return null;
        return screenObject.getToolTip();
    }

    private void layout(Graphics2D g2) {
        _initialized = true;
        Dimension dimension = _diagram.layoutObjects(g2, _inset);
        setPreferredSize(dimension);
        revalidate();
    }

    public void revalidate() {
        super.revalidate();
        if (_displayHeader != null)
            _displayHeader.revalidate();
    }

    public Diagram getDiagram() {
        return _diagram;
    }

    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? 30 : 60;
    }

    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? 60 : 120;
    }

    public boolean getScrollableTracksViewportWidth() {
        return getParent() instanceof JViewport && getParent().getWidth() > getPreferredSize().width;
//        return false;
    }

    public boolean getScrollableTracksViewportHeight() {
        return getParent() instanceof JViewport && getParent().getHeight() > getPreferredSize().height;
//        return false;
    }

    public void addNotify() {
        super.addNotify();
        SequenceSettingsState.getInstance().addConfigListener(this);
        setScrollPaneHeaderView(getHeader());
    }

    public void removeNotify() {
        SequenceSettingsState.getInstance().removeConfigListener(this);
        setScrollPaneHeaderView(null);
        super.removeNotify();
    }

    private void setScrollPaneHeaderView(Component header) {
        Component component = getParent();
        if (component instanceof JViewport) {
            Container container = component.getParent();
            if (container instanceof JScrollPane) {
                JScrollPane scrollPane = (JScrollPane) container;
                JViewport jViewport = scrollPane.getViewport();
                if (jViewport == null || jViewport.getView() != this)
                    return;
                scrollPane.setColumnHeaderView(header);
            }
        }
    }

    public void configChanged() {
        _initialized = false;
        repaintAll();
    }

    private void repaintAll() {
        _displayHeader.repaint();
        Display.this.repaint();
    }

    public Component getHeader() {
        return _displayHeader;
    }

    public Dimension getFullSize() {
        Dimension size = getPreferredSize();
        return new Dimension(size.width, size.height + _diagram.getPreferredHeaderSize().height);
    }

    public void saveImageToFile(File file) throws IOException {
        new PngExporter(prepare(_model.getText()), getBackground()).save(file.toPath(), PngExporter.Mode.ORIGINAL);
    }

    public void paintComponentWithHeader(Graphics2D graphics) {
        Dimension size = getFullSize();
        graphics.fillRect(0, 0, size.width, size.height);
        _displayHeader.paintComponent(graphics);
        graphics.translate(0, _displayHeader.getHeight());
        paintComponent(graphics);
    }

    private class DisplayHeader extends JComponent {
        public DisplayHeader() {
            setToolTipText(" ");
        }

        public Dimension getPreferredSize() {
            // JBScrollPane 的顶部区域可能延伸到竖向滚动条上方。
            // 在主体画布宽度上补足可见宽度差，让顶部与主体同步滚动，并保留末尾自调用的空间。
            int width = Display.this.getPreferredSize().width;
            if (getParent() instanceof JViewport header && Display.this.getParent() instanceof JViewport body) {
                width += Math.max(0, header.getExtentSize().width - body.getExtentSize().width);
            }
            return new Dimension(width, _diagram.getPreferredHeaderSize().height);
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            setupGraphics(g2);
            _diagram.paintHeader(g2);
        }

        public String getToolTipText(MouseEvent event) {
            return Display.this.getToolTipText(event);
        }
    }

    private class DisplayMouseAdapter extends MouseAdapter {
        private ScreenObject selectedScreenObject;

        public void mouseReleased(MouseEvent e) {
            if (selectedScreenObject != null) {
                selectedScreenObject.setSelected(false);
                selectedScreenObject = null;
                repaint();
            }

            ScreenObject screenObject = _diagram.findScreenObjectByXY(e.getX(), e.getY());
            if (screenObject == null)
                return;
            setSelected(screenObject);
            if (isDoubleClick(e))
                _listener.selectedScreenObject(screenObject);
            else if (e.isPopupTrigger())
                _listener.displayMenuForScreenObject(screenObject, e.getX(), e.getY());
        }

        @Override
        public void mousePressed(MouseEvent e) {

            ScreenObject screenObject = _diagram.findScreenObjectByXY(e.getX(), e.getY());
            if (screenObject == null)
                return;
//            setSelected(screenObject);
            if (e.isPopupTrigger())
                _listener.displayMenuForScreenObject(screenObject, e.getX(), e.getY());
        }

        private boolean isDoubleClick(MouseEvent e) {
            return e.getClickCount() >= 2;
        }

        private void setSelected(ScreenObject screenObject) {
            selectedScreenObject = screenObject;
            selectedScreenObject.setSelected(true);
            repaint();
        }

        private void repaint() {
            repaintAll();
        }
    }

    private static class NullListener implements SequenceListener {
        public void selectedScreenObject(ScreenObject screenObject) {
        }

        public void displayMenuForScreenObject(ScreenObject screenObject, int x, int y) {
        }
    }
}
