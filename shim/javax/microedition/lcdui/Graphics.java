package javax.microedition.lcdui;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
// Java SE shim over Graphics2D (no antialiasing). Clip and translate follow Java2D, which matches MIDP:
// the clip is kept in device space, getClip* report it in the translated coordinates.
public class Graphics {
    public static final int HCENTER = 1, VCENTER = 2, LEFT = 4, RIGHT = 8, TOP = 16, BOTTOM = 32, BASELINE = 64;
    private final Graphics2D g;
    private final int w, h;
    private int tx, ty;

    Graphics(BufferedImage target) {
        g = target.createGraphics();
        w = target.getWidth(); h = target.getHeight();
        g.setClip(0, 0, w, h);
        g.setColor(Color.BLACK);
    }
    public void setColor(int rgb) { g.setColor(new Color(rgb & 0xFFFFFF)); }
    public void setColor(int r, int gr, int b) { g.setColor(new Color(r & 255, gr & 255, b & 255)); }
    public void fillRect(int x, int y, int rw, int rh) { if (rw > 0 && rh > 0) g.fillRect(x, y, rw, rh); }
    public void fillArc(int x, int y, int aw, int ah, int s, int a) { g.fillArc(x, y, aw, ah, s, a); }
    public void drawRect(int x, int y, int rw, int rh) { if (rw >= 0 && rh >= 0) g.drawRect(x, y, rw, rh); }
    public void drawLine(int x1, int y1, int x2, int y2) { g.drawLine(x1, y1, x2, y2); }
    public void fillTriangle(int x1, int y1, int x2, int y2, int x3, int y3) {
        g.fillPolygon(new int[] {x1, x2, x3}, new int[] {y1, y2, y3}, 3);
        g.drawPolygon(new int[] {x1, x2, x3}, new int[] {y1, y2, y3}, 3);
    }
    public void setClip(int x, int y, int cw, int ch) { g.setClip(x, y, Math.max(cw, 0), Math.max(ch, 0)); }
    public void clipRect(int x, int y, int cw, int ch) { g.clipRect(x, y, Math.max(cw, 0), Math.max(ch, 0)); }
    public void translate(int dx, int dy) { tx += dx; ty += dy; g.translate(dx, dy); }
    public int getTranslateX() { return tx; }
    public int getTranslateY() { return ty; }
    public int getClipX() { return g.getClipBounds().x; }
    public int getClipY() { return g.getClipBounds().y; }
    public int getClipWidth() { return g.getClipBounds().width; }
    public int getClipHeight() { return g.getClipBounds().height; }

    private int ax(int x, int iw, int anchor) {
        if ((anchor & HCENTER) != 0) return x - iw / 2;
        if ((anchor & RIGHT) != 0) return x - iw;
        return x;
    }
    private int ay(int y, int ih, int anchor) {
        if ((anchor & VCENTER) != 0) return y - ih / 2;
        if ((anchor & BOTTOM) != 0) return y - ih;
        return y;
    }
    public void drawImage(Image img, int x, int y, int anchor) {
        g.drawImage(img.img, ax(x, img.getWidth(), anchor), ay(y, img.getHeight(), anchor), null);
    }
    /** transform: Sprite.TRANS_* (0 none, 1 mirror+rot180, 2 mirror, 3 rot180, 4 mirror+rot270, 5 rot90, 6 rot270, 7 mirror+rot90). */
    public void drawRegion(Image src, int xs, int ys, int rw, int rh, int transform, int xd, int yd, int anchor) {
        if (rw <= 0 || rh <= 0) return;
        if (xs < 0 || ys < 0 || xs + rw > src.getWidth() || ys + rh > src.getHeight()) throw new IllegalArgumentException("region");
        boolean swap = transform >= 4;
        int dw = swap ? rh : rw, dh = swap ? rw : rh;
        BufferedImage out;
        if (transform == 0) {
            out = src.img.getSubimage(xs, ys, rw, rh);
        } else {
            out = new BufferedImage(dw, dh, BufferedImage.TYPE_INT_ARGB);
            int[] in = new int[rw * rh];
            src.img.getRGB(xs, ys, rw, rh, in, 0, rw);
            int[] o = new int[dw * dh];
            for (int dy = 0; dy < dh; dy++) for (int dx = 0; dx < dw; dx++) {
                int sx, sy;
                switch (transform) {
                    case 1: sx = dx; sy = rh - 1 - dy; break;
                    case 2: sx = rw - 1 - dx; sy = dy; break;
                    case 3: sx = rw - 1 - dx; sy = rh - 1 - dy; break;
                    case 4: sx = dy; sy = dx; break;
                    case 5: sx = dy; sy = rh - 1 - dx; break;
                    case 6: sx = rw - 1 - dy; sy = dx; break;
                    case 7: sx = rw - 1 - dy; sy = rh - 1 - dx; break;
                    default: throw new IllegalArgumentException("transform");
                }
                o[dy * dw + dx] = in[sy * rw + sx];
            }
            out.setRGB(0, 0, dw, dh, o, 0, dw);
        }
        g.drawImage(out, ax(xd, dw, anchor), ay(yd, dh, anchor), null);
    }
    public void drawRGB(int[] rgb, int off, int scan, int x, int y, int rw, int rh, boolean alpha) {
        if (rw <= 0 || rh <= 0) return;
        BufferedImage b = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        int[] px = new int[rw * rh];
        for (int j = 0; j < rh; j++) for (int i = 0; i < rw; i++) {
            int p = rgb[off + j * scan + i];
            px[j * rw + i] = alpha ? p : p | 0xFF000000;
        }
        b.setRGB(0, 0, rw, rh, px, 0, rw);
        g.drawImage(b, x, y, null);
    }
    private int baseline(int y, int anchor) {
        java.awt.FontMetrics fm = g.getFontMetrics();
        if ((anchor & BASELINE) != 0) return y;
        if ((anchor & BOTTOM) != 0) return y - fm.getDescent();
        return y + fm.getAscent();
    }
    private int sx(String s, int x, int anchor) {
        int sw = g.getFontMetrics().stringWidth(s);
        if ((anchor & HCENTER) != 0) return x - sw / 2;
        if ((anchor & RIGHT) != 0) return x - sw;
        return x;
    }
    public void drawString(String s, int x, int y, int anchor) { g.drawString(s, sx(s, x, anchor), baseline(y, anchor)); }
    public void drawChar(char c, int x, int y, int anchor) { drawString(String.valueOf(c), x, y, anchor); }
    public void drawSubstring(String s, int off, int len, int x, int y, int anchor) { drawString(s.substring(off, off + len), x, y, anchor); }
}
