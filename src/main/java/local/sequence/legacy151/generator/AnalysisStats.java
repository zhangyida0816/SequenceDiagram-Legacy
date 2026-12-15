package local.sequence.legacy151.generator;

import local.sequence.legacy151.generator.filters.*;

public final class AnalysisStats {
    int referencesUnresolved;
    int nodes, cycles, limit, unresolved, interfaces, resolved, ambiguous, noMatch;
    private int accessors, external, constructors, privateMethods, excluded;

    void filtered(MethodFilter reason) {
        if (reason instanceof NoGetterSetterFilter) accessors++;
        else if (reason instanceof ProjectOnlyFilter) external++;
        else if (reason instanceof NoConstructorsFilter) constructors++;
        else if (reason instanceof NoPrivateMethodsFilter) privateMethods++;
        else excluded++;
    }

    public String summary(int depth) {
        return "Depth limit " + depth + "   |   Nodes " + nodes + "   |   At limit " + limit
                + "   |   Cycles " + cycles + "   |   Unresolved calls " + unresolved
                + (referencesUnresolved == 0 ? "" : " (method references: " + referencesUnresolved + ")")
                + "   |   Interfaces/abstract: " + resolved + "/" + interfaces
                + " matched, " + ambiguous + " ambiguous, " + noMatch + " unmatched";
    }

    public String details() {
        return "Skipped: accessors " + accessors + ", external " + external + ", constructors " + constructors
                + ", private " + privateMethods + ", excluded " + excluded;
    }
}
