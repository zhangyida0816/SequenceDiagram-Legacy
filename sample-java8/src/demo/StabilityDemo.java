package demo;

/** Java 8. Generate entry at depth 10 with Smart interface enabled. */
public class StabilityDemo {
    public void entry() {
        Base service = new Child();
        Job action = service::go;
        service = new Base();
        action.run();
        Holder holder = new Holder();
        holder.port = new Red();
        Job swap = holder::swap;
        swap.run();
        holder.port.go();
        forward(new Wrap());
    }

    interface Job { void run(); }

    static class Base {
        void go() { wrong(); }
    }
    static class Child extends Base {
        @Override void go() { childLeaf(); }
        void childLeaf() { System.out.println("childLeaf"); }
    }

    interface Port { void go(); }
    static class Holder {
        Port port;
        void swap() { port = new Blue(); }
    }
    static class Red implements Port {
        public void go() { wrong(); }
    }
    static class Blue implements Port {
        public void go() { blueLeaf(); }
        void blueLeaf() { System.out.println("blueLeaf"); }
    }

    static void forward(Port p) { p.go(); }
    static class Wrap implements Port {
        public void go() { forward(new Blue()); }
    }

    static void wrong() { throw new AssertionError("Incorrect target"); }
    public static void main(String[] args) { new StabilityDemo().entry(); }
}
