package javax.microedition.lcdui;
import java.awt.image.BufferedImage;
import java.io.*;
// Java SE shim: an Image is an ARGB BufferedImage. Mutable images start white and opaque, as in MIDP.
public class Image {
    final BufferedImage img;
    private final boolean mutable;
    private Image(BufferedImage i, boolean mutable) { img = i; this.mutable = mutable; }

    public static Image createImage(int w, int h) {
        if (w <= 0 || h <= 0) throw new IllegalArgumentException();
        BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = b.createGraphics();
        g.setColor(java.awt.Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return new Image(b, true);
    }
    public static Image createImage(byte[] data, int off, int len) {
        try { return createImage(new ByteArrayInputStream(data, off, len)); }
        catch (IOException e) { throw new IllegalArgumentException(e.toString()); }
    }
    public static Image createImage(InputStream s) throws IOException {
        BufferedImage in = javax.imageio.ImageIO.read(s);
        if (in == null) throw new IOException("unreadable image");
        return new Image(argb(in), false);
    }
    public static Image createImage(String name) throws IOException {
        InputStream s = Image.class.getResourceAsStream(name);
        if (s == null) throw new IOException(name);
        return createImage(s);
    }
    public static Image createRGBImage(int[] rgb, int w, int h, boolean alpha) {
        BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] px = new int[w * h];
        for (int i = 0; i < px.length; i++) px[i] = alpha ? rgb[i] : rgb[i] | 0xFF000000;
        b.setRGB(0, 0, w, h, px, 0, w);
        return new Image(b, false);
    }
    private static BufferedImage argb(BufferedImage in) {
        BufferedImage b = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = b.createGraphics();
        g.setComposite(java.awt.AlphaComposite.Src);
        g.drawImage(in, 0, 0, null);
        g.dispose();
        return b;
    }
    public boolean isMutable() { return mutable; }
    public Graphics getGraphics() {
        if (!mutable) throw new IllegalStateException();
        return new Graphics(img);
    }
    public int getWidth() { return img.getWidth(); }
    public int getHeight() { return img.getHeight(); }
    public void getRGB(int[] rgb, int off, int scan, int x, int y, int w, int h) { img.getRGB(x, y, w, h, rgb, off, scan); }
}
