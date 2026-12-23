// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram;

import com.intellij.openapi.diagnostic.Logger;
import local.sequence.legacy151.generator.CallStack;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;

import javax.swing.event.EventListenerList;
import javax.swing.event.SwingPropertyChangeSupport;
import java.beans.PropertyChangeListener;
import java.io.*;

public class Model {

    private static final Logger LOGGER = Logger.getInstance(Model.class);

    private String _queryString = " ";

    private SwingPropertyChangeSupport _changeSupport = null;

    private File _file = null;
    private boolean _modified = false;

    private final EventListenerList _listenerList = new EventListenerList();

    public Model() {
        _changeSupport = new SwingPropertyChangeSupport(this);
    }

    public void addPropertyChangeListener(String propName, PropertyChangeListener listener) {
        _changeSupport.addPropertyChangeListener(propName, listener);
    }

    public void removePropertyChangeListener(String propName, PropertyChangeListener listener) {
        _changeSupport.removePropertyChangeListener(propName, listener);
    }

    public boolean loadNew() {
        setFile(null);
        internalSetText("", this);
        setModified(false);
        return true;
    }

    public record Loaded(File file, String text, Display.Prepared layout, CallStack tree) {}

    public static Loaded prepareLoad(File file) throws IOException {
        // Leave heap for the parsed tree, numbering, links and layout. Check
        // actual reads too, since the file can change after the initial stat.
        Runtime vm = Runtime.getRuntime();
        long budget = (vm.maxMemory() - vm.totalMemory() + vm.freeMemory()) / 16;
        if (Files.size(file.toPath()) > budget) throw new IOException("Insufficient heap to open this SDT file.");
        StringBuilder buffer = new StringBuilder();
        try (var reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            char[] chunk = new char[8192];
            for (int n; (n = reader.read(chunk)) >= 0;) {
                com.intellij.openapi.progress.ProgressManager.checkCanceled();
                if ((long)buffer.length() + n > budget) throw new IOException("SDT file grew while reading.");
                buffer.append(chunk, 0, n);
            }
        }
        String text = buffer.toString().replace("\r\n", "\n").replace('\r', '\n');
        if (text.startsWith("\uFEFF")) text = text.substring(1);
        if (text.isBlank()) throw new IOException("Empty SDT file");
        if (!text.endsWith("\n")) text += "\n";
        try {
            var parser = new Parser(true);
            var layout = Display.prepare(text, parser);
            return new Loaded(file, text, layout, parser.tree());
        } catch (local.sequence.legacy151.generator.DiagramTooLargeException error) {
            throw new IOException(error.getMessage(), error);
        } catch (IllegalArgumentException error) {
            String detail = error.getCause() instanceof IOException cause ? " (" + cause.getMessage() + ")" : "";
            throw new IOException("Invalid or incomplete SDT file" + detail, error);
        }
    }

    void accept(Loaded data) {
        setFile(data.file());
        internalSetText(data.text(), this);
        setModified(false);
    }

    public boolean readFromFile(File f) {
        try {
            accept(prepareLoad(f));
            return true;
        } catch(IOException error) {
            return false;
        }
    }

    public void saved(File file) {
        setFile(file);
        setModified(false);
    }

    public boolean writeToFile(File f) {
        try {
            SafeFiles.writeText(f.toPath(), getText().stripTrailing() + System.lineSeparator());
            saved(f);
            return true;
        } catch(IOException ioe) {
            return false;
        }
    }

    public boolean isModified() {
        return _modified;
    }

    public void setModified(boolean modified) {
        boolean oldModified = _modified;
        _modified = modified;
        if(LOGGER.isDebugEnabled())
            LOGGER.debug("setModified(...) oldModified " + oldModified + " modified " + modified);
        if(modified != oldModified)
            _changeSupport.firePropertyChange("modified", oldModified, modified);
    }

    private void setFile(File f) {
        File oldFile = _file;
        _file = f;
        _changeSupport.firePropertyChange("file", oldFile, _file);
    }

    public String getText() {
        return _queryString;
    }

    public void setText(String s, Object setter) {
        internalSetText(s, setter);
        setModified(true);
    }

    private void internalSetText(String s, Object setter) {
        _queryString = s;
        fireModelTextEvent(s, setter);
    }

    public File getFile() {
        return _file;
    }

    public void addModelTextListener(ModelTextListener l) {
        _listenerList.add(ModelTextListener.class, l);
    }

    public void removeModelTextListener(ModelTextListener l) {
        _listenerList.remove(ModelTextListener.class, l);
    }

    private synchronized void fireModelTextEvent(String s, Object setter) {
        ModelTextEvent mte = new ModelTextEvent(setter, s);
        Object[] listeners = _listenerList.getListenerList();
        for(int i = listeners.length - 2; i >= 0; i -= 2) {
            if(listeners[i] == ModelTextListener.class)
                ((ModelTextListener)listeners[i + 1]).modelTextChanged(mte);
        }
    }

}
