package View;

import java.awt.*;
import java.awt.geom.*;

/** Hand-drawn style decorations in the window background: outline stars, mountains and a lightning bolt. */
public final class Doodles {
    private Doodles() {}

    private static final Color YELLOW = new Color(0xE9D95F, false);

    /**
     * Paints the decorations, positioned relative to the window size so they stay near the edges.
     *
     * @param g0 where to paint (not modified)
     * @param w window content width
     * @param h window content height
     */
    public static void paint(Graphics2D g0, int w, int h) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.quality(g);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        star(g, Math.max(34, w * 0.03), h * 0.50, 31, YELLOW, -12);
        star(g, w - Math.max(60, w * 0.045), h * 0.13, 27, Theme.PINK, 14);
        mountain(g, Math.max(26, w * 0.025), h - 62);
        bolt(g, w - Math.max(58, w * 0.04), h - 108);
        g.dispose();
    }

    private static void star(Graphics2D g0, double cx, double cy, double r, Color c, double rot) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(cx, cy);
        g.rotate(Math.toRadians(rot));
        g.setColor(c);
        g.draw(Icons.star(0, 0, r, r * 0.44, 5));
        g.dispose();
    }

    private static void mountain(Graphics2D g0, double x, double y) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(x, y);
        g.setColor(Theme.PINK);
        Path2D p = new Path2D.Double();
        p.moveTo(0, 28);
        p.lineTo(17, 6);
        p.lineTo(27, 18);
        p.lineTo(40, 0);
        p.lineTo(64, 28);
        g.draw(p);
        g.draw(new Line2D.Double(2, 28, 62, 28));
        g.dispose();
    }

    private static void bolt(Graphics2D g0, double x, double y) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(x, y);
        g.setColor(YELLOW);
        Path2D p = new Path2D.Double();
        p.moveTo(16, 0);
        p.lineTo(2, 26);
        p.lineTo(14, 26);
        p.lineTo(4, 56);
        g.draw(p);
        g.dispose();
    }
}
