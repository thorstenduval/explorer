package javax.microedition.lcdui;
// Java SE shim: an Alert is only printed to stderr (the game shows one for fatal errors).
public class Alert extends Displayable {
    public static final int FOREVER = -2;
    private String title, text;
    public Alert(String title) { this.title = title; }
    public Alert(String title, String text, Image img, AlertType type) { this.title = title; this.text = text; }
    public void setType(AlertType t) {}
    public void setString(String s) { text = s; }
    public String getString() { return text; }
    public void setTimeout(int t) {}
    public String getTitle() { return title; }
}
