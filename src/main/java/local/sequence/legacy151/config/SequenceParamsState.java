// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.config;

import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.util.xmlb.XmlSerializerUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@State(name = "sequenceLegacy151Params", storages = {@Storage("sequenceLegacy151.xml")})
public class SequenceParamsState implements PersistentStateComponent<SequenceParamsState> {
    public int callDepth = 5;
    public boolean projectClassesOnly = true;
    public boolean noGetterSetters = true;
    public boolean simpleAccessorsOnly = true;
    public boolean noPrivateMethods = false;
    public boolean noConstructors = false;
    public boolean smartInterface = false;

    public static int clampDepth(int value) { return Math.max(1, Math.min(10, value)); }

    public SequenceParamsState() {
    }

    public static @NotNull SequenceParamsState getInstance() {
        return com.intellij.openapi.application.ApplicationManager.getApplication().getService(SequenceParamsState.class);
    }

    @Override
    public @Nullable SequenceParamsState getState() {
        return this;
    }

    @Override
    public void loadState(@NotNull SequenceParamsState state) {
        XmlSerializerUtil.copyBean(state, this);
        callDepth = clampDepth(callDepth);
    }
}
