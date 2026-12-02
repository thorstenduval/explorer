package javax.microedition.lcdui;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
// Java SE shim of Canvas: a Swing panel that shows `front`, scaled by -Doe.scale (default 2), and turns AWT key
// events into MIDP key codes: digits, * and # as themselves; arrows -1..-4; Enter or Space -5 (fire);
// Z -6 (left softkey); X -7 (right softkey); Backspace -8 (clear).
public abstract class Canvas extends Displayable {
    public static final int UP = 1, LEFT = 2, DOWN = 6, RIGHT = 5, FIRE = 8, GAME_A = 9, GAME_B = 10, GAME_C = 11, GAME_D = 12;
    public static final int KEY_NUM0 = 48, KEY_NUM1 = 49, KEY_NUM2 = 50, KEY_NUM3 = 51, KEY_NUM4 = 52, KEY_NUM5 = 53, KEY_NUM6 = 54, KEY_NUM7 = 55, KEY_NUM8 = 56, KEY_NUM9 = 57, KEY_STAR = 42, KEY_POUND = 35;

    /** What the panel shows; swapped in whole by flushGraphics / repaint. */
    volatile BufferedImage front = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    private javax.swing.JPanel peer;
    private final Set<Integer> down = new HashSet<>();
    volatile int keyStates;

    protected Canvas() {}
    protected abstract void paint(Graphics g);
    public final void repaint() {
        BufferedImage b = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        paint(new Graphics(b));
        front = b;
        if (peer != null) peer.repaint();
    }
    public final void repaint(int x, int y, int w, int h) { repaint(); }
    public final void serviceRepaints() {}
    public void setFullScreenMode(boolean mode) {}
    protected void keyPressed(int keyCode) {}
    protected void keyReleased(int keyCode) {}
    protected void keyRepeated(int keyCode) {}
    protected void showNotify() {}
    protected void hideNotify() {}
    protected void sizeChanged(int w, int h) {}
    public int getGameAction(int k) {
        switch (k) {
            case -1: case 50: return UP;
            case -2: case 56: return DOWN;
            case -3: case 52: return LEFT;
            case -4: case 54: return RIGHT;
            case -5: case 53: return FIRE;
            case 49: return GAME_A;
            case 51: return GAME_B;
            case 55: return GAME_C;
            case 57: return GAME_D;
            default: throw new IllegalArgumentException("keyCode " + k);
        }
    }
    public int getKeyCode(int a) {
        switch (a) { case UP: return -1; case DOWN: return -2; case LEFT: return -3; case RIGHT: return -4; case FIRE: return -5; default: return 0; }
    }
    public String getKeyName(int k) { return String.valueOf(k); }
    public boolean hasPointerEvents() { return false; }
    protected void pointerPressed(int x, int y) {}
    protected void pointerReleased(int x, int y) {}
    protected void pointerDragged(int x, int y) {}

    private static int midpKey(KeyEvent e) {
        int c = e.getKeyCode();
        switch (c) {
            case KeyEvent.VK_UP: return -1;
            case KeyEvent.VK_DOWN: return -2;
            case KeyEvent.VK_LEFT: return -3;
            case KeyEvent.VK_RIGHT: return -4;
            case KeyEvent.VK_ENTER: case KeyEvent.VK_SPACE: return -5;
            case KeyEvent.VK_Z: return -6;
            case KeyEvent.VK_X: return -7;
            case KeyEvent.VK_BACK_SPACE: return -8;
            case KeyEvent.VK_MULTIPLY: return 42;
            case KeyEvent.VK_ASTERISK: return 42;
            case KeyEvent.VK_NUMBER_SIGN: return 35;
        }
        if (c >= KeyEvent.VK_0 && c <= KeyEvent.VK_9) return 48 + c - KeyEvent.VK_0;
        if (c >= KeyEvent.VK_NUMPAD0 && c <= KeyEvent.VK_NUMPAD9) return 48 + c - KeyEvent.VK_NUMPAD0;
        char ch = e.getKeyChar();
        if (ch == '*' || ch == '#') return ch;
        return 0;
    }
    private static int stateBit(int k) {
        switch (k) { case -1: return 2; case -2: return 64; case -3: return 4; case -4: return 32; case -5: return 256;
            case 49: return 512; case 51: return 1024; case 55: return 2048; case 57: return 4096; default: return 0; }
    }

    /** Shim only (for GameCanvas): show this image in the window. */
    protected final void shimPublish(BufferedImage b) { front = b; if (peer != null) peer.repaint(); }
    /** Shim only (for GameCanvas): the pressed-key bit set. */
    protected final int shimKeyStates() { return keyStates; }

    synchronized javax.swing.JPanel peer() {
        if (peer == null) {
            final int scale = Integer.getInteger("oe.scale", 2);
            peer = new javax.swing.JPanel() {
                protected void paintComponent(java.awt.Graphics g) {
                    g.drawImage(front, 0, 0, width * scale, height * scale, null);
                }
            };
            peer.setPreferredSize(new java.awt.Dimension(width * scale, height * scale));
            peer.setFocusable(true);
            peer.setIgnoreRepaint(false);
            peer.addKeyListener(new java.awt.event.KeyAdapter() {
                public void keyPressed(KeyEvent e) {
                    int k = midpKey(e);
                    if (k == 0) return;
                    boolean repeat;
                    synchronized (down) { repeat = !down.add(k); }
                    keyStates |= stateBit(k);
                    if (repeat) Canvas.this.keyRepeated(k); else Canvas.this.keyPressed(k);
                }
                public void keyReleased(KeyEvent e) {
                    int k = midpKey(e);
                    if (k == 0) return;
                    synchronized (down) { down.remove(k); }
                    keyStates &= ~stateBit(k);
                    Canvas.this.keyReleased(k);
                }
            });
        }
        return peer;
    }
}
