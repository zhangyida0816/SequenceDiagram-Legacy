package local.sequence.legacy151.generator;

import local.sequence.legacy151.generator.filters.*;

public final class AnalysisStats {
    int referencesUnresolved;
    int nodes, cycles, limit, unresolved, interfaces, resolved, ambiguous, noMatch;
    private int accessors, external, constructors, privateMethods, excluded;

    void include(AnalysisStats preview) {
        nodes += preview.nodes;
        cycles += preview.cycles;
        limit += preview.limit;
        unresolved += preview.unresolved;
        referencesUnresolved += preview.referencesUnresolved;
        interfaces += preview.interfaces;
        resolved += preview.resolved;
        ambiguous += preview.ambiguous;
        noMatch += preview.noMatch;
        accessors += preview.accessors;
        external += preview.external;
        constructors += preview.constructors;
        privateMethods += preview.privateMethods;
        excluded += preview.excluded;
    }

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
