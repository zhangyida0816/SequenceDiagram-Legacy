package local.sequence.legacy151.generator;

/** Abort before replacing a working diagram. The limit follows available heap. */
public final class DiagramTooLargeException extends RuntimeException {
    public DiagramTooLargeException() {
        super("Not enough free memory to render this diagram. Reduce call depth or exclude some classes.");
    }

    static void checkHeadroom(long nodes) {
        // Leave room for the SDT, a pair of links, text, font metrics and layout
        // for each call. This is a safety estimate, not a fixed node cut-off.
        Runtime vm = Runtime.getRuntime();
        long available = vm.maxMemory() - vm.totalMemory() + vm.freeMemory();
        if (available < nodes * 4096L + (16L << 20)) throw new DiagramTooLargeException();
    }
}
