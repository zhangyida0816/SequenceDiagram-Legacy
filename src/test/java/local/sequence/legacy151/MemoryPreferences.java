package local.sequence.legacy151;

import java.util.HashMap;
import java.util.Map;
import java.util.prefs.*;

// Isolate JBR test preferences from the Windows user registry. Test classpath only.
public final class MemoryPreferences implements PreferencesFactory {
    private final Node system = new Node(null, "");
    private final Node user = new Node(null, "");
    public Preferences systemRoot() { return system; }
    public Preferences userRoot() { return user; }

    private static class Node extends AbstractPreferences {
        private final Map<String,String> values = new HashMap<>();
        private final Map<String,Node> nodes = new HashMap<>();
        Node(Node parent, String name) { super(parent, name); }
        protected void putSpi(String key, String value) { values.put(key, value); }
        protected String getSpi(String key) { return values.get(key); }
        protected void removeSpi(String key) { values.remove(key); }
        protected String[] keysSpi() { return values.keySet().toArray(String[]::new); }
        protected String[] childrenNamesSpi() { return nodes.keySet().toArray(String[]::new); }
        protected Node childSpi(String name) { return nodes.computeIfAbsent(name, n -> new Node(this, n)); }
        protected void removeNodeSpi() { ((Node)parent()).nodes.remove(name()); }
        protected void syncSpi() {}
        protected void flushSpi() {}
    }
}
