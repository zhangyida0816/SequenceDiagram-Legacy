// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator.filters;

import com.intellij.psi.PsiMethod;

import java.util.ArrayList;
import java.util.List;

public class CompositeMethodFilter implements MethodFilter {
    private List<MethodFilter> _filters = new ArrayList<>();

    public void copyFrom(CompositeMethodFilter other) { _filters.addAll(other._filters); }

    public void addFilter(MethodFilter filter) {
        _filters.add(filter);
    }

    public void removeFilter(MethodFilter filter) {
        _filters.remove(filter);
    }

    public MethodFilter firstRejected(PsiMethod method) {
        return firstRejectedExcept(method, null);
    }

    public MethodFilter firstRejectedExcept(PsiMethod method, MethodFilter ignored) {
        for (MethodFilter filter : _filters) if (filter != ignored && !filter.allow(method)) return filter;
        return null;
    }

    @Override public boolean allow(PsiMethod method) {
        return firstRejected(method) == null;
    }
}
