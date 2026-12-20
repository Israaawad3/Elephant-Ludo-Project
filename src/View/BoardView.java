package View;

import Controller.GameController;
import Model.*;
import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

/**
 * The game board – same design as the first working prototype: colored castles, home paths, center, # starts, arrows, ★, ? and gifts.
 * <p>
 * Observer pattern – Concrete Observer: it registers with the {@link Game} (the Subject) and repaints
 * itself when pieces move or the state changes. It unregisters in {@link #stop()}.
 */
public class BoardView extends JComponent implements GameObserver {
    private final Game game;
    private final GameController ctl;
    private final List<Object[]> hits = new ArrayList<>(); // {Rectangle2D, Player, Integer}
    private final Timer pulse;
    /** Animation: a ring that grows and fades where a piece was captured (red) or reached the finish (gold). {row, col, start ms, rgb} */
    private final List<double[]> flashes = new ArrayList<>();
    private final Timer flashTimer = new Timer(30, e -> repaint());
    private static final int FLASH_MS = 650;
    private static final double[][]
            SPOTS = {{1.98, 1.98}, {1.98, 4.02}, {4.02, 1.98}, {4.02, 4.02}},
            PAIR = {{0.27, 0.03}, {0.27, 0.51}};
    private static final Color LINE = new Color(0xB9C3D1),
            FRAME = new Color(0x2B3445),
            STAR = new Color(0xC08A00),
            BLOCK = new Color(0x1B2333);

    /**
     * @param game the game to draw (the board repaints when it changes)
     * @param ctl receives the clicks on movable pieces
     */
    public BoardView(Game game, GameController ctl) {
        this.game = game;
        this.ctl = ctl;
        setPreferredSize(new Dimension(612, 612));
        pulse =
                new Timer(
                        45,
                        e -> {
                            if (game.phase == Game.Phase.MOVE || game.phase == Game.Phase.CHOOSE)
                                repaint();
                        });
        pulse.start();
        addMouseListener(
                new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        click(e.getPoint());
                    }
                });
        addMouseMotionListener(
                new MouseMotionAdapter() {
                    @Override
                    public void mouseMoved(MouseEvent e) {
                        setCursor(
                                Cursor.getPredefinedCursor(
                                        hit(e.getPoint()) != null
                                                ? Cursor.HAND_CURSOR
                                                : Cursor.DEFAULT_CURSOR));
                    }
                });
        game.addObserver(this); // Observer pattern: register with the Subject
    }

    /**
     * Stops the timer that animates the pulsing pieces and unregisters from the game; call it when the
     * game screen is left.
     */
    public void stop() {
        pulse.stop();
        flashTimer.stop();
        game.removeObserver(this); // Observer pattern: unregister, so the old board is not kept alive
    }

    /**
     * Observer pattern – Concrete Observer: repaints the board for every event except a dice roll (the dice
     * are not drawn on the board). Called on the game-flow thread, so the repaint is passed to the Swing thread.
     */
    @Override
    public void update(GameEvent event) {
        if (event.type == GameEvent.Type.DICE_ROLLED) return;
        if ((event.type == GameEvent.Type.CAPTURE || event.type == GameEvent.Type.PIECE_FINISHED) && event.key != null) {
            Animal who = game.current().animal; String key = event.key; boolean capture = event.type == GameEvent.Type.CAPTURE;
            SwingUtilities.invokeLater(() -> flash(key, who, capture));
        }
        SwingUtilities.invokeLater(this::repaint);
    }

    private Object[] hit(Point p) {
        synchronized (hits) {
            for (Object[] h : hits) if (((Rectangle2D) h[0]).contains(p)) return h;
        }
        return null;
    }

    private void click(Point p) {
        Object[] h = hit(p);
        if (h != null) ctl.pieceClicked((Player) h[1], (Integer) h[2]);
    }

    private boolean canMove(Player p, int k) {
        return (p == game.current() && game.phase == Game.Phase.MOVE && game.moves.containsKey(k))
                || (game.phase == Game.Phase.CHOOSE
                        && p == game.chooserPlayer
                        && game.chooserPieces.contains(k));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.quality(g);
        Board b = game.board;
        int G = b.size, o = b.offset;
        double size = Math.min(getWidth(), getHeight()),
                u = (size - 4) / G,
                x0 = (getWidth() - size) / 2 + 2,
                y0 = (getHeight() - size) / 2 + 2;
        g.setColor(new Color(0xF7F8FA));
        g.fill(new RoundRectangle2D.Double(x0 - 2, y0 - 2, size, size, 10, 10));
        Font glyph = Theme.boardFont((float) (u * 0.5));
        for (Cell c : b.cells()) {
            Rectangle2D r = new Rectangle2D.Double(x0 + c.col * u, y0 + c.row * u, u, u);
            Color bg = Color.WHITE;
            if (c.kind == Cell.Kind.HOME) bg = Theme.board(c.homeOwner);
            if (c.startOwner != null) bg = Theme.board(c.startOwner);
            g.setColor(bg);
            g.fill(r);
            g.setColor(LINE);
            g.setStroke(new BasicStroke(1f));
            g.draw(r);
            double cx = r.getCenterX(), cy = r.getCenterY();
            if (c.startOwner != null) text(g, "#", cx, cy, glyph, Color.WHITE);
            else if (c.arrowOwner != null)
                arrow(g, c.arrowDir, cx, cy, u * 0.5, Theme.board(c.arrowOwner));
            else if (c.special == Cell.Special.SAFE) {
                g.setColor(STAR);
                g.fill(Icons.star(cx, cy + u * 0.02, u * 0.3, u * 0.13, 5));
            } else if (c.special == Cell.Special.QUESTION)
                questionMark(g, c.questionLevel, cx, cy, u);
            else if (c.special == Cell.Special.SURPRISE) {
                Image im = Theme.image("gift_small.png");
                double s = u * 0.62;
                g.drawImage(im, (int) (cx - s / 2), (int) (cy - s / 2), (int) s, (int) s, null);
            }
        }
        // castles
        Set<Animal> used = new HashSet<>();
        for (Player p : game.players) used.add(p.animal);
        for (Animal a : Animal.BOARD_ORDER) {
            int[] rc = castle(a, o);
            Rectangle2D r = new Rectangle2D.Double(x0 + rc[1] * u, y0 + rc[0] * u, 6 * u, 6 * u);
            Color col = Theme.board(a);
            if (!used.contains(a)) col = faded(col);
            g.setColor(col);
            g.fill(r);
            g.setColor(FRAME);
            g.setStroke(new BasicStroke(1f));
            g.draw(r);
            double ys = 6 * u * 0.68,
                    yx = r.getX() + (6 * u - ys) / 2,
                    yy = r.getY() + (6 * u - ys) / 2;
            g.setColor(used.contains(a) ? Color.WHITE : new Color(0xF2F2F2));
            g.fill(new RoundRectangle2D.Double(yx, yy, ys, ys, 16, 16));
            g.setColor(new Color(0, 0, 0, 46));
            g.setStroke(
                    new BasicStroke(
                            2f,
                            BasicStroke.CAP_BUTT,
                            BasicStroke.JOIN_MITER,
                            10,
                            new float[] {4, 3},
                            0));
            for (int i = 0; i < 2; i++)
                for (int j = 0; j < 2; j++) {
                    double d = ys / 2 * 0.42;
                    g.draw(
                            new Ellipse2D.Double(
                                    yx + ys / 4 * (1 + 2 * j) - d / 2,
                                    yy + ys / 4 * (1 + 2 * i) - d / 2,
                                    d,
                                    d));
                }
        }
        // center: four triangles
        double cxl = x0 + (o + 6) * u,
                cyt = y0 + (o + 6) * u,
                cs = 3 * u,
                mx = cxl + cs / 2,
                my = cyt + cs / 2;
        tri(g, cxl, cyt, cxl + cs, cyt, mx, my, Theme.board(Animal.RABBIT));
        tri(g, cxl + cs, cyt, cxl + cs, cyt + cs, mx, my, Theme.board(Animal.FROG));
        tri(g, cxl + cs, cyt + cs, cxl, cyt + cs, mx, my, Theme.board(Animal.CAT));
        tri(g, cxl, cyt + cs, cxl, cyt, mx, my, Theme.board(Animal.BIRD));
        g.setColor(FRAME);
        g.draw(new Rectangle2D.Double(cxl, cyt, cs, cs));
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(x0 - 2, y0 - 2, size - 1, size - 1, 10, 10));
        pieces(g, x0, y0, u, o);
        paintFlashes(g, x0, y0, u);
        g.dispose();
    }

    /** Starts the ring animation on a square (EDT). */
    private void flash(String key, Animal who, boolean capture) {
        int[] rc;
        if (Board.isFinishKey(key)) rc = finishCell(who, game.board.offset);
        else { Cell c = game.board.cell(key); if (c == null) return; rc = new int[]{c.row, c.col}; }
        flashes.add(new double[]{rc[0], rc[1], System.currentTimeMillis(), capture ? 0xD32F2F : 0xE0A800});
        flashTimer.start();
    }

    private void paintFlashes(Graphics2D g, double x0, double y0, double u) {
        long now = System.currentTimeMillis();
        flashes.removeIf(f -> now - f[2] > FLASH_MS);
        if (flashes.isEmpty()) { flashTimer.stop(); return; }
        for (double[] f : flashes) {
            double t = (now - f[2]) / (double) FLASH_MS, cx = x0 + (f[1] + 0.5) * u, cy = y0 + (f[0] + 0.5) * u, r = u * (0.45 + 1.4 * t);
            Color c = new Color((int) f[3]);
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (230 * (1 - t))));
            g.setStroke(new BasicStroke((float) (u * 0.16 * (1 - t) + 1.5)));
            g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        }
    }

    static int[] castle(Animal a, int o) {
        switch (a) {
            case BIRD:
                return new int[] {o, o};
            case RABBIT:
                return new int[] {o, o + 9};
            case FROG:
                return new int[] {o + 9, o + 9};
            default:
                return new int[] {o + 9, o};
        }
    }

    private static Color faded(Color c) {
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        Color d = Color.getHSBColor(hsb[0], hsb[1] * 0.15f, Math.min(1f, hsb[2] * 0.9f + 0.1f));
        return new Color(d.getRed(), d.getGreen(), d.getBlue());
    }

    private static void tri(
            Graphics2D g,
            double ax,
            double ay,
            double bx,
            double by,
            double cx,
            double cy,
            Color c) {
        Path2D p = new Path2D.Double();
        p.moveTo(ax, ay);
        p.lineTo(bx, by);
        p.lineTo(cx, cy);
        p.closePath();
        g.setColor(c);
        g.fill(p);
    }

    /** Text color of a question square of the given level (green / dark yellow / red). */
    static Color questionColor(Difficulty level) {
        switch (level) {
            case EASY:
                return new Color(0x1D6B3B);
            case MEDIUM:
                return new Color(0x7A5A00);
            default:
                return new Color(0x9B2323);
        }
    }

    /**
     * Draws a question square's symbol: a "?" plus the level letter (E, M or H), so the level is never shown
     * by color alone (SRS 3.1.1, FR-BRD-06).
     *
     * @param cx center x of the square
     * @param cy center y of the square
     * @param u  size of one square in pixels
     */
    static void questionMark(Graphics2D g, Difficulty level, double cx, double cy, double u) {
        Color color = questionColor(level);
        text(g, "?", cx - u * 0.13, cy, Theme.boardFont((float) (u * 0.5)), color);
        text(
                g,
                String.valueOf(level.letter),
                cx + u * 0.22,
                cy + u * 0.14,
                Theme.boardFont((float) (u * 0.34)),
                color);
    }

    private static void text(Graphics2D g, String s, double cx, double cy, Font f, Color c) {
        g.setFont(f);
        g.setColor(c);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(
                s,
                (float) (cx - fm.stringWidth(s) / 2.0),
                (float) (cy + (fm.getAscent() - fm.getDescent()) / 2.0));
    }

    private static void arrow(Graphics2D g0, char dir, double cx, double cy, double len, Color c) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(cx, cy);
        g.rotate(dir == '↓' ? Math.PI / 2 : dir == '←' ? Math.PI : dir == '↑' ? -Math.PI / 2 : 0);
        g.setColor(c);
        g.setStroke(
                new BasicStroke(
                        (float) Math.max(2, len * 0.14),
                        BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
        double h = len / 2;
        g.draw(new Line2D.Double(-h, 0, h, 0));
        Path2D p = new Path2D.Double();
        p.moveTo(h - len * 0.32, -len * 0.3);
        p.lineTo(h, 0);
        p.lineTo(h - len * 0.32, len * 0.3);
        g.draw(p);
        g.dispose();
    }

    private void pieces(Graphics2D g, double x0, double y0, double u, int o) {
        List<Object[]> newHits = new ArrayList<>();
        Map<String, List<Object[]>> groups = new LinkedHashMap<>();
        for (Player p : game.players)
            for (int k = 0; k < 4; k++) {
                int pos = p.pieces[k];
                String key = pos < 0 ? "C-" + p.animal + k : game.keyOf(p, pos);
                groups.computeIfAbsent(key, x -> new ArrayList<>()).add(new Object[] {p, k});
            }
        double[][] quad = {{0.03, 0.03}, {0.51, 0.03}, {0.03, 0.51}, {0.51, 0.51}};
        double t = (System.currentTimeMillis() % 1000) / 1000.0,
                wave = (1 - Math.cos(t * 2 * Math.PI)) / 2;
        for (Map.Entry<String, List<Object[]>> e : groups.entrySet()) {
            List<Object[]> ps = e.getValue();
            String key = e.getKey();
            for (int j = 0; j < ps.size(); j++) {
                Player p = (Player) ps.get(j)[0];
                int k = (Integer) ps.get(j)[1];
                double top, left;
                boolean small = false, block = false;
                if (key.startsWith("C-")) {
                    int[] rc = castle(p.animal, o);
                    double[] off = SPOTS[k];
                    top = rc[0] + off[0] - 0.5;
                    left = rc[1] + off[1] - 0.5;
                } else if (Board.isFinishKey(key)) {
                    int[] fc = finishCell(p.animal, o);
                    small = true;
                    top = fc[0] + quad[j % 4][0];
                    left = fc[1] + quad[j % 4][1];
                } else {
                    Cell c = game.board.cell(key);
                    if (ps.size() == 1) {
                        top = c.row;
                        left = c.col;
                    } else {
                        small = true;
                        double[] q = ps.size() == 2 ? PAIR[j] : quad[j % 4];
                        top = c.row + q[0];
                        left = c.col + q[1];
                    }
                    int same = 0;
                    for (Object[] x : ps) if (x[0] == p) same++;
                    block = same >= 2;
                }
                double d = small ? u * 0.46 : u - 8,
                        px = small ? x0 + left * u : x0 + left * u + 4,
                        py = small ? y0 + top * u : y0 + top * u + 4;
                Ellipse2D circle = new Ellipse2D.Double(px, py, d, d);
                boolean can = canMove(p, k);
                if (can) {
                    double ring = 5 + 4 * wave;
                    g.setColor(new Color(31, 58, 110, (int) (255 * (1 - 0.75 * wave))));
                    g.fill(new Ellipse2D.Double(px - ring, py - ring, d + 2 * ring, d + 2 * ring));
                    g.setColor(Color.WHITE);
                    g.fill(new Ellipse2D.Double(px - 2, py - 2, d + 4, d + 4));
                    newHits.add(
                            new Object[] {
                                new Rectangle2D.Double(px - 4, py - 4, d + 8, d + 8), p, k
                            });
                } else {
                    g.setColor(new Color(0, 0, 0, 90));
                    g.fill(new Ellipse2D.Double(px - 1, py + 1, d + 2, d + 2));
                }
                g.setColor(Theme.board(p.animal));
                g.fill(circle);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(small ? 1.5f : 2f));
                g.draw(circle);
                if (block) {
                    g.setColor(BLOCK);
                    g.setStroke(new BasicStroke(2f));
                    g.draw(new Ellipse2D.Double(px - 2, py - 2, d + 4, d + 4));
                }
                if (can) pieceNumber(g, k + 1, px, py, d);           // keyboard: the key 1–4 that moves this piece
            }
        }
        synchronized (hits) {
            hits.clear();
            hits.addAll(newHits);
        }
    }

    /**
     * Writes the number of a movable piece (1–4) in its middle: the key that moves it (keyboard shortcuts).
     * A dark outline keeps the white digit readable on every piece color.
     */
    private static void pieceNumber(Graphics2D g, int n, double px, double py, double d) {
        Font f = Theme.bodyBold((float) Math.max(10, d * 0.62));
        java.awt.font.GlyphVector gv = f.createGlyphVector(g.getFontRenderContext(), String.valueOf(n));
        Rectangle2D b = gv.getVisualBounds();
        Shape s = gv.getOutline((float) (px + d / 2 - b.getCenterX()), (float) (py + d / 2 - b.getCenterY()));
        g.setColor(new Color(41, 19, 39, 200));
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(s);
        g.setColor(Color.WHITE);
        g.fill(s);
    }

    static int[] finishCell(Animal a, int o) {
        switch (a) {
            case BIRD:
                return new int[] {o + 7, o + 6};
            case RABBIT:
                return new int[] {o + 6, o + 7};
            case FROG:
                return new int[] {o + 7, o + 8};
            default:
                return new int[] {o + 8, o + 7};
        }
    }
}
