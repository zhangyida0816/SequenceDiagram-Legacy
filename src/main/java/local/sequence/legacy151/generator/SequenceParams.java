// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator;

import local.sequence.legacy151.config.SequenceSettingsState;
import local.sequence.legacy151.config.ExcludeEntry;
import local.sequence.legacy151.generator.filters.CompositeMethodFilter;
import local.sequence.legacy151.generator.filters.InterfaceImplFilter;
import local.sequence.legacy151.generator.filters.PackageFilter;
import local.sequence.legacy151.generator.filters.SingleClassFilter;

import java.util.List;
import local.sequence.legacy151.config.SequenceParamsState;
import local.sequence.legacy151.generator.filters.NoGetterSetterFilter;
import local.sequence.legacy151.generator.filters.NoPrivateMethodsFilter;
import local.sequence.legacy151.generator.filters.NoConstructorsFilter;
import local.sequence.legacy151.generator.filters.ProjectOnlyFilter;
import local.sequence.legacy151.generator.filters.MethodFilter;

public class SequenceParams {
    private static final String PACKAGE_INDICATOR = ".*";
    private static final String RECURSIVE_PACKAGE_INDICATOR = ".**";

    private int _maxDepth = 5;
    private boolean _allowRecursion = false;
    private boolean smartInterface = true;
    private final CompositeMethodFilter _methodFilter = new CompositeMethodFilter();
    private final InterfaceImplFilter _implFilter = new InterfaceImplFilter();

    public SequenceParams() { this(true); }

    private SequenceParams(boolean readDefaults) {
        if (!readDefaults) return;
        List<ExcludeEntry> excludeList = SequenceSettingsState.getInstance().getExcludeList();
        for (ExcludeEntry excludeEntry : excludeList) {
            if (!excludeEntry.isEnabled())
                continue;
            String excludeName = excludeEntry.getExcludeName();
            if (excludeName.endsWith(PACKAGE_INDICATOR)) {
                int index = excludeName.lastIndexOf(PACKAGE_INDICATOR);
                _methodFilter.addFilter(new PackageFilter(excludeName.substring(0, index)));
            } else if (excludeName.endsWith(RECURSIVE_PACKAGE_INDICATOR)) {
                int index = excludeName.lastIndexOf(RECURSIVE_PACKAGE_INDICATOR);
                _methodFilter.addFilter(new PackageFilter(excludeName.substring(0, index), true));
            } else
                _methodFilter.addFilter(new SingleClassFilter(excludeName));
        }
    }

    private final List<MethodFilter> localExclusions = new java.util.ArrayList<>();

    public void exclude(MethodFilter filter) {
        localExclusions.add(filter);
        _methodFilter.addFilter(filter);
    }

    public static SequenceParams fromSettings() {
        var state = SequenceParamsState.getInstance();
        var params = new SequenceParams();
        params.setMaxDepth(state.callDepth);
        params.setSmartInterface(state.smartInterface);
        params._methodFilter.addFilter(new ProjectOnlyFilter(state.projectClassesOnly));
        params._methodFilter.addFilter(new NoGetterSetterFilter(state.noGetterSetters, state.simpleAccessorsOnly));
        params._methodFilter.addFilter(new NoPrivateMethodsFilter(state.noPrivateMethods));
        params._methodFilter.addFilter(new NoConstructorsFilter(state.noConstructors));
        return params;
    }

    public SequenceParams copy() {
        SequenceParams result = new SequenceParams(false);
        result._maxDepth = _maxDepth;
        result._allowRecursion = _allowRecursion;
        result.smartInterface = smartInterface;
        result._methodFilter.copyFrom(_methodFilter);
        result._implFilter.copyFrom(_implFilter);
        result.localExclusions.addAll(localExclusions);
        return result;
    }

    public SequenceParams refreshed() {
        var latest = fromSettings();
        latest._implFilter.copyFrom(_implFilter);
        localExclusions.forEach(latest::exclude);
        return latest;
    }

    public int getMaxDepth() {
        return _maxDepth;
    }

    public void setMaxDepth(int maxDepth) {
        this._maxDepth = SequenceParamsState.clampDepth(maxDepth);
    }

    public boolean isNotAllowRecursion() {
        return !_allowRecursion;
    }

    public void setAllowRecursion(boolean allowRecursion) {
        this._allowRecursion = allowRecursion;
    }

    public boolean isSmartInterface() {
        return smartInterface;
    }

    public void setSmartInterface(boolean smartInterface) {
        this.smartInterface = smartInterface;
    }

    public CompositeMethodFilter getMethodFilter() {
        return _methodFilter;
    }

    public InterfaceImplFilter getInterfaceImplFilter() {
        return _implFilter;
    }
}

