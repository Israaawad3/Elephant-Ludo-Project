package View;

import Model.Animal;
import Model.Game;
import Model.GameRecording;
import Model.KeyMoment;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.List;
import java.util.function.IntConsumer;
import javax.swing.*;

/**
 * Race chart (bonus): how far every player is on the way home, over the whole game. The animal's symbol rides on
 * every line, so the players are not told apart by color alone. A click or a drag jumps to that moment of the replay.
 */
class RaceChart extends JComponent {
    private static final int LEFT = 44, RIGHT = 16, TOP = 12, BOTTOM = 12, BADGE = 20;
    /** A line style per animal (cat, bird, rabbit, frog), because red and green look alike to some players. */
    private static final float[][] DASHES = {null, {10, 4}, {3, 3}, {14, 4, 3, 4}};
    private final GameRecording recording;
    private final Game game;
    private final List<KeyMoment> moments;
    private int index;

    /**
     * @param recording the recorded game
     * @param game the players in the order of the recording
     * @param jump called with the frame the user chose
     */
    RaceChart(GameRecording recording, Game game, IntConsumer jump) {
        this.recording = recording;
        this.game = game;
        this.moments = KeyMoment.of(recording, game);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("Click or drag to jump to a moment of the game");
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) jump.accept(frameAt(e.getX(), getWidth(), recording.size()));
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                mousePressed(e);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /** @return the player's board color; yellow is darker here, so its line is visible on the paper */
    static Color color(Animal a) {
        return a == Animal.RABBIT ? new Color(0xA87800) : Theme.board(a);
    }

    /**
     * Draws the chart of the whole game for the report (bonus).
     *
     * @return the picture as a Base64 PNG
     */
    static String png(GameRecording recording, Game game) throws java.io.IOException {
        RaceChart chart = new RaceChart(recording, game, i -> { });
        chart.setSize(1200, 480);
        chart.index = recording.size() - 1;
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(1200, 530, java.awt.image.BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Theme.PAPER);
        g.fillRect(0, 0, 1200, 530);
        chart.paintComponent(g);
        Theme.quality(g);
        g.setFont(Theme.body(20));
        for (int p = 0; p < game.players.size(); p++) {     // whose line is whose
            int left = LEFT + p * 285;
            Widgets.paintBadge(g, game.players.get(p).animal, left, 490, 30, true);
            g.setColor(color(game.players.get(p).animal));
            g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, DASHES[game.players.get(p).animal.ordinal()], 0));
            g.draw(new Line2D.Double(left + 38, 505, left + 84, 505));
            g.setColor(Theme.INK);
            g.drawString(game.players.get(p).name, left + 94, 512);
        }
        g.dispose();
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(img, "png", out);
        return java.util.Base64.getEncoder().encodeToString(out.toByteArray());
    }

    /** Moves the playhead. */
    void setIndex(int index) {
        this.index = index;
        repaint();
    }

    /** @return the frame at a mouse position; left or right of the chart gives the first or the last frame */
    static int frameAt(int x, int width, int frames) {
        double part = (x - LEFT) / (double) Math.max(1, width - LEFT - RIGHT);
        return (int) Math.round(Math.max(0, Math.min(1, part)) * (frames - 1));
    }

    private double x(int frame) {
        return LEFT + (getWidth() - LEFT - RIGHT) * (double) frame / Math.max(1, recording.size() - 1);
    }

    private double y(double percent) {
        return TOP + (getHeight() - TOP - BOTTOM) * (1 - percent / 100);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.quality(g);
        g.setFont(Theme.body(13));
        for (int percent = 0; percent <= 100; percent += 50) {
            g.setColor(new Color(0xDCCDB4));
            g.setStroke(new BasicStroke(1));
            g.draw(new Line2D.Double(LEFT, y(percent), getWidth() - RIGHT, y(percent)));
            g.setColor(Theme.MUTED);
            String label = percent + "%";
            g.drawString(label, LEFT - 8 - g.getFontMetrics().stringWidth(label), (float) y(percent) + 5);
        }
        for (int p = 0; p < game.players.size(); p++) {
            Color c = color(game.players.get(p).animal);
            line(g, p, index, recording.size() - 1, new Color(c.getRed(), c.getGreen(), c.getBlue(), 70)); // still to come
            line(g, p, 0, index, c);
        }
        for (KeyMoment m : moments) mark(g, m);
        g.setColor(Theme.INK);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new Line2D.Double(x(index), TOP - 6, x(index), getHeight() - BOTTOM + 6));
        for (int p = 0; p < game.players.size(); p++)
            Widgets.paintBadge(g, game.players.get(p).animal, x(index) - BADGE / 2.0, y(recording.percent(index, p)) - BADGE / 2.0, BADGE, true);
        g.dispose();
    }

    /** Marks a key moment (bonus): a dot on the player's line (filled = home, open = lost), a small tick at the bottom for a new leader. */
    private void mark(Graphics2D g, KeyMoment m) {
        Color c = color(game.players.get(m.player).animal);
        double mx = x(m.frame), my = y(recording.percent(m.frame, m.player));
        g.setStroke(new BasicStroke(2));
        if (m.type == KeyMoment.Type.NEW_LEADER) {
            g.setColor(c);
            g.draw(new Line2D.Double(mx, getHeight() - BOTTOM + 2, mx, getHeight() - 2));
            return;
        }
        Shape dot = new Ellipse2D.Double(mx - 3.5, my - 3.5, 7, 7);
        g.setColor(m.type == KeyMoment.Type.FINISH ? c : Theme.PAPER);
        g.fill(dot);
        g.setColor(c);
        g.draw(dot);
    }

    private void line(Graphics2D g, int player, int from, int to, Color color) {
        Path2D path = new Path2D.Double();
        path.moveTo(x(from), y(recording.percent(from, player)));
        for (int i = from + 1; i <= to; i++) path.lineTo(x(i), y(recording.percent(i, player)));
        g.setColor(color);
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, DASHES[game.players.get(player).animal.ordinal()], 0));
        g.draw(path);
    }
}
