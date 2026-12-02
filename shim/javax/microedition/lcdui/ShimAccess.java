package javax.microedition.lcdui;
// Shim internals that GameCanvas (another package) needs.
public final class ShimAccess {
    private ShimAccess() {}
    /** Delivers a key press (and release) to the current Canvas, as if typed. */
    public static void key(Display d, int keyCode) {
        Displayable c = d.getCurrent();
        if (c instanceof Canvas) { ((Canvas) c).keyPressed(keyCode); ((Canvas) c).keyReleased(keyCode); }
    }
    /** Saves what the current Canvas shows (unscaled PNG), for runs without anyone watching. */
    public static void snapshot(Display d, java.io.File f) throws java.io.IOException {
        Displayable c = d.getCurrent();
        if (c instanceof Canvas) javax.imageio.ImageIO.write(((Canvas) c).front, "png", f);
    }
    public static Graphics newGraphics(java.awt.image.BufferedImage target) { return new Graphics(target); }
}
