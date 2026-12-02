package javax.microedition.lcdui;
// Java SE shim. The screen is the phone's 240x320 (Nokia 6280); -Doe.width / -Doe.height override it.
public abstract class Displayable {
    protected int width = Integer.getInteger("oe.width", 240), height = Integer.getInteger("oe.height", 320);
    boolean shown;
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public boolean isShown() { return shown; }
    public void setTitle(String s) {}
}
