package View;

import Controller.GameController;
import Model.*;
import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/**
 * The game board drawn in 3D (bonus): raised squares, castles with walls, towers and flags, a four-colored
 * pyramid in the center and shaded pawns. It shows exactly what {@link BoardView} shows – the same squares,
 * symbols, pieces, pulsing movable pieces with their key number (1–4), Double Block rings and capture / finish
 * rings – only drawn from a camera.
 * <p>
 * How it is drawn: every part of the board is a list of flat 3D faces. A camera projects each corner to the
 * screen, faces turned away are skipped, and the rest are painted from far to near (painter's algorithm) with
 * Java2D polygons. The board itself does not move, so it is painted once into an image; each frame only the pieces
 * are painted on top, and the parts of walls and towers that stand in front of a piece are painted again inside
 * the piece's rectangle, so a piece behind a wall is hidden correctly.
 * <p>
 * Observer pattern – Concrete Observer, like {@link BoardView}: it registers with the {@link Game} (the Subject),
 * repaints when the game changes and unregisters in {@link #stop()}. Clicks on a movable piece go to
 * {@link GameController#pieceClicked}; the rules and the turn flow are not changed by this class.
 */
public class BoardView3D extends JComponent implements GameObserver {
    private final Game game;
    private final GameController ctl;
    private final int grid;            // squares per side (15, 17 or 19)
    private final double half;         // world x / z of a square = column / row - half, so the center square is at 0
    private final Timer frames;
    private final List<double[]> flashes = new ArrayList<>(); // {x, y, z, start ms, rgb}
    private static final int FLASH_MS = 650;
    private final List<Object[]> hits = new ArrayList<>();    // {double[] {x, y, r}, Player, Integer}
    private int tick;
    private boolean moving;                                    // a piece is hopping: paint every frame

    /** How a piece moves on the screen: from where it was drawn to its new spot, in a hop (or a slide when only its place on a shared square changed). */
    private static final class Motion {
        double fx, fy, fz, fs, tx, ty, tz, ts, h, dur = 1; long t0, changed, landed = -1; String key; int pos;
    }
    private final Map<String, Motion> motion = new HashMap<>();
    /** Up to so many squares between two paints are steps of a normal move; more is a jump (sent to the finish). */
    private static final int STEPS_BEHIND = 5;

    // ---------- camera ----------
    static final double TABLE = Math.toRadians(60), TOP = Math.toRadians(89.4);
    static final double LOWEST = Math.toRadians(32);
    private double yaw = 0, pitch = TABLE, goalYaw = 0, goalPitch = TABLE;   // the camera glides from yaw / pitch to the goal
    private Point press; private double pressYaw, pressPitch; private boolean dragging;
    private final Rectangle2D[] buttons = new Rectangle2D[4];               // view buttons: top / table, turn left, turn right, classic board
    private Runnable onClassic;                                             // switches the game screen to the classic board (set by GamePanel)
    private int hover = -1;
    private final double dist;
    private final double[] target;
    private double[] cam, fwd, right, up;
    private double scale = 1, ox = 0, oy = 0, tilt = .85;
    private static final double[] LIGHT = norm(new double[]{-.45, 1, .55});

    // ---------- the board as 3D faces ----------
    /** Draws the symbol of a square top in a 0–100 square (the square's own coordinates). */
    private interface Deco { void draw(Graphics2D g); }
    private static final class Face {
        final double[][] v; final double[] n; final Color c; final int layer; final Deco deco;
        Face(double[][] v, double[] n, Color c, int layer, Deco deco) { this.v = v; this.n = n; this.c = c; this.layer = layer; this.deco = deco; }
    }
    /** A projected face: its outline on the screen, color, distance from the camera and screen rectangle. */
    private static final class Poly {
        final Path2D path; final Color fill; final double d; final Rectangle2D box;
        Poly(Path2D path, Color fill, double d) { this.path = path; this.fill = fill; this.d = d; this.box = path.getBounds2D(); }
    }
    private final List<Face> faces = new ArrayList<>();
    private final Map<Animal, double[]> flags = new EnumMap<>(Animal.class);  // tall tower of each castle: {x, top y, z}
    private BufferedImage base;              // the board painted once (ground and castles)
    private int baseW, baseH; private double baseScale;
    private boolean dirty = true;
    private List<Poly> raised = new ArrayList<>();   // faces that stand up (walls, towers, pyramid), far to near

    private static final Color BOARD = new Color(214, 206, 192), WOOD = new Color(139, 84, 50), SQUARE = new Color(252, 251, 247),
            YARD = new Color(251, 246, 236), CENTER = new Color(60, 40, 55), STAR = new Color(0xE3A300), BLOCK = new Color(0x1B2333),
            MOVABLE = new Color(31, 58, 110), POLE = new Color(0xD9C7A4), KNOB = new Color(0xFFD76A);

    /**
     * @param game the game to draw (the board repaints when it changes)
     * @param ctl receives the clicks on movable pieces
     */
    public BoardView3D(Game game, GameController ctl) {
        this.game = game;
        this.ctl = ctl;
        this.grid = game.board.size;
        this.half = (grid - 1) / 2.0;
        this.dist = 28 * grid / 15.0;
        this.target = new double[]{0, -.4, .7 * grid / 15.0};
        setPreferredSize(new Dimension(612, 612));
        setOpaque(false);
        build();
        frames = new Timer(16, e -> { if (!isShowing()) return; if (glide() || ++tick % 2 == 0 || moving || !flashes.isEmpty()) repaint(); }); // 60 frames/s while something moves, 30 for the flags
        frames.start();
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                press = e.getPoint(); pressYaw = goalYaw; pressPitch = goalPitch; dragging = false;
                if (playsClickAt(e.getX(), e.getY())) Sound.play(Sound.Effect.CLICK);   // the same click as every button of the program (on press)
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (press != null && !dragging) click(e.getPoint());
                press = null; dragging = false; mouseMoved(e);
            }
            @Override public void mouseDragged(MouseEvent e) {                 // drag the board to turn it (sideways) or tilt it (up and down)
                if (press == null || button(press) >= 0) return;
                int dx = e.getX() - press.x, dy = e.getY() - press.y;
                if (!dragging && Math.hypot(dx, dy) < 6) return;
                dragging = true;
                goalYaw = pressYaw - dx * .008;
                goalPitch = Math.max(LOWEST, Math.min(TOP, pressPitch + dy * .006));
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            }
            @Override public void mouseMoved(MouseEvent e) {
                int b = button(e.getPoint());
                if (b != hover) { hover = b; repaint(); }
                setCursor(Cursor.getPredefinedCursor(b >= 0 || hit(e.getPoint()) != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
            @Override public void mouseExited(MouseEvent e) { if (hover >= 0) { hover = -1; repaint(); } }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        ToolTipManager.sharedInstance().registerComponent(this);
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { dirty = true; }
        });
        game.addObserver(this); // Observer pattern: register with the Subject
    }

    /** Stops the animation timer and unregisters from the game; call it when the game screen is left. */
    public void stop() {
        frames.stop();
        game.removeObserver(this); // Observer pattern: unregister, so the old board is not kept alive
    }

    /**
     * Observer pattern – Concrete Observer: repaints for every event except a dice roll, and starts the ring
     * animation for a capture or a piece reaching the finish. Called on the game-flow thread, so the work is passed
     * to the Swing thread.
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

    /* ======================================================================================================
     * Building the board (once per game – the special squares are fixed when the game starts)
     * ====================================================================================================== */

    private void face(double[][] v, double[] n, Color c, int layer, Deco deco) { faces.add(new Face(v, n, c, layer, deco)); }

    /** A box; only its top gets the symbol. layer −1 = under everything, 0 = on the ground, 1 = stands up. */
    private void box(double x0, double x1, double y0, double y1, double z0, double z1, Color c, int layer, Deco deco) {
        face(new double[][]{{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}}, new double[]{0, 1, 0}, c, layer, deco);
        face(new double[][]{{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}}, new double[]{0, 0, 1}, c, layer, null);
        face(new double[][]{{x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}}, new double[]{0, 0, -1}, c, layer, null);
        face(new double[][]{{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}}, new double[]{-1, 0, 0}, c, layer, null);
        face(new double[][]{{x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}}, new double[]{1, 0, 0}, c, layer, null);
    }

    private void box(double x0, double x1, double y0, double y1, double z0, double z1, Color c, int layer) { box(x0, x1, y0, y1, z0, z1, c, layer, null); }

    /** A tower: a 12-sided prism. */
    private void cylinder(double cx, double cz, double r, double y0, double y1, Color c) {
        int n = 12; double[][] top = new double[n][];
        for (int i = 0; i < n; i++) {
            double a0 = i * 2 * Math.PI / n, a1 = (i + 1) * 2 * Math.PI / n, am = (a0 + a1) / 2;
            face(new double[][]{{cx + r * Math.cos(a0), y0, cz + r * Math.sin(a0)}, {cx + r * Math.cos(a1), y0, cz + r * Math.sin(a1)},
                    {cx + r * Math.cos(a1), y1, cz + r * Math.sin(a1)}, {cx + r * Math.cos(a0), y1, cz + r * Math.sin(a0)}},
                    new double[]{Math.cos(am), 0, Math.sin(am)}, c, 1, null);
            top[i] = new double[]{cx + r * Math.cos(a0), y1, cz + r * Math.sin(a0)};
        }
        face(top, new double[]{0, 1, 0}, c, 1, null);
    }

    /** A tower roof. */
    private void cone(double cx, double cz, double r, double y0, double h, Color c) {
        int n = 12;
        for (int i = 0; i < n; i++) {
            double a0 = i * 2 * Math.PI / n, a1 = (i + 1) * 2 * Math.PI / n, am = (a0 + a1) / 2;
            face(new double[][]{{cx + r * Math.cos(a0), y0, cz + r * Math.sin(a0)}, {cx + r * Math.cos(a1), y0, cz + r * Math.sin(a1)}, {cx, y0 + h, cz}},
                    norm(new double[]{Math.cos(am) * h, r, Math.sin(am) * h}), c, 1, null);
        }
    }

    /** A long wall in short pieces, so the pieces of the wall are sorted correctly against the pawns. */
    private void wall(double x0, double x1, double z0, double z1, double y0, double y1, Color c) {
        double lx = x1 - x0, lz = z1 - z0; int n = (int) Math.ceil(Math.max(lx, lz) / 1.05);
        for (int i = 0; i < n; i++)
            if (lx > lz) box(x0 + lx * i / n, x0 + lx * (i + 1) / n, y0, y1, z0, z1, c, 1);
            else box(x0, x1, y0, y1, z0 + lz * i / n, z0 + lz * (i + 1) / n, c, 1);
    }

    private void build() {
        Board b = game.board; int o = b.offset;
        double edge = half + .5 + .65;
        box(-edge, edge, -.45, 0, -edge, edge, BOARD, -1);                                     // the board
        box(-edge - .5, edge + .5, -.45, .28, edge, edge + .5, WOOD, -1);                     // wooden frame
        box(-edge - .5, edge + .5, -.45, .28, -edge - .5, -edge, WOOD, -1);
        box(-edge - .5, -edge, -.45, .28, -edge, edge, WOOD, -1);
        box(edge, edge + .5, -.45, .28, -edge, edge, WOOD, -1);
        // squares: the same colors and symbols as the flat board
        for (Cell c : b.cells()) {
            if (inCastle(c.row, c.col, o) || inCenter(c.row, c.col, o)) continue;
            Color col = SQUARE; Deco deco = null;
            if (c.kind == Cell.Kind.HOME) col = Theme.board(c.homeOwner);
            if (c.startOwner != null) { col = Theme.board(c.startOwner); deco = g -> text(g, "#", 50, 50, Theme.boardFont(50), Color.WHITE); }
            else if (c.arrowOwner != null) { char dir = c.arrowDir; Color ac = Theme.board(c.arrowOwner); deco = g -> arrow(g, dir, 50, 50, 50, ac); }
            else if (c.special == Cell.Special.SAFE) deco = g -> { g.setColor(STAR); g.fill(Icons.star(50, 52, 33, 14, 5)); };
            else if (c.special == Cell.Special.QUESTION) { Difficulty lv = c.questionLevel; deco = g -> BoardView.questionMark(g, lv, 50, 50, 100); }
            else if (c.special == Cell.Special.SURPRISE) deco = g -> g.drawImage(Theme.image("gift_small.png"), 19, 19, 62, 62, null);
            double x = c.col - half, z = c.row - half;
            box(x - .46, x + .46, 0, .14, z - .46, z + .46, col, 0, deco);
        }
        // the finish: a four-colored pyramid
        box(-1.5, 1.5, 0, .14, -1.5, 1.5, CENTER, -1);
        double[][] corner = {{-1.5, -1.5}, {1.5, -1.5}, {1.5, 1.5}, {-1.5, 1.5}};
        Animal[] side = {Animal.RABBIT, Animal.FROG, Animal.CAT, Animal.BIRD};
        for (int i = 0; i < 4; i++) {
            double[][] v = {{corner[i][0], .14, corner[i][1]}, {corner[(i + 1) % 4][0], .14, corner[(i + 1) % 4][1]}, {0, 1.0, 0}};
            double[] n = norm(cross(sub(v[1], v[0]), sub(v[2], v[0])));
            double[] mid = {(v[0][0] + v[1][0]) / 2, 0, (v[0][2] + v[1][2]) / 2};
            if (dot(n, mid) < 0) n = new double[]{-n[0], -n[1], -n[2]};
            face(v, n, Theme.board(side[i]), 1, null);
        }
        // castles: walls with a gate facing the center, four towers, a flag on the outer one
        Set<Animal> used = new HashSet<>();
        for (Player p : game.players) used.add(p.animal);
        for (Animal a : Animal.BOARD_ORDER) {
            int[] rc = BoardView.castle(a, o);
            double cx = rc[1] + 2.5 - half, cz = rc[0] + 2.5 - half;
            Color col = used.contains(a) ? Theme.board(a) : faded(Theme.board(a)), stone = mix(col, Color.WHITE, .2), dark = shade(col, .66);
            box(cx - 2.9, cx + 2.9, 0, .3, cz - 2.9, cz + 2.9, dark, 0);
            Color yardSpot = mix(col, Color.WHITE, .78);
            box(cx - 1.95, cx + 1.95, .3, .36, cz - 1.95, cz + 1.95, YARD, 0, g -> {
                g.setColor(yardSpot);
                for (double[] s : new double[][]{{24, 24}, {76, 24}, {24, 76}, {76, 76}}) g.fill(new Ellipse2D.Double(s[0] - 12, s[1] - 12, 24, 24));
            });
            double L = 2.45, T = .17, y0 = .3, y1 = .95, gx = -Math.signum(cx), gz = -Math.signum(cz);
            for (int s = -1; s <= 1; s += 2) {
                double zw = cz + s * L, xw = cx + s * L;
                if (s == gz) { wall(cx - L, cx - .6, zw - T, zw + T, y0, y1, stone); wall(cx + .6, cx + L, zw - T, zw + T, y0, y1, stone); box(cx - .6, cx + .6, y1 - .22, y1, zw - T, zw + T, stone, 1); }
                else wall(cx - L, cx + L, zw - T, zw + T, y0, y1, stone);
                if (s == gx) { wall(xw - T, xw + T, cz - L, cz - .6, y0, y1, stone); wall(xw - T, xw + T, cz + .6, cz + L, y0, y1, stone); box(xw - T, xw + T, y1 - .22, y1, cz - .6, cz + .6, stone, 1); }
                else wall(xw - T, xw + T, cz - L, cz + L, y0, y1, stone);
                for (double t = -L + .55; t <= L - .5; t += .62) {                                   // battlements
                    box(cx + t - .14, cx + t + .14, y1, y1 + .2, zw - T, zw + T, stone, 1);
                    box(xw - T, xw + T, y1, y1 + .2, cz + t - .14, cz + t + .14, stone, 1);
                }
            }
            for (int[] sxz : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) {
                double tx = cx + sxz[0] * L, tz = cz + sxz[1] * L; boolean tall = sxz[0] * cx > 0 && sxz[1] * cz > 0;
                double th = tall ? (grid > 15 ? 1.75 : 2.1) : 1.45, ch = tall ? 1.05 : .85;
                cylinder(tx, tz, .5, y0, y0 + th, stone);
                for (int i = 0; i < 8; i++) { double an = i * Math.PI / 4, mx = tx + Math.cos(an) * .42, mz = tz + Math.sin(an) * .42;
                    box(mx - .09, mx + .09, y0 + th, y0 + th + .2, mz - .09, mz + .09, stone, 1); }
                cone(tx, tz, .62, y0 + th + .2, ch, dark);
                if (tall) flags.put(a, new double[]{tx, y0 + th + .2 + ch - .1, tz});
            }
        }
    }

    private static boolean inCastle(int r, int c, int o) { boolean top = r >= o && r < o + 6, bottom = r >= o + 9 && r < o + 15, left = c >= o && c < o + 6, rightSide = c >= o + 9 && c < o + 15; return (top || bottom) && (left || rightSide); }
    private static boolean inCenter(int r, int c, int o) { return r >= o + 6 && r <= o + 8 && c >= o + 6 && c <= o + 8; }

    /* ======================================================================================================
     * Camera and projection
     * ====================================================================================================== */

    private void setCamera() {
        double cp = Math.cos(pitch);
        cam = new double[]{target[0] + dist * Math.sin(yaw) * cp, target[1] + dist * Math.sin(pitch), target[2] + dist * Math.cos(yaw) * cp};
        fwd = norm(sub(target, cam));
        right = norm(cross(fwd, new double[]{0, 1, 0}));
        up = cross(right, fwd);
    }

    /** @return the screen x, y of a 3D point and its distance from the camera along the view */
    double[] project(double x, double y, double z) {
        double dx = x - cam[0], dy = y - cam[1], dz = z - cam[2];
        double d = dx * fwd[0] + dy * fwd[1] + dz * fwd[2];
        return new double[]{ox + scale * (dx * right[0] + dy * right[1] + dz * right[2]) / d, oy - scale * (dx * up[0] + dy * up[1] + dz * up[2]) / d, d};
    }

    /** Scales and centers the board (with its flags) in the component. */
    private void fit(int w, int h) {
        scale = 1; ox = 0; oy = 0;
        double e = half + 1.7, minX = 1e9, maxX = -1e9, minY = 1e9, maxY = -1e9;
        for (int[] s : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}})
            for (double[] p : new double[][]{project(s[0] * e, -.45, s[1] * e), project(s[0] * (half + 1), 4.6, s[1] * (half - .6)), project(s[0] * (half - .6), 4.6, s[1] * (half + 1))}) {
                minX = Math.min(minX, p[0]); maxX = Math.max(maxX, p[0]); minY = Math.min(minY, p[1]); maxY = Math.max(maxY, p[1]);
            }
        double m = 8;
        scale = Math.min((w - 2 * m) / (maxX - minX), (h - 2 * m) / (maxY - minY));
        ox = w / 2.0 - scale * (maxX + minX) / 2; oy = h / 2.0 - scale * (maxY + minY) / 2;
        tilt = Math.sin(pitch);
    }

    /** Paints the board (everything that does not move) into {@link #base}. */
    private void bake(int w, int h, double s) {
        setCamera(); fit(w, h);
        base = new BufferedImage(Math.max(1, (int) Math.ceil(w * s)), Math.max(1, (int) Math.ceil(h * s)), BufferedImage.TYPE_INT_ARGB);
        baseW = w; baseH = h; baseScale = s; dirty = false;
        Graphics2D g = base.createGraphics();
        g.scale(s, s); Theme.quality(g);
        // soft shadow of the board on the table
        double e = half + 1.65;
        for (int i = 3; i >= 1; i--) {
            double grow = .2 * i;
            Path2D sh = path(new double[][]{project(-e - grow + .25, -.45, -e - grow + .25), project(e + grow + .25, -.45, -e - grow + .25), project(e + grow + .25, -.45, e + grow + .25), project(-e - grow + .25, -.45, e + grow + .25)});
            g.setColor(new Color(10, 2, 8, 22)); g.fill(sh);
        }
        List<Object[]> under = new ArrayList<>(), ground = new ArrayList<>(); List<Poly> up = new ArrayList<>();
        for (Face f : faces) {
            double[] c = new double[3];
            for (double[] v : f.v) for (int i = 0; i < 3; i++) c[i] += v[i] / f.v.length;
            if (dot(f.n, sub(cam, c)) <= 0) continue;                       // turned away from the camera
            double[][] p = new double[f.v.length][];
            for (int i = 0; i < p.length; i++) p[i] = project(f.v[i][0], f.v[i][1], f.v[i][2]);
            Poly poly = new Poly(path(p), shade(f.c, .62 + .5 * Math.max(0, dot(f.n, LIGHT))), project(c[0], c[1], c[2])[2]);
            if (f.layer > 0) up.add(poly); else (f.layer < 0 ? under : ground).add(new Object[]{poly, f.deco, p});
        }
        Comparator<Object[]> far = (a, b) -> Double.compare(((Poly) b[0]).d, ((Poly) a[0]).d);
        under.sort(far); ground.sort(far); up.sort((a, b) -> Double.compare(b.d, a.d));
        for (List<Object[]> layer : List.of(under, ground))
            for (Object[] it : layer) {
                fill(g, (Poly) it[0]);
                Deco deco = (Deco) it[1];
                if (deco != null) {
                    double[][] p = (double[][]) it[2];
                    Graphics2D t = (Graphics2D) g.create();
                    t.transform(new AffineTransform((p[1][0] - p[0][0]) / 100, (p[1][1] - p[0][1]) / 100, (p[3][0] - p[0][0]) / 100, (p[3][1] - p[0][1]) / 100, p[0][0], p[0][1]));
                    deco.draw(t); t.dispose();
                }
            }
        for (Poly p : up) fill(g, p);
        raised = up;
        g.dispose();
    }

    private static Path2D path(double[][] p) {
        Path2D s = new Path2D.Double();
        for (int i = 0; i < p.length; i++) if (i == 0) s.moveTo(p[i][0], p[i][1]); else s.lineTo(p[i][0], p[i][1]);
        s.closePath();
        return s;
    }

    private static final BasicStroke SEAM = new BasicStroke(.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    /** Fills a face and strokes it in the same color, so no light seams show between faces. */
    private static void fill(Graphics2D g, Poly p) { g.setColor(p.fill); g.fill(p.path); g.setStroke(SEAM); g.draw(p.path); }

    /* ======================================================================================================
     * Painting
     * ====================================================================================================== */

    /** Something drawn on top of the board each frame (a piece, a ring, a flag), sorted by its distance. */
    private interface Item { double depth(); Rectangle2D box(); void draw(Graphics2D g); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.quality(g);
        int w = getWidth(), h = getHeight();
        double s = g.getTransform().getScaleX();
        if (dirty || base == null || w != baseW || h != baseH || s != baseScale) bake(w, h, s);
        g.drawImage(base, AffineTransform.getScaleInstance(1 / s, 1 / s), null);
        long now = System.currentTimeMillis();
        List<Item> items = new ArrayList<>();
        List<Object[]> newHits = new ArrayList<>(), badges = new ArrayList<>();
        pieces(items, newHits, badges, now);
        flashItems(items, now);
        for (Animal a : flags.keySet()) items.add(flagItem(a, now));
        items.sort((a, b) -> Double.compare(b.depth(), a.depth()));
        for (Item it : items) { it.draw(g); overdraw(g, it); }
        for (Object[] b : badges) badge(g, (double[]) b[0], (Integer) b[1]);
        viewButtons(g, h);
        synchronized (hits) { hits.clear(); hits.addAll(newHits); }
        g.dispose();
    }

    /** Paints again, inside the item's rectangle, the walls and towers that stand nearer to the camera than the item. */
    private void overdraw(Graphics2D g, Item it) {
        Rectangle2D box = it.box(); double d = it.depth();
        Shape old = g.getClip();
        g.clip(box);
        for (Poly p : raised) if (p.d < d && p.box.intersects(box)) fill(g, p);
        g.setClip(old);
    }

    /** Where each piece stands: castle spot, square (side by side when several share it) or the finish. */
    private void pieces(List<Item> items, List<Object[]> newHits, List<Object[]> badges, long now) {
        Map<String, List<Object[]>> groups = new LinkedHashMap<>();
        for (Player p : game.players)
            for (int k = 0; k < 4; k++) {
                int pos = p.pieces[k];
                String key = pos < 0 ? "C-" + p.animal + k : game.keyOf(p, pos);
                groups.computeIfAbsent(key, x -> new ArrayList<>()).add(new Object[]{p, k, pos});
            }
        double wave = (1 - Math.cos((now % 1000) / 1000.0 * 2 * Math.PI)) / 2;
        moving = false;
        for (Map.Entry<String, List<Object[]>> e : groups.entrySet()) {
            List<Object[]> ps = e.getValue(); String key = e.getKey();
            for (int j = 0; j < ps.size(); j++) {
                Player p = (Player) ps.get(j)[0]; int k = (Integer) ps.get(j)[1], pos = (Integer) ps.get(j)[2];
                double[] at = spot(p, k, key, j, ps.size());
                if (at == null) continue;
                boolean block = false;
                if (!key.startsWith("C-") && !Board.isFinishKey(key)) { int same = 0; for (Object[] x : ps) if (x[0] == p) same++; block = same >= 2; }
                double[] m = animate(p.animal.name() + k, key, pos, at, now);
                boolean still = m[6] >= 1, can = still && canMove(p, k);
                if (!still) moving = true;
                double x = m[0], y = m[1], z = m[2], sc = m[3], lift = m[4];
                if (can) items.add(ring(x, y, z, (.42 + .08 * wave) * sc, new Color(MOVABLE.getRed(), MOVABLE.getGreen(), MOVABLE.getBlue(), (int) (242 - 140 * wave)), 3.2f));
                if (block && still) items.add(ring(x, y, z, .4 * sc, BLOCK, 2.4f));
                items.add(shadowItem(x, y, z, sc, lift));
                double[] info = new double[4];
                items.add(pawnItem(Theme.board(p.animal), x, y, z, sc, lift, m[5], at[4], info));
                if (can) { newHits.add(new Object[]{info, p, k}); badges.add(new Object[]{info, k + 1}); }
            }
        }
    }

    /** @return {x, y, z, size, depth bias} of a piece, or null if its square is unknown */
    private double[] spot(Player p, int k, String key, int j, int n) {
        if (key.startsWith("C-")) {
            int[] rc = BoardView.castle(p.animal, game.board.offset);
            double cx = rc[1] + 2.5 - half, cz = rc[0] + 2.5 - half;
            return new double[]{cx + (k % 2 == 1 ? 1 : -1), .36, cz + (k < 2 ? -1 : 1), 1, 0};
        }
        if (Board.isFinishKey(key)) { double[] f = finish(p.animal, j, n); return new double[]{f[0], f[1], f[2], .62, -3}; }
        Cell c = game.board.cell(key);
        if (c == null) return null;
        double x = c.col - half, z = c.row - half, sc = 1;
        if (n > 1) {
            double[][] off = n == 2 ? new double[][]{{-.2, 0}, {.2, 0}} : n == 3 ? new double[][]{{-.2, -.16}, {.2, -.16}, {0, .18}} : new double[][]{{-.2, -.2}, {.2, -.2}, {-.2, .2}, {.2, .2}};
            double[] q = off[Math.min(j, off.length - 1)];
            x += q[0]; z += q[1]; sc = .8;
        }
        return new double[]{x, .14, z, sc, 0};
    }

    /** A spot on the pyramid side of the animal's color (several finished pieces stand in a row). */
    private static double[] finish(Animal a, int j, int n) {
        double dx = a == Animal.BIRD ? -1 : a == Animal.FROG ? 1 : 0, dz = a == Animal.RABBIT ? -1 : a == Animal.CAT ? 1 : 0, o = (j - (n - 1) / 2.0) * .34;
        return new double[]{dx + dz * o, .42, dz + dx * o};
    }

    /**
     * The position at which a piece is drawn now. When the game moves a piece (one square per step), the piece hops
     * there; a long move (leaving the castle, a capture, a surprise) is one high arc; a piece that only shifts on a
     * shared square slides. The game itself is not slowed down: this only follows what the game already did. On a long
     * move (6 and 6 = 30 squares) the drawing can be a few squares behind; that is still a step, never an arc.
     * A jump to the finish is always longer than {@link #STEPS_BEHIND}, because the home path is in between.
     *
     * @return {x, y, z, size, lift, squash, progress 0–1}
     */
    private double[] animate(String id, String key, int pos, double[] at, long now) {
        Motion m = motion.get(id);
        if (m == null) {
            m = new Motion(); m.fx = m.tx = at[0]; m.fy = m.ty = at[1]; m.fz = m.tz = at[2]; m.fs = m.ts = at[3]; m.key = key; m.pos = pos; m.t0 = now - 10_000;
            motion.put(id, m);
        }
        if (at[0] != m.tx || at[1] != m.ty || at[2] != m.tz || at[3] != m.ts) {
            double[] cur = position(m, now);
            m.fx = cur[0]; m.fy = cur[1]; m.fz = cur[2]; m.fs = cur[3];
            m.tx = at[0]; m.ty = at[1]; m.tz = at[2]; m.ts = at[3];
            double dist = Math.hypot(m.tx - m.fx, m.tz - m.fz);
            boolean moved = !key.equals(m.key);
            long gap = now - m.changed;
            if (!moved) { m.dur = 220; m.h = 0; }                                                // shifted on a shared square
            else if (pos >= 0 && m.pos >= 0 && Math.abs(pos - m.pos) <= STEPS_BEHIND) {          // steps: as fast as the game steps, with a lower hop on a fast (long) move
                m.dur = gap < 400 ? Math.max(60, Math.min(200, gap * .95)) : 170; m.h = .5 * Math.min(1, m.dur / 170);
            }
            else { m.dur = Math.min(800, 300 + dist * 45); m.h = Math.min(3.2, .6 + dist * .3); }     // a jump over many squares
            if (moved) m.changed = now;
            m.key = key; m.pos = pos; m.t0 = now; m.landed = -1;
        }
        return position(m, now);
    }

    private static double[] position(Motion m, long now) {
        double f = Math.min(1, Math.max(0, (now - m.t0) / m.dur)), e = f * f * (3 - 2 * f);
        if (f >= 1 && m.h > 0 && m.landed < 0) m.landed = now;
        double squash = m.landed >= 0 ? Math.max(0, 1 - (now - m.landed) / 220.0) : 0;
        return new double[]{m.fx + (m.tx - m.fx) * e, m.fy + (m.ty - m.fy) * e, m.fz + (m.tz - m.fz) * e, m.fs + (m.ts - m.fs) * e,
                Math.sin(Math.PI * f) * m.h, squash, f};
    }

    private boolean canMove(Player p, int k) {
        return (p == game.current() && game.phase == Game.Phase.MOVE && game.moves.containsKey(k))
                || (game.phase == Game.Phase.CHOOSE && p == game.chooserPlayer && game.chooserPieces.contains(k));
    }

    /** A pawn: base, body, collar and head, lit from the top left. info gets {center x, center y, hit radius, top y}. */
    private Item pawnItem(Color c, double x, double y, double z, double s, double lift, double squash, double bias, double[] info) {
        double[] b = project(x, y + lift, z), t = project(x, y + lift + s, z);
        double w = scale / b[2] * s * (1 + squash * .14), H = (b[1] - t[1]) * (1 - squash * .2), X = b[0], by = b[1];
        double top = Math.min(by - 1.05 * H, by - .45 * w) ;
        Rectangle2D box = new Rectangle2D.Double(X - .4 * w - 2, top - 2, .8 * w + 4, by + .34 * w * tilt - top + 4);
        info[0] = X; info[1] = by - .45 * H - (H < .2 * w ? .1 * w : 0); info[2] = Math.max(.45 * w, 14); info[3] = top;
        double depth = b[2] + bias - (lift > 0 ? .3 : 0);
        return new Item() {
            public double depth() { return depth; }
            public Rectangle2D box() { return box; }
            public void draw(Graphics2D g) {
                Stroke outline = new BasicStroke(1f); Color edge = shade(c, .45);
                LinearGradientPaint side = new LinearGradientPaint(new Point2D.Double(X - .36 * w, 0), new Point2D.Double(X + .36 * w + .01, 0),
                        new float[]{0, .45f, 1}, new Color[]{shade(c, 1.3), shade(c, 1.05), shade(c, .68)});
                g.setStroke(outline);
                Ellipse2D foot = new Ellipse2D.Double(X - .34 * w, by - .34 * w * tilt, .68 * w, .68 * w * tilt);
                g.setColor(shade(c, .55)); g.fill(foot);
                g.fill(new Rectangle2D.Double(X - .34 * w, by - .1 * H, .68 * w, .1 * H));
                Ellipse2D rim = new Ellipse2D.Double(X - .34 * w, by - .1 * H - .34 * w * tilt, .68 * w, .68 * w * tilt);
                g.setPaint(side); g.fill(rim); g.setColor(edge); g.draw(rim);
                Path2D body = new Path2D.Double();
                body.moveTo(X - .27 * w, by - .1 * H);
                body.quadTo(X - .1 * w, by - .32 * H, X - .12 * w, by - .62 * H);
                body.lineTo(X + .12 * w, by - .62 * H);
                body.quadTo(X + .1 * w, by - .32 * H, X + .27 * w, by - .1 * H);
                body.closePath();
                g.setPaint(side); g.fill(body); g.setColor(edge); g.draw(body);
                Ellipse2D collar = new Ellipse2D.Double(X - .22 * w, by - .63 * H - .22 * w * tilt, .44 * w, .44 * w * tilt);
                g.setPaint(side); g.fill(collar); g.setColor(edge); g.draw(collar);
                double hr = .2 * w, hx = X, hy = by - .8 * H;
                g.setPaint(new RadialGradientPaint(new Point2D.Double(hx - hr * .4, hy - hr * .45), (float) (hr * 1.5),
                        new float[]{0, .5f, 1}, new Color[]{mix(c, Color.WHITE, .65), c, shade(c, .6)}));
                Ellipse2D head = new Ellipse2D.Double(hx - hr, hy - hr, 2 * hr, 2 * hr);
                g.fill(head); g.setColor(edge); g.draw(head);
            }
        };
    }

    private Item shadowItem(double x, double y, double z, double s, double lift) {
        double[] p = project(x + .1, y, z + .08);
        double w = scale / p[2] * s, rx = .4 * w, ry = rx * tilt, a = .32 * Math.max(.2, 1 - lift / 3);
        Rectangle2D box = new Rectangle2D.Double(p[0] - rx - 1, p[1] - ry - 1, 2 * rx + 2, 2 * ry + 2);
        double depth = p[2] + .05;
        return new Item() {
            public double depth() { return depth; }
            public Rectangle2D box() { return box; }
            public void draw(Graphics2D g) { g.setColor(new Color(30, 10, 25, (int) (255 * a))); g.fill(new Ellipse2D.Double(p[0] - rx, p[1] - ry, 2 * rx, 2 * ry)); }
        };
    }

    /** A ring lying on the ground around a point (movable piece, Double Block, capture / finish flash). */
    private Item ring(double x, double y, double z, double r, Color c, float width) {
        Path2D ring = new Path2D.Double();
        for (int i = 0; i <= 28; i++) {
            double a = i * 2 * Math.PI / 28; double[] p = project(x + r * Math.cos(a), y + .01, z + r * Math.sin(a));
            if (i == 0) ring.moveTo(p[0], p[1]); else ring.lineTo(p[0], p[1]);
        }
        Rectangle2D b = ring.getBounds2D();
        Rectangle2D box = new Rectangle2D.Double(b.getX() - width, b.getY() - width, b.getWidth() + 2 * width, b.getHeight() + 2 * width);
        double depth = project(x, y, z)[2] + .1;
        return new Item() {
            public double depth() { return depth; }
            public Rectangle2D box() { return box; }
            public void draw(Graphics2D g) { g.setColor(c); g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(ring); }
        };
    }

    /** The key number (1–4) of a movable piece, in a dark badge above its head. */
    private static void badge(Graphics2D g, double[] info, int n) {
        double r = 11, x = info[0], y = info[3] - r - 3;
        Ellipse2D c = new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r);
        g.setColor(Theme.INK); g.fill(c);
        g.setColor(Color.WHITE); g.setStroke(new BasicStroke(2f)); g.draw(c);
        text(g, String.valueOf(n), x, y, Theme.bodyBold(13), Color.WHITE);
    }

    /* ---------- flags ---------- */

    private Item flagItem(Animal a, long now) {
        double[] f = flags.get(a);
        double[] base0 = project(f[0], f[1], f[2]), top = project(f[0], f[1] + 1.35, f[2]);
        double gl = Math.hypot(right[0], right[2]), rx = right[0] / gl, rz = right[2] / gl;
        int[] rc = BoardView.castle(a, game.board.offset);
        double cx = rc[1] + 2.5 - half, cz = rc[0] + 2.5 - half, d = Math.signum(cx * rx + cz * rz) == 0 ? 1 : Math.signum(cx * rx + cz * rz);
        boolean used = false; for (Player p : game.players) used |= p.animal == a;
        Color c = used ? Theme.board(a) : faded(Theme.board(a));
        int K = 10; double[][] tops = new double[K + 1][], bots = new double[K + 1][]; double[] waves = new double[K + 1];
        for (int j = 0; j <= K; j++) {
            double u = j / (double) K, wz = Math.sin(u * 4.2 - now / 260.0 + a.ordinal() * 1.7) * .11 * u;   // the cloth waves more toward its free end
            double px = f[0] + d * rx * (.04 + u * 1.25) - rz * wz, pz = f[2] + d * rz * (.04 + u * 1.25) + rx * wz;
            tops[j] = project(px, f[1] + 1.27, pz); bots[j] = project(px, f[1] + .49, pz); waves[j] = wz;
        }
        Rectangle2D box = new Rectangle2D.Double(Math.min(Math.min(base0[0], top[0]), Math.min(tops[K][0], bots[K][0])) - 4, top[1] - 4, 0, 0);
        double maxX = Math.max(Math.max(base0[0], top[0]), Math.max(tops[K][0], bots[K][0])) + 4, maxY = Math.max(base0[1], Math.max(bots[0][1], bots[K][1])) + 4;
        box.setRect(box.getX(), box.getY(), maxX - box.getX(), maxY - box.getY());
        double depth = base0[2] - .5;
        return new Item() {
            public double depth() { return depth; }
            public Rectangle2D box() { return box; }
            public void draw(Graphics2D g) {
                g.setColor(POLE); g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(base0[0], base0[1], top[0], top[1]));
                g.setColor(KNOB); g.fill(new Ellipse2D.Double(top[0] - 3, top[1] - 3, 6, 6));
                for (int j = 0; j < K; j++) {
                    double k = Math.max(.7, Math.min(1.25, .95 + (waves[j + 1] - waves[j]) * 3.5 * d));      // folds facing the light are brighter
                    Poly strip = new Poly(path(new double[][]{tops[j], tops[j + 1], bots[j + 1], bots[j]}), shade(c, k), 0);
                    fill(g, strip);
                }
                double[] m1 = tops[K / 2], m2 = bots[K / 2];
                emblem(g, a, (m1[0] + m2[0]) / 2, (m1[1] + m2[1]) / 2, Math.abs(m2[1] - m1[1]), c);
            }
        };
    }

    /** The animal's symbol on its flag: Bird a star, Rabbit a crescent, Frog a clover, Cat a crown. */
    private static void emblem(Graphics2D g, Animal a, double x, double y, double s, Color flag) {
        if (s < 4) return;
        g.setColor(Color.WHITE);
        switch (a) {
            case BIRD: g.fill(Icons.star(x, y, .21 * s, .09 * s, 5)); break;
            case RABBIT: {
                Area moon = new Area(new Ellipse2D.Double(x - .2 * s, y - .2 * s, .4 * s, .4 * s));
                moon.subtract(new Area(new Ellipse2D.Double(x - .08 * s, y - .23 * s, .34 * s, .34 * s)));
                g.fill(moon); break;
            }
            case FROG: {
                double r = .09 * s;
                for (double[] q : new double[][]{{0, -.1}, {-.1, .03}, {.1, .03}}) g.fill(new Ellipse2D.Double(x + q[0] * s - r, y + q[1] * s - r, 2 * r, 2 * r));
                g.fill(new Rectangle2D.Double(x - .02 * s, y + .03 * s, .04 * s, .2 * s)); break;
            }
            default: {
                double[][] pts = {{-.22, .14}, {-.25, -.14}, {-.11, -.02}, {0, -.2}, {.11, -.02}, {.25, -.14}, {.22, .14}};
                double[][] p = new double[pts.length][];
                for (int i = 0; i < pts.length; i++) p[i] = new double[]{x + pts[i][0] * s, y + pts[i][1] * s};
                g.fill(path(p));
            }
        }
    }

    /* ---------- capture / finish rings ---------- */

    /** Starts the ring animation on a square (EDT). */
    private void flash(String key, Animal who, boolean capture) {
        double[] at;
        if (Board.isFinishKey(key)) at = finish(who, 0, 1);
        else { Cell c = game.board.cell(key); if (c == null) return; at = new double[]{c.col - half, .14, c.row - half}; }
        flashes.add(new double[]{at[0], at[1], at[2], System.currentTimeMillis(), capture ? 0xD32F2F : 0xE0A800});
        repaint();
    }

    private void flashItems(List<Item> items, long now) {
        flashes.removeIf(f -> now - f[3] > FLASH_MS);
        for (double[] f : flashes) {
            double t = (now - f[3]) / (double) FLASH_MS; Color c = new Color((int) f[4]);
            items.add(ring(f[0], f[1], f[2], .45 + 1.2 * t, new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (230 * (1 - t))), (float) (6 * (1 - t) + 1.5)));
        }
    }

    /* ======================================================================================================
     * Clicks
     * ====================================================================================================== */

    private Object[] hit(Point p) {
        Object[] best = null; double bd = 1e9;
        synchronized (hits) {
            for (Object[] h : hits) {
                double[] i = (double[]) h[0]; double d = Math.hypot(p.x - i[0], p.y - i[1]);
                if (d <= i[2] * 1.5 && d < bd) { bd = d; best = h; }
            }
        }
        return best;
    }

    private void click(Point p) {
        int b = button(p);
        if (b == 0) { goalPitch = goalPitch > (TABLE + TOP) / 2 ? TABLE : TOP; return; }
        if (b == 1 || b == 2) { goalYaw = Math.round(goalYaw / (Math.PI / 2)) * (Math.PI / 2) + (b == 1 ? -1 : 1) * Math.PI / 2; return; }
        if (b == 3) { if (onClassic != null) SwingUtilities.invokeLater(onClassic); return; }   // after this click, the screen replaces this board
        Object[] h = hit(p);
        if (h != null) ctl.pieceClicked((Player) h[1], (Integer) h[2]);
    }


    /* ======================================================================================================
     * View: top / table view and turning the board (bonus)
     * ====================================================================================================== */

    /** Moves the camera a step toward its goal. @return true while it is still moving */
    private boolean glide() {
        double dy = goalYaw - yaw, dp = goalPitch - pitch;
        if (Math.abs(dy) < .002 && Math.abs(dp) < .002) {
            if (dy != 0 || dp != 0) { yaw = goalYaw; pitch = goalPitch; dirty = true; return true; }
            return false;
        }
        yaw += dy * .2; pitch += dp * .2; dirty = true;
        return true;
    }

    /**
     * Adds the 2D button to the view buttons: it switches the game screen to the classic flat board.
     *
     * @param action what the game screen does to show the classic board
     */
    public void onClassicBoard(Runnable action) { onClassic = action; repaint(); }

    /**
     * Whether a press at this point plays the button click: true on the round view buttons (they are painted, so the
     * program's click for real buttons does not reach them), false on the board and the pieces.
     */
    public boolean playsClickAt(int x, int y) { return button(new Point(x, y)) >= 0; }

    /** @return the view button under the point (0 top / table view, 1 turn left, 2 turn right, 3 classic board) or −1 */
    private int button(Point p) {
        for (int i = 0; i < buttons.length; i++) if (buttons[i] != null && buttons[i].contains(p)) return i;
        return -1;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        switch (button(e.getPoint())) {
            case 0: return goalPitch > (TABLE + TOP) / 2 ? "Table view – see the board from the side" : "Top view – see the board from above";
            case 1: return "Turn the board to the left (or drag the board)";
            case 2: return "Turn the board to the right (or drag the board)";
            case 3: return "Show the classic flat board";
            default: return null;
        }
    }

    /** Round buttons in the bottom-left corner of the board: TOP / 3D, turn left, turn right, and 2D (classic board). */
    private void viewButtons(Graphics2D g, int h) {
        double d = 36, gap = 8, x = 10, y = h - d - 10;
        buttons[3] = null;
        for (int i = 0; i < (onClassic != null ? 4 : 3); i++) {
            Rectangle2D r = new Rectangle2D.Double(x + i * (d + gap), y, d, d);
            buttons[i] = r;
            Ellipse2D c = new Ellipse2D.Double(r.getX(), r.getY(), d, d);
            g.setColor(hover == i ? Theme.LIME : Theme.PAPER2); g.fill(c);
            g.setColor(Theme.INK); g.setStroke(new BasicStroke(2f)); g.draw(c);
            double cx = r.getCenterX(), cy = r.getCenterY();
            if (i == 0) text(g, goalPitch > (TABLE + TOP) / 2 ? "3D" : "TOP", cx, cy + 1, Theme.title(goalPitch > (TABLE + TOP) / 2 ? 19 : 16), Theme.INK);
            else if (i == 3) text(g, "2D", cx, cy + 1, Theme.title(19), Theme.INK);
            else {
                Graphics2D t = (Graphics2D) g.create();
                if (i == 2) { t.translate(cx, 0); t.scale(-1, 1); t.translate(-cx, 0); }   // turn right = the mirror image of turn left
                turnIcon(t, cx, cy); t.dispose();
            }
        }
    }

    /** A round arrow turning to the left (counterclockwise), with its head at the top. */
    private static void turnIcon(Graphics2D g, double cx, double cy) {
        double r = 9;
        g.setColor(Theme.INK); g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 100, 250, Arc2D.OPEN));
        double ex = cx + r * Math.cos(Math.toRadians(100)), ey = cy - r * Math.sin(Math.toRadians(100));
        Path2D head = new Path2D.Double();
        head.moveTo(ex + 5, ey - 4); head.lineTo(ex, ey); head.lineTo(ex + 5, ey + 4);
        g.draw(head);
    }

    /* ---------- test hooks (used by EngineTest) ---------- */

    /**
     * Test hook: where the last paint drew piece k of a player as a movable (clickable) piece.
     *
     * @return the point to click, or null if the piece is not drawn as movable
     */
    public Point2D.Double movablePiecePoint(Player p, int k) {
        synchronized (hits) {
            for (Object[] h : hits)
                if (h[1] == p && (Integer) h[2] == k) { double[] i = (double[]) h[0]; return new Point2D.Double(i[0], i[1]); }
        }
        return null;
    }

    /** Test hook: shows the board from the top or the table, turned by a number of quarters, at once (no gliding). */
    public void setView(boolean top, int quarterTurns) {
        goalPitch = pitch = top ? TOP : TABLE;
        goalYaw = yaw = quarterTurns * Math.PI / 2;
        dirty = true;
    }

    /* ---------- the player's choice: 3D or classic board (remembered between runs, like the sound setting) ---------- */

    private static final java.util.prefs.Preferences PREFS = prefs();
    private static java.util.prefs.Preferences prefs() {
        try { return java.util.prefs.Preferences.userNodeForPackage(BoardView3D.class); } catch (Exception | Error e) { return null; }
    }

    /** @return true if the game shows the 3D board (the default), false for the classic flat board */
    public static boolean chosen() {
        try { return PREFS == null || PREFS.getBoolean("board3d", true); } catch (Exception e) { return true; }
    }

    /** Remembers the player's choice of board. @param on true for the 3D board, false for the classic one */
    public static void choose(boolean on) {
        try { if (PREFS != null) PREFS.putBoolean("board3d", on); } catch (Exception ignored) { /* the choice is just not remembered */ }
    }

    /* ======================================================================================================
     * Small helpers
     * ====================================================================================================== */

    private static double[] sub(double[] a, double[] b) { return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }
    private static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    private static double[] cross(double[] a, double[] b) { return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]}; }
    private static double[] norm(double[] v) { double l = Math.sqrt(dot(v, v)); return new double[]{v[0] / l, v[1] / l, v[2] / l}; }

    /** @return the color made darker (k &lt; 1) or lighter (k &gt; 1) */
    static Color shade(Color c, double k) {
        return new Color(clamp(c.getRed() * k), clamp(c.getGreen() * k), clamp(c.getBlue() * k), c.getAlpha());
    }

    private static Color mix(Color a, Color b, double t) {
        return new Color(clamp(a.getRed() + (b.getRed() - a.getRed()) * t), clamp(a.getGreen() + (b.getGreen() - a.getGreen()) * t), clamp(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private static int clamp(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }

    /** The pale color of a castle whose animal is not playing (same as the flat board). */
    private static Color faded(Color c) {
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        Color d = Color.getHSBColor(hsb[0], hsb[1] * 0.15f, Math.min(1f, hsb[2] * 0.9f + 0.1f));
        return new Color(d.getRed(), d.getGreen(), d.getBlue());
    }

    private static void text(Graphics2D g, String s, double cx, double cy, Font f, Color c) {
        g.setFont(f); g.setColor(c);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, (float) (cx - fm.stringWidth(s) / 2.0), (float) (cy + (fm.getAscent() - fm.getDescent()) / 2.0));
    }

    /** The arrow of an arrow square (same shape as the flat board), drawn in the square's 0–100 coordinates. */
    private static void arrow(Graphics2D g0, char dir, double cx, double cy, double len, Color c) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(cx, cy);
        g.rotate(dir == '↓' ? Math.PI / 2 : dir == '←' ? Math.PI : dir == '↑' ? -Math.PI / 2 : 0);
        g.setColor(c);
        g.setStroke(new BasicStroke((float) Math.max(2, len * 0.14), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double h = len / 2;
        g.draw(new Line2D.Double(-h, 0, h, 0));
        Path2D p = new Path2D.Double();
        p.moveTo(h - len * 0.32, -len * 0.3); p.lineTo(h, 0); p.lineTo(h - len * 0.32, len * 0.3);
        g.draw(p);
        g.dispose();
    }
}
