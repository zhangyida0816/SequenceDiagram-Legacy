// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator.filters;


import java.util.HashMap;

/**
 * &copy; fanhuagang@gmail.com
 * Created by van on 17/10/2016.
 */
public class InterfaceImplFilter {
    private HashMap<String, MethodFilter> filters = new HashMap<>();

    public void clear() {
        filters.clear();
    }

    public void put(String key, MethodFilter filter) {
        filters.put(key, filter);
    }

    public MethodFilter get(String key) {
        return filters.get(key);
    }

    public void copyFrom(InterfaceImplFilter previous) {
        filters.putAll(previous.filters);
    }
}
