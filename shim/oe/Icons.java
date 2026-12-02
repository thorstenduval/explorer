package oe;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Scaling for the game's small pixel-art icon: an integer nearest-neighbour step first (hard pixels stay hard), then a smooth step to the exact size. */
public final class Icons {
    private Icons() { }

    public static BufferedImage scale(BufferedImage src, int size) {
        int k = Math.max(1, (int) Math.ceil(size / (double) Math.max(src.getWidth(), src.getHeight())));
        BufferedImage big = new BufferedImage(src.getWidth() * k, src.getHeight() * k, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = big.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(src, 0, 0, big.getWidth(), big.getHeight(), null);
        g.dispose();
        if (big.getWidth() == size && big.getHeight() == size) return big;
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(big, 0, 0, size, size, null);
        g.dispose();
        return out;
    }

    /** Window and dock/taskbar icon from the game's own /icon.png when the data files carry one. */
    public static void apply(java.awt.Frame frame) {
        try {
            java.net.URL u = Icons.class.getResource("/icon.png");
            if (u == null) return;
            BufferedImage src = javax.imageio.ImageIO.read(u);
            java.util.List<java.awt.Image> list = new java.util.ArrayList<>();
            for (int s : new int[] {16, 32, 64, 128, 256}) list.add(scale(src, s));
            frame.setIconImages(list);
            try { java.awt.Taskbar.getTaskbar().setIconImage(list.get(list.size() - 1)); } catch (Exception ignored) { }
        } catch (Exception ignored) { }
    }
}
