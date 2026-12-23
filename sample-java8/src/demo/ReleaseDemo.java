package demo;

/** Compare ReleaseDemo.entry with a JDK 8 run at depth 10. */
public class ReleaseDemo {
    private static final StringBuilder log = new StringBuilder();

    public void entry() {
        Holder holder = new Holder();
        holder.port = new Red(holder);
        holder.port.go();
        holder.port.go();

        Factory factory = this::make;
        factory.create().go();
        identity(new Child()).go();

        Base[] items = {new Child()};
        items[0].go();
        Base item = new Child();
        item.getName();
        new Initialized();
        forward(new Wrap(new Wrap(new Blue())));
    }

    interface Port { void go(); }
    static class Holder { Port port; }
    static class Red implements Port {
        final Holder holder;
        Red(Holder holder) { this.holder = holder; }
        public void go() { redLeaf(); holder.port = new Blue(); }
        void redLeaf() { log.append("red "); }
    }
    static class Blue implements Port {
        public void go() { blueLeaf(); }
        void blueLeaf() { log.append("blue "); }
    }

    interface Factory { Base create(); }
    Base make() { return new Child(); }
    <T extends Base> T identity(T item) { return item; }

    static class Base {
        String name;
        void go() { throw new AssertionError("Incorrect dispatch"); }
        String getName() { return name; }
    }
    static class Child extends Base {
        @Override void go() { childLeaf(); }
        @Override String getName() { getterLeaf(); return name; }
        void childLeaf() { log.append("child "); }
        void getterLeaf() { log.append("getter "); }
    }
    static class Parent {
        { parentLeaf(); }
        void parentLeaf() { log.append("parent "); }
    }
    static class Initialized extends Parent {
        Initialized() { super(); }
    }
    static void forward(Port port) { port.go(); }
    static class Wrap implements Port {
        final Port next;
        Wrap(Port next) { this.next = next; }
        public void go() { forward(next); }
    }

    public static void main(String[] args) {
        new ReleaseDemo().entry();
        System.out.println(log);
        if (!"red blue child child child getter parent blue ".equals(log.toString()))
            throw new AssertionError(log);
    }
}
