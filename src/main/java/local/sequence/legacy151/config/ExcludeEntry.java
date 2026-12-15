// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.config;

import com.intellij.util.xmlb.annotations.Tag;

@Tag("excludeEntry")
public class ExcludeEntry {
    private String _excludeName;
    private boolean _isEnabled;

    public ExcludeEntry() {}

    public ExcludeEntry(String excludeName, boolean enabled) {
        _excludeName = excludeName;
        _isEnabled = enabled;
    }

    public String getExcludeName() {
        return _excludeName;
    }

    public void setExcludeName(String excludeName) {
        _excludeName = excludeName;
    }

    public boolean isEnabled() {
        return _isEnabled;
    }

    public void setEnabled(boolean enabled) {
        _isEnabled = enabled;
    }
}
