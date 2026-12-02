package javax.microedition.lcdui;
import javax.microedition.midlet.MIDlet;
// Java SE shim: one Swing window that shows the current Canvas, scaled by -Doe.scale (default 2).
public class Display {
    private static Display instance;
    private Displayable current;
    private javax.swing.JFrame frame;

    public static synchronized Display getDisplay(MIDlet m) {
        if (instance == null) instance = new Display();
        return instance;
    }
    public void setCurrent(Displayable d) {
        Displayable old = current;
        current = d;
        if (d instanceof Alert) {
            Alert a = (Alert) d;
            System.err.println("[shim] ALERT " + a.getTitle() + ": " + a.getString());
            return;
        }
        if (old instanceof Canvas && old != d) { old.shown = false; ((Canvas) old).hideNotify(); }
        if (d instanceof Canvas) {
            final Canvas c = (Canvas) d;
            try {
                javax.swing.SwingUtilities.invokeAndWait(() -> show(c));
            } catch (Exception e) { throw new RuntimeException(e); }
            c.shown = true;
            c.showNotify();
        }
    }
    public void setCurrent(Alert a, Displayable d) { setCurrent(a); current = d; }
    public Displayable getCurrent() { return current; }
    public boolean vibrate(int ms) { return false; }
    public boolean flashBacklight(int ms) { return false; }

    private void show(Canvas c) {
        if (frame == null) {
            frame = new javax.swing.JFrame(System.getProperty("oe.title", "Orcs & Elves"));
            oe.Icons.apply(frame);
            frame.setDefaultCloseOperation(javax.swing.JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
        }
        frame.getContentPane().removeAll();
        frame.getContentPane().add(c.peer());
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        c.peer().requestFocusInWindow();
    }
}
