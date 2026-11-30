package View;

import Model.Animal;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.*;

/** Colors, fonts, images and shapes of the Elephant UI (same palette as the HTML prototype). */
public final class Theme {
    private Theme() {}

    public static final Color BG = new Color(0x2C0B24),
            PAPER = new Color(0xF6E9D1),
            PAPER2 = new Color(0xFBF3E3),
            INK = new Color(0x291327),
            MUTED = new Color(0x5D4058),
            LIME = new Color(0xD3E878),
            PINK = new Color(0xE991B5),
            CREAM = new Color(0xF6E9D1),
            OK = new Color(0x2F6B2A),
            BAD = new Color(0x9A2620),
            LIGHT_TEXT = new Color(0xE9CFE0),
            BANNER = new Color(0x1A0715),
            PAPER_BTN = new Color(0xE3CDA8),
            DISABLED = new Color(0x6E5A68),
            DISABLED_TEXT = new Color(0xD8C6D2),
            FIELD = new Color(0xFFFAF0),
            Q_EASY = new Color(0x89A881),
            Q_MEDIUM = new Color(0xE4CB78),
            Q_HARD = new Color(0xC87570);

    /** pastel animal colors used in the cards, badges and buttons */
    public static Color pastel(Animal a) {
        switch (a) {
            case CAT:
                return new Color(0xC87570);
            case BIRD:
                return new Color(0x89A881);
            case RABBIT:
                return new Color(0xE4CB78);
            default:
                return new Color(0x82A7C7);
        }
    }

    /** strong colors used on the board */
    public static Color board(Animal a) {
        switch (a) {
            case CAT:
                return new Color(0xD63A3A);
            case BIRD:
                return new Color(0x2E9B57);
            case RABBIT:
                return new Color(0xE8AE0C);
            default:
                return new Color(0x2F6BD3);
        }
    }

    /** Pastel color of a question level (chips and table pills): green easy, yellow medium, red hard. */
    public static Color level(Model.Difficulty d) {
        switch (d) {
            case EASY:
                return Q_EASY;
            case MEDIUM:
                return Q_MEDIUM;
            default:
                return Q_HARD;
        }
    }

    private static double cssScale = -1;

    /**
     * Swing's HTML renderer treats CSS "px" as points, so a width of 400px is drawn about 33 % wider on a 96-dpi screen
     * (Windows) than on a 72-dpi one (macOS). This converts a wanted width in real pixels into the CSS value that gives it.
     */
    public static int css(int px) {
        if (cssScale < 0) {
            try {
                cssScale =
                        new javax.swing.JLabel("<html><div style='width:1000px'>x</div></html>")
                                        .getPreferredSize()
                                        .width
                                / 1000.0;
            } catch (Throwable t) {
                cssScale = 1;
            }
            if (cssScale < 0.5 || cssScale > 2) cssScale = 1;
        }
        return (int) Math.round(px / cssScale);
    }

    private static Font titleBase, boardBase;

    static {
        titleBase = load("/fonts/Karantina-Bold.ttf", new Font("Impact", Font.PLAIN, 12));
        boardBase = load("/fonts/Poppins-Bold.ttf", new Font("SansSerif", Font.BOLD, 12));
    }

    private static Font load(String path, Font fallback) {
        try (InputStream in = Theme.class.getResourceAsStream(path)) {
            Font f = Font.createFont(Font.TRUETYPE_FONT, in);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
            return f;
        } catch (Exception e) {
            return fallback;
        }
    }

    /** The hand-lettered title font (Karantina, bundled), for titles and buttons. */
    public static Font title(float size) {
        return titleBase.deriveFont(Font.PLAIN, size);
    }

    /** The bold font of the board symbols (Poppins Bold, bundled): #, ? and the level letters. */
    public static Font boardFont(float size) {
        return boardBase.deriveFont(Font.PLAIN, size);
    }

    /** Body text font (Arial). */
    public static Font body(float size) {
        return new Font("Arial", Font.PLAIN, Math.round(size));
    }

    /** Bold body text font (Arial Bold). */
    public static Font bodyBold(float size) {
        return new Font("Arial", Font.BOLD, Math.round(size));
    }

    /**
     * Font for symbols that Arial does not contain on every system (✓, ✗). Java's logical "Dialog" font
     * falls back to a font that has them, so they never show as empty boxes.
     */
    public static Font symbol(float size, boolean bold) {
        return new Font(Font.DIALOG, bold ? Font.BOLD : Font.PLAIN, Math.round(size));
    }

    /** Wraps a symbol (✓, ✗) for an HTML label so it is drawn with the {@link #symbol} font. */
    public static String symbolHtml(String symbol) {
        return "<span style='font-family:Dialog'>" + symbol + "</span>";
    }

    private static final Map<String, BufferedImage> IMAGES = new HashMap<>();

    /**
     * Loads a picture from {@code resources/art} once and keeps it in memory.
     *
     * @param name file name, for example "gift.png"
     * @return the image, or an empty 1×1 image if it cannot be read (the game never crashes on missing art)
     */
    public static BufferedImage image(String name) {
        return IMAGES.computeIfAbsent(
                name,
                n -> {
                    try (InputStream in = Theme.class.getResourceAsStream("/art/" + n)) {
                        return ImageIO.read(in);
                    } catch (Exception e) {
                        return new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
                    }
                });
    }

    /** File name of an animal's portrait (shown on the game-over screen). */
    public static String portrait(Animal a) {
        return "portrait_" + a.name().toLowerCase() + ".png";
    }

    /* clip-path polygons from the CSS (percent coordinates) */
    static final double[][] TICKET = {
        {1, 8}, {8, 2}, {20, 6}, {33, 0}, {47, 5}, {60, 1}, {74, 6}, {87, 1}, {99, 7}, {97, 50},
        {100, 93}, {88, 99}, {74, 94}, {60, 100}, {46, 95}, {32, 100}, {18, 95}, {6, 100}, {0, 92},
        {2.5, 50}
    };
    static final double[][] TORN = {
        {0, 2}, {4, 0}, {9, 1.5}, {15, 0.3}, {22, 1.8}, {29, 0.2}, {36, 1.4}, {43, 0}, {51, 1.6},
        {58, 0.4}, {65, 1.7}, {72, 0.1}, {79, 1.5}, {86, 0.3}, {93, 1.6}, {100, 0.5}, {99.4, 20},
        {100, 45}, {99.3, 70}, {100, 98}, {95, 100}, {88, 98.6}, {81, 100}, {74, 98.4}, {67, 99.8},
        {60, 98.5}, {53, 100}, {46, 98.3}, {39, 99.7}, {32, 98.4}, {25, 100}, {18, 98.6},
        {11, 99.9}, {4, 98.5}, {0, 99.5}, {0.6, 75}, {0, 50}, {0.7, 25}
    };

    static Shape polygon(double[][] pts, double x, double y, double w, double h) {
        Path2D p = new Path2D.Double();
        for (int i = 0; i < pts.length; i++) {
            double px = x + pts[i][0] / 100 * w, py = y + pts[i][1] / 100 * h;
            if (i == 0) p.moveTo(px, py);
            else p.lineTo(px, py);
        }
        p.closePath();
        return p;
    }

    /** The ticket outline (jagged top and bottom edges) of buttons and scraps, scaled to the given box. */
    public static Shape ticket(double x, double y, double w, double h) {
        return polygon(TICKET, x, y, w, h);
    }

    /** The torn-paper outline of paper panels and cards, scaled to the given box with a few-pixel edge. */
    public static Shape torn(double x, double y, double w, double h) {
        // keep the torn edge a few pixels deep, whatever the size
        double[][] pts = TORN;
        Path2D p = new Path2D.Double();
        for (int i = 0; i < pts.length; i++) {
            double fx = pts[i][0] / 100, fy = pts[i][1] / 100;
            double depthX =
                    Math.min(fx, 1 - fx) < 0.02
                            ? (fx < 0.5 ? fx * 100 * 1.2 : (1 - fx) * 100 * 1.2)
                            : -1;
            double depthY =
                    Math.min(fy, 1 - fy) < 0.03
                            ? (fy < 0.5 ? fy * 100 * 1.6 : (1 - fy) * 100 * 1.6)
                            : -1;
            double px = depthX >= 0 ? (fx < 0.5 ? x + depthX : x + w - depthX) : x + fx * w;
            double py = depthY >= 0 ? (fy < 0.5 ? y + depthY : y + h - depthY) : y + fy * h;
            if (i == 0) p.moveTo(px, py);
            else p.lineTo(px, py);
        }
        p.closePath();
        return p;
    }

    /** Turns on smooth (antialiased) drawing of shapes and text. Call it first in every paint method. */
    public static void quality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    /**
     * @param level a bot level (0–2)
     * @return its display name: Easy, Medium or Hard
     */
    public static String botLevelName(int level) { return level <= 0 ? "Easy" : level == 1 ? "Medium" : "Hard"; }
}
