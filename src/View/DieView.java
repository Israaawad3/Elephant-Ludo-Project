package View;

import java.awt.*;
import java.awt.geom.*;
import javax.swing.*;

/** A die face (same drawing as the prototype's SVG die). Empty dice are drawn faded. */
public class DieView extends JComponent {
    private static final int[][][] PIPS = {
        {},
        {{50, 50}},
        {{28, 28}, {72, 72}},
        {{28, 28}, {50, 50}, {72, 72}},
        {{28, 28}, {72, 28}, {28, 72}, {72, 72}},
        {{28, 28}, {72, 28}, {50, 50}, {28, 72}, {72, 72}},
        {{28, 24}, {72, 24}, {28, 50}, {72, 50}, {28, 76}, {72, 76}}
    };
    private Integer value;

    /** A die of the side-panel size (62 px). */
    public DieView() {
        this(62);
    }

    /** @param size width and height in pixels */
    public DieView(int size) {
        Dimension d = new Dimension(size, size);
        setPreferredSize(d);
        setMinimumSize(d);
        setMaximumSize(d);
    }

    /** Shows a value 1–6, or {@code null} for an empty (not yet rolled) die. */
    public void setValue(Integer v) {
        value = v;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.quality(g);
        double s = Math.min(getWidth(), getHeight()) / 100.0;
        g.scale(s, s);
        if (value == null)
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        g.setColor(Theme.INK);
        g.fill(new RoundRectangle2D.Double(5, 9, 90, 88, 32, 32));
        RoundRectangle2D face = new RoundRectangle2D.Double(5, 4, 90, 88, 32, 32);
        g.setColor(Theme.PAPER);
        g.fill(face);
        g.setColor(Theme.INK);
        g.setStroke(new BasicStroke(4));
        g.draw(face);
        if (value != null)
            for (int[] p : PIPS[value])
                g.fill(new Ellipse2D.Double(p[0] - 8, p[1] - 2 - 8, 16, 16));
        g.dispose();
    }
}
