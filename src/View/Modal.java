package View;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;

/**
 * A modal card shown inside the window (not in a separate OS window): the game is dimmed, the card is centered,
 * a pink scrap title overlaps its top-left corner, and animals can peek in from behind the card.
 * {@link #open(int)} blocks the caller until {@link #dispose()} is called, like a modal dialog.
 */
public class Modal {
    private final MainFrame frame;
    private int minWidth = 560;
    public final Widgets.Paper paper =
            new Widgets.Paper(Theme.PAPER, 30) {
                @Override
                public Dimension getPreferredSize() {
                    Dimension d = super.getPreferredSize();
                    return new Dimension(Math.max(d.width, minWidth), d.height);
                }
            };
    public final JPanel body = Widgets.column();
    private final Widgets.Scrap scrap;
    private final JPanel card = new JPanel(new CardLayout2());
    private final Overlay overlay = new Overlay();
    private final List<Art> arts = new ArrayList<>();
    private Component previousGlass;
    private SecondaryLoop loop;
    private boolean closed, entered, coversCard;
    /** back from another window: the keys must reach the card on top, also if it changed meanwhile (time ran out) */
    private final WindowAdapter onReturn =
            new WindowAdapter() {
                @Override
                public void windowGainedFocus(WindowEvent e) {
                    SwingUtilities.invokeLater(Modal.this::focusCard);
                }
            };

    /** the focus never stays on a button behind the card (it can jump there when the focused answer is locked) */
    private final java.beans.PropertyChangeListener focusGuard =
            e -> {
                Object now = e.getNewValue();
                if (now instanceof Component && SwingUtilities.getWindowAncestor((Component) now) == SwingUtilities.getWindowAncestor(this.overlay))
                    SwingUtilities.invokeLater(this::focusCard);
            };

    /** an animal picture drawn behind the card, positioned relative to the paper */
    private static class Art {
        String image;
        double ax, ay;
        int width;
        int dx, dy;
        double rot;
    }

    /**
     * Prepares a card; add the content to {@link #body}, then call {@link #open(int)}.
     *
     * @param owner the game window (a {@link MainFrame})
     * @param scrapTitle title on the scrap over the top-left corner, or null for no title
     * @param scrapColor color of the scrap
     * @param scrapSize font size of the title
     */
    public Modal(Window owner, String scrapTitle, Color scrapColor, float scrapSize) {
        this.frame = (MainFrame) owner;
        paper.setLayout(new BorderLayout());
        paper.add(body);
        card.setOpaque(false);
        if (scrapTitle != null) {
            scrap = new Widgets.Scrap(scrapTitle, scrapColor, scrapSize);
            card.add(scrap);
        } else scrap = null;
        card.add(paper);
        overlay.add(card);
    }

    /** A card with a pink title in the standard size. */
    public Modal(Window owner, String scrapTitle) {
        this(owner, scrapTitle, Theme.PINK, 44);
    }

    /** Draws a picture behind the card: anchor (ax, ay) is a fraction of the paper, dx/dy shift it, width in px, rotation in degrees. */
    public Modal art(
            String image, double ax, double ay, int width, int dx, int dy, double rotation) {
        Art a = new Art();
        a.image = image;
        a.ax = ax;
        a.ay = ay;
        a.width = width;
        a.dx = dx;
        a.dy = dy;
        a.rot = rotation;
        arts.add(a);
        return this;
    }

    /**
     * Lets the Esc key close this card by running {@code action} – normally the same code as the card's
     * Cancel / OK button, so Esc never does anything a button could not do. Cards that need an answer
     * (a question, choosing an opponent) simply do not call this, so Esc cannot skip them.
     *
     * @param action what Esc does; it should end with {@link #dispose()}
     * @return this card, for chaining
     */
    public Modal onEscape(Runnable action) {
        overlay.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "modal-escape");
        overlay.getActionMap()
                .put(
                        "modal-escape",
                        new AbstractAction() {
                            @Override
                            public void actionPerformed(ActionEvent e) {
                                action.run();
                            }
                        });
        return this;
    }

    /**
     * Lets a key do something on this card, wherever the keyboard focus is in the window. It works only while this card
     * is the one on top, and not together with Ctrl, Alt or Cmd (so Cmd+C is never taken for the letter C).
     *
     * @param stroke the key
     * @param action what it does
     * @return this card, for chaining
     */
    public Modal onKey(KeyStroke stroke, Runnable action) {
        String name = "modal-key-" + stroke;
        overlay.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(stroke, name);
        overlay.getActionMap()
                .put(
                        name,
                        new AbstractAction() {
                            @Override
                            public void actionPerformed(ActionEvent e) {
                                int other = ActionEvent.CTRL_MASK | ActionEvent.ALT_MASK | ActionEvent.META_MASK;
                                if (!closed && (e.getModifiers() & other) == 0) action.run();
                            }
                        });
        return this;
    }

    /**
     * Shows the card and <b>blocks until {@link #dispose()} is called</b> (by one of its buttons), like a modal
     * dialog. The window keeps repainting meanwhile. Must be called on the Swing event thread.
     *
     * @param width minimum card width in pixels
     */
    public void open(int width) {
        minWidth = width;
        if (closed) return;
        JRootPane root = frame.getRootPane();
        previousGlass = root.getGlassPane();
        coversCard = previousGlass instanceof Overlay && previousGlass.isVisible();   // "Exit Ludo?" over an open question
        root.setGlassPane(overlay);
        overlay.setVisible(true);
        overlay.revalidate();
        overlay.repaint();
        SwingUtilities.invokeLater(
                () -> {
                    Component f = firstButton(card);
                    if (f != null) f.requestFocusInWindow();
                });
        if (closed) return;
        frame.addWindowFocusListener(onReturn);
        KeyboardFocusManager focus = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        focus.addPropertyChangeListener("permanentFocusOwner", focusGuard);
        loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        entered = true;
        loop.enter();
    }

    /** Called after the content changed (for example when the answer feedback appears). */
    public void pack() {
        card.revalidate();
        overlay.revalidate();
        overlay.repaint();
    }

    /** Does nothing: the card is always centered. Kept so code written for JDialog still works. */
    public void setLocationRelativeTo(Component c) {
        /* the card is always centered */
    }

    /** Hides the card and lets {@link #open(int)} return. Calling it again has no effect. */
    public void dispose() {
        if (closed) return;
        closed = true;
        frame.removeWindowFocusListener(onReturn);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removePropertyChangeListener("permanentFocusOwner", focusGuard);
        overlay.setVisible(false);
        JRootPane root = frame.getRootPane();
        if (previousGlass != null) {
            root.setGlassPane(previousGlass);
            previousGlass.setVisible(coversCard);                      // the card below comes back, so it can still be answered
            if (coversCard) {
                Component f = firstButton((Container) previousGlass);
                if (f != null) f.requestFocusInWindow();
            }
        }
        if (loop != null && entered) loop.exit();
        frame.repaint();
    }

    /** Gives the focus to the first usable button, unless something on this card already has it. */
    private void focusCard() {
        if (closed || !overlay.isShowing()) return;
        Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (owner != null && owner.isFocusable() && SwingUtilities.isDescendingFrom(owner, overlay)) return;
        Component f = firstButton(card);
        if (f != null) f.requestFocusInWindow();
    }

    private static Component firstButton(Container c) {
        for (Component x : c.getComponents()) {
            if (x instanceof AbstractButton && x.isEnabled() && x.isFocusable() && x.isShowing()) return x;
            if (x instanceof Container) {
                Component r = firstButton((Container) x);
                if (r != null) return r;
            }
        }
        return null;
    }

    /** For automated tests: the card currently shown over the window. */
    public static Container shownCard(MainFrame f) {
        Component g = f.getRootPane().getGlassPane();
        return g instanceof Overlay && g.isVisible() ? (Container) g : null;
    }

    /**
     * A left-aligned text block for a card that wraps at the given width.
     *
     * @param html the text (HTML tags allowed; escape user text first)
     * @param f font
     * @param c color
     * @param width wrap width in CSS pixels (converted with {@link Theme#css})
     */
    public static JLabel text(String html, Font f, Color c, int width) {
        JLabel l =
                new JLabel(
                        "<html><div style='width:"
                                + Theme.css(width)
                                + "px'>"
                                + html
                                + "</div></html>");
        l.setFont(f);
        l.setForeground(c);
        l.setAlignmentX(0);
        return l;
    }

    /** scrap title above the paper, overlapping its top-left corner */
    private class CardLayout2 implements LayoutManager {
        static final int OVERLAP = 14;

        @Override
        public void addLayoutComponent(String n, Component c) {}

        @Override
        public void removeLayoutComponent(Component c) {}

        @Override
        public Dimension preferredLayoutSize(Container p) {
            Dimension pp = paper.getPreferredSize();
            int sh = scrap == null ? 0 : scrap.getPreferredSize().height - OVERLAP,
                    sw = scrap == null ? 0 : scrap.getPreferredSize().width;
            return new Dimension(Math.max(pp.width, sw), pp.height + Math.max(0, sh));
        }

        @Override
        public Dimension minimumLayoutSize(Container p) {
            return preferredLayoutSize(p);
        }

        @Override
        public void layoutContainer(Container p) {
            Dimension pp = paper.getPreferredSize();
            int off = scrap == null ? 0 : Math.max(0, scrap.getPreferredSize().height - OVERLAP);
            paper.setBounds(0, off, p.getWidth(), pp.height);
            if (scrap != null)
                scrap.setBounds(
                        -6, 0, scrap.getPreferredSize().width, scrap.getPreferredSize().height);
        }
    }

    /** dimmed backdrop; swallows mouse input so the game cannot be clicked while a card is open */
    private class Overlay extends JPanel {
        Overlay() {
            super(new GridBagLayout());
            setOpaque(false);
            MouseAdapter swallow = new MouseAdapter() {};
            addMouseListener(swallow);
            addMouseMotionListener(swallow);
            addMouseWheelListener(swallow);
            setFocusCycleRoot(true);
            setBorder(new EmptyBorder(24, 24, 24, 24));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            g.setColor(new Color(12, 2, 10, 185));
            g.fillRect(0, 0, getWidth(), getHeight());
            if (paper.isShowing() && paper.getWidth() > 0) {
                Rectangle pb =
                        SwingUtilities.convertRectangle(paper.getParent(), paper.getBounds(), this);
                for (Art a : arts) {
                    java.awt.image.BufferedImage im = Theme.image(a.image);
                    if (im.getWidth() < 2) continue;
                    double s = a.width / (double) im.getWidth(), h = im.getHeight() * s;
                    double cx = pb.x + pb.width * a.ax + a.dx, cy = pb.y + pb.height * a.ay + a.dy;
                    if (cy - h / 2 < 6) cy = 6 + h / 2;
                    if (cy + h / 2 > getHeight() - 6)
                        cy = getHeight() - 6 - h / 2; // never cut off by the window edge
                    AffineTransform at = new AffineTransform();
                    at.translate(cx, cy);
                    at.rotate(Math.toRadians(a.rot));
                    at.scale(s, s);
                    at.translate(-im.getWidth() / 2.0, -im.getHeight() / 2.0);
                    g.drawImage(im, at, null);
                }
                g.setColor(new Color(0, 0, 0, 120));
                g.fill(Theme.torn(pb.x + 7, pb.y + 10, pb.width, pb.height));
            }
            g.dispose();
        }
    }
}
