package demo;

/** Java 8 fixture for checking that two calls to the same interface are not a cycle. */
public class DelegationDemo {
    public void entry() {
        Task first = new Wrapper();
        first.run();
    }

    interface Task {
        void run();
    }

    static class Wrapper implements Task {
        public void run() {
            Task next = new Target();
            next.run();
        }
    }

    static class Target implements Task {
        public void run() {
            leaf();
        }

        void leaf() {
            System.out.println("Reached Target.leaf");
        }
    }

    public static void main(String[] args) {
        new DelegationDemo().entry();
    }
}
