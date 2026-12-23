package demo;

/** Run with Java 8 or generate a diagram from entry at depth 10 with Smart interface enabled. */
public class DispatchDemo {
    public void entry() {
        Base service = new Derived();
        service.go();
        Job job = this::unexpected;
        job.reset();
        Holder h = new Holder();
        h.port = new Red();
        h.swap();
        h.port.go();
    }

    static class Base {
        void go() { unexpected(); }
        void unexpected() { throw new AssertionError("base"); }
    }
    static final class Derived extends Base {
        @Override void go() { childLeaf(); }
        void childLeaf() { System.out.println("childLeaf"); }
    }
    interface Job {
        void run();
        default void reset() { rightLeaf(); }
        default void rightLeaf() { System.out.println("rightLeaf"); }
    }
    void unexpected() { throw new AssertionError("callback"); }

    interface Port { void go(); }
    static final class Red implements Port {
        public void go() { throw new AssertionError("red"); }
    }
    static final class Blue implements Port {
        public void go() { blueLeaf(); }
        void blueLeaf() { System.out.println("blueLeaf"); }
    }
    static final class Holder {
        Port port;
        void swap() { port = new Blue(); }
    }
    public static void main(String[] args) { new DispatchDemo().entry(); }
}
