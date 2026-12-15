// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram;

import com.intellij.openapi.diagnostic.Logger;

import java.util.ArrayList;
import java.util.List;

public class ObjectInfo extends Info {
    private static final Logger LOGGER = Logger.getInstance(ObjectInfo.class);
    public static final String ACTOR_NAME = "Actor";

    private String _name;
    private String _fullName;
    private int _seq;
    private List<MethodInfo> _methods = new ArrayList<>();

    public ObjectInfo(String name, List<String> attributes, int seq) {
        super(attributes);
        _name = name.substring(name.lastIndexOf('.') + 1);
        _fullName = name;
        _seq = seq;
    }

    public void addMethod(MethodInfo mi) {
        if(LOGGER.isDebugEnabled())
            LOGGER.debug("addMethod(" + mi + ")");
        _methods.add(mi);
    }

    void finishMethods() {
        _methods.sort(java.util.Comparator.comparingInt(MethodInfo::getStartSeq));
    }

    void qualify() { _name = _fullName.equals(ACTOR_NAME) ? "Actor (class)" : _fullName; }

    public List<MethodInfo> getMethods() {
        return _methods;
    }

    public String getName() {
        return _name;
    }

    public String getFullName() {
        return _fullName;
    }

    public String getHtmlPackageName() {
        int index = _fullName.lastIndexOf('.');
        return index != -1 ? _fullName.substring(0, index) : "&lt;default&gt;";
    }

    public int getSeq() {
        return _seq;
    }

    public String toString() {
        return "Object " + _name + " seq " + _seq;
    }

    public int hashCode() {
        return _fullName.hashCode();
    }

    public boolean equals(Object o) {
        return o instanceof ObjectInfo other && isActor() == other.isActor() && _fullName.equals(other._fullName);
    }

    public boolean isActor() {
        return _seq == 0 && _fullName.equals(ACTOR_NAME);
    }
}
