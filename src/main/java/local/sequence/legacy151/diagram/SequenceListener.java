// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.diagram;

public interface SequenceListener {
    void selectedScreenObject(ScreenObject screenObject);

    void displayMenuForScreenObject(ScreenObject screenObject, int x, int y);
}
