package javax.microedition.lcdui.game;
import java.awt.image.BufferedImage;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;
// Java SE shim: getGraphics() draws into an off-screen buffer; flushGraphics() publishes a copy of it to the window.
public abstract class GameCanvas extends Canvas {
    public static final int UP_PRESSED = 2, DOWN_PRESSED = 64, LEFT_PRESSED = 4, RIGHT_PRESSED = 32, FIRE_PRESSED = 256, GAME_A_PRESSED = 512, GAME_B_PRESSED = 1024, GAME_C_PRESSED = 2048, GAME_D_PRESSED = 4096;
    private final BufferedImage off;
    private final Graphics offGraphics;
    protected GameCanvas(boolean suppressKeyEvents) {
        off = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB);
        offGraphics = javax.microedition.lcdui.ShimAccess.newGraphics(off);
    }
    protected Graphics getGraphics() { return offGraphics; }
    public int getKeyStates() { return shimKeyStates(); }
    public void flushGraphics() {
        BufferedImage copy = new BufferedImage(off.getWidth(), off.getHeight(), BufferedImage.TYPE_INT_ARGB);
        copy.setRGB(0, 0, off.getWidth(), off.getHeight(), off.getRGB(0, 0, off.getWidth(), off.getHeight(), null, 0, off.getWidth()), 0, off.getWidth());
        shimPublish(copy);
    }
    public void flushGraphics(int x, int y, int w, int h) { flushGraphics(); }
    public void paint(Graphics g) { g.drawImage(javax.microedition.lcdui.Image.createRGBImage(
        off.getRGB(0, 0, off.getWidth(), off.getHeight(), null, 0, off.getWidth()), off.getWidth(), off.getHeight(), false), 0, 0, 0); }
}
