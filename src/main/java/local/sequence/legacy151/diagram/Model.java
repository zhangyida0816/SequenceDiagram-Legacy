// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram;

import com.intellij.openapi.diagnostic.Logger;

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

    public record Loaded(File file, String text, Display.Prepared layout) {}

    public static Loaded prepareLoad(File file) throws IOException {
        String text = java.nio.file.Files.readString(file.toPath()).replace("\r\n", "\n").replace('\r', '\n');
        if (text.isBlank()) throw new IOException("Empty SDT file");
        if (!text.endsWith("\n")) text += "\n";
        try {
            return new Loaded(file, text, Display.prepare(text));
        } catch (IllegalArgumentException error) {
            throw new IOException("Invalid or incomplete SDT file", error);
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
