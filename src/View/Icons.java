package View;

import Model.Animal;
import java.awt.*;
import java.awt.geom.*;

/** Small vector icons (same meaning as the SVG icons of the prototype). */
public final class Icons {
    private Icons() {}

    /** The available icons; {@code NONE} draws nothing. */
    public enum Kind {
        SOUND,
        MUTE,
        DIE,
        TROPHY,
        CHART,
        BOOK,
        HELP,
        LOCK,
        EXIT,
        BACK,
        HOME,
        AGAIN,
        CLOCK,
        PAUSE,
        NONE
    }

    /**
     * Draws an icon. The icons are designed on a 24×24 grid and scaled to {@code s}.
     *
     * @param g0 where to draw (not modified)
     * @param k which icon
     * @param x left edge
     * @param y top edge
     * @param s size (width and height) in pixels
     * @param c line color
     */
    public static void draw(Graphics2D g0, Kind k, double x, double y, double s, Color c) {
        if (k == Kind.NONE) return;
        Graphics2D g = (Graphics2D) g0.create();
        Theme.quality(g);
        g.translate(x, y);
        g.scale(s / 24.0, s / 24.0);
        g.setColor(c);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (k) {
            case DIE:
                g.draw(new RoundRectangle2D.Double(3, 3, 18, 18, 8, 8));
                dot(g, 8, 8);
                dot(g, 12, 12);
                dot(g, 16, 16);
                break;
            case TROPHY:
                {
                    Path2D p = new Path2D.Double();
                    p.moveTo(7, 4);
                    p.lineTo(17, 4);
                    p.lineTo(17, 9);
                    p.curveTo(17, 15, 7, 15, 7, 9);
                    p.closePath();
                    g.draw(p);
                    g.draw(new Line2D.Double(12, 14, 12, 18));
                    g.draw(new Line2D.Double(8, 21, 16, 21));
                    g.draw(new Arc2D.Double(3, 5, 5, 5, 90, 180, Arc2D.OPEN));
                    g.draw(new Arc2D.Double(16, 5, 5, 5, -90, 180, Arc2D.OPEN));
                    break;
                }
            case HELP:
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.setFont(new Font("Arial", Font.BOLD, 14));
                g.drawString("?", 8, 17);
                break;
            case CHART:
                g.draw(new Line2D.Double(3, 21, 21, 21));
                g.draw(new RoundRectangle2D.Double(4, 13, 4, 8, 1, 1));
                g.draw(new RoundRectangle2D.Double(10, 4, 4, 17, 1, 1));
                g.draw(new RoundRectangle2D.Double(16, 9, 4, 12, 1, 1));
                break;
            case BOOK:   // an open book: the practice button (bonus: practice mode)
                {
                    Path2D p = new Path2D.Double();
                    p.moveTo(12, 6); p.curveTo(9, 4, 5, 4, 3, 5); p.lineTo(3, 19); p.curveTo(5, 18, 9, 18, 12, 20);
                    p.curveTo(15, 18, 19, 18, 21, 19); p.lineTo(21, 5); p.curveTo(19, 4, 15, 4, 12, 6); p.closePath();
                    g.draw(p);
                    g.draw(new Line2D.Double(12, 6, 12, 20));
                }
                break;
            case LOCK:
                g.draw(new RoundRectangle2D.Double(5, 11, 14, 10, 4, 4));
                g.draw(new Arc2D.Double(8, 4, 8, 10, 0, 180, Arc2D.OPEN));
                g.draw(new Line2D.Double(8, 9, 8, 11));
                g.draw(new Line2D.Double(16, 9, 16, 11));
                break;
            case EXIT:
                {
                    Path2D p = new Path2D.Double();
                    p.moveTo(10, 4);
                    p.lineTo(5, 4);
                    p.lineTo(5, 20);
                    p.lineTo(10, 20);
                    g.draw(p);
                    Path2D a = new Path2D.Double();
                    a.moveTo(15, 8);
                    a.lineTo(19, 12);
                    a.lineTo(15, 16);
                    g.draw(a);
                    g.draw(new Line2D.Double(19, 12, 9, 12));
                    break;
                }
            case BACK:
                {
                    g.setStroke(
                            new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    Path2D p = new Path2D.Double();
                    p.moveTo(15, 5);
                    p.lineTo(8, 12);
                    p.lineTo(15, 19);
                    g.draw(p);
                    break;
                }
            case HOME:
                {
                    g.setStroke(
                            new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    Path2D p = new Path2D.Double();
                    p.moveTo(3, 11);
                    p.lineTo(12, 4);
                    p.lineTo(21, 11);
                    g.draw(p);
                    Path2D h = new Path2D.Double();
                    h.moveTo(5, 10);
                    h.lineTo(5, 20);
                    h.lineTo(10, 20);
                    h.lineTo(10, 14);
                    h.lineTo(14, 14);
                    h.lineTo(14, 20);
                    h.lineTo(19, 20);
                    h.lineTo(19, 10);
                    g.draw(h);
                    break;
                }
            case AGAIN:
                {
                    g.setStroke(
                            new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new Arc2D.Double(4, 4, 16, 16, 40, 290, Arc2D.OPEN));
                    Path2D p = new Path2D.Double();
                    p.moveTo(20, 4);
                    p.lineTo(20, 9);
                    p.lineTo(15, 9);
                    g.draw(p);
                    break;
                }
            case CLOCK:
                g.draw(new Ellipse2D.Double(4, 5, 16, 16));
                g.draw(new Line2D.Double(12, 9, 12, 13));
                g.draw(new Line2D.Double(12, 13, 15, 15));
                g.draw(new Line2D.Double(9, 2, 15, 2));
                break;
            case PAUSE:
                g.fill(new RoundRectangle2D.Double(6, 5, 4, 14, 2, 2));
                g.fill(new RoundRectangle2D.Double(14, 5, 4, 14, 2, 2));
                break;
            case SOUND:
            case MUTE: {
                Path2D sp = new Path2D.Double();                       // speaker
                sp.moveTo(3, 9); sp.lineTo(7, 9); sp.lineTo(12, 4.5); sp.lineTo(12, 19.5); sp.lineTo(7, 15); sp.lineTo(3, 15); sp.closePath();
                g.fill(sp);
                if (k == Kind.SOUND) {                                 // sound waves
                    g.draw(new Arc2D.Double(10, 8, 6, 8, -60, 120, Arc2D.OPEN));
                    g.draw(new Arc2D.Double(10, 5, 10, 14, -60, 120, Arc2D.OPEN));
                } else {                                               // a cross: muted
                    g.draw(new Line2D.Double(15, 9, 21, 15));
                    g.draw(new Line2D.Double(21, 9, 15, 15));
                }
                break;
            }
            default:
                break;
        }
        g.dispose();
    }

    private static void dot(Graphics2D g, double x, double y) {
        g.fill(new Ellipse2D.Double(x - 1.4, y - 1.4, 2.8, 2.8));
    }

    /** Animal symbol: crown (cat), star (bird), crescent (rabbit), clover (frog). */
    public static void symbol(Graphics2D g0, Animal a, double x, double y, double s, Color c) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.quality(g);
        g.translate(x, y);
        g.scale(s / 24.0, s / 24.0);
        g.setColor(c);
        switch (a) {
            case CAT:
                {
                    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    Path2D p = new Path2D.Double();
                    p.moveTo(3, 8);
                    p.lineTo(7.5, 12);
                    p.lineTo(12, 5);
                    p.lineTo(16.5, 12);
                    p.lineTo(21, 8);
                    p.lineTo(19, 19);
                    p.lineTo(5, 19);
                    p.closePath();
                    g.draw(p);
                    break;
                }
            case BIRD:
                g.fill(star(12, 12, 10, 4.4, 5));
                break;
            case RABBIT:
                {
                    Area moon = new Area(new Ellipse2D.Double(3.5, 3.5, 17, 17));
                    moon.subtract(new Area(new Ellipse2D.Double(9, 1, 14, 14)));
                    g.fill(moon);
                    break;
                }
            default:
                g.fill(new Ellipse2D.Double(8, 3, 8, 8));
                g.fill(new Ellipse2D.Double(3, 8, 8, 8));
                g.fill(new Ellipse2D.Double(13, 8, 8, 8));
                Path2D st = new Path2D.Double();
                st.moveTo(11, 13);
                st.lineTo(13, 13);
                st.lineTo(14, 22);
                st.lineTo(10, 22);
                st.closePath();
                g.fill(st);
        }
        g.dispose();
    }

    /**
     * A star shape (the safe-square star and the background doodles).
     *
     * @param cx center x
     * @param cy center y
     * @param ro radius of the points
     * @param ri radius of the inner corners
     * @param n number of points
     */
    public static Shape star(double cx, double cy, double ro, double ri, int n) {
        Path2D p = new Path2D.Double();
        for (int i = 0; i < n * 2; i++) {
            double r = i % 2 == 0 ? ro : ri, ang = -Math.PI / 2 + i * Math.PI / n;
            double px = cx + r * Math.cos(ang), py = cy + r * Math.sin(ang);
            if (i == 0) p.moveTo(px, py);
            else p.lineTo(px, py);
        }
        p.closePath();
        return p;
    }
}
