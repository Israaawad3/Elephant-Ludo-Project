package View;

import Controller.AppController;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** The application window: top bar with breadcrumbs, the decorated background and the current screen (centered). */
public class MainFrame extends JFrame {
    private final AppController app;

    /** Marker for screens placed at the top of the window instead of centered (tables, forms). */
    public interface TopAligned {}

    /** Marker for screens that fill the whole window height (the game, the question bank). */
    public interface FillHeight {}

    /** screens that look better without the background doodles (the game board) */
    public interface Plain {}

    private boolean doodles = true;

    /** A screen can release resources (listeners, timers) when it is left. */
    public interface Screen {
        default void leaving() {}
    }

    static final int MAX_W = 1260, PAD = 22;

    /** Places the screen in the middle of the window (or at the top), at most MAX_W wide. */
    static class StageLayout implements LayoutManager {
        public void addLayoutComponent(String n, Component c) {}

        public void removeLayoutComponent(Component c) {}

        @Override
        public Dimension preferredLayoutSize(Container p) {
            if (p.getComponentCount() == 0) return new Dimension(0, 0);
            Dimension d = p.getComponent(0).getPreferredSize();
            return new Dimension(d.width + 2 * PAD, d.height + 2 * PAD);
        }

        @Override
        public Dimension minimumLayoutSize(Container p) {
            return preferredLayoutSize(p);
        }

        @Override
        public void layoutContainer(Container p) {
            if (p.getComponentCount() == 0) return;
            Component c = p.getComponent(0);
            Dimension pref = c.getPreferredSize();
            int w = Math.min(MAX_W, p.getWidth() - 2 * PAD), availH = p.getHeight() - 2 * PAD;
            int h = c instanceof FillHeight ? Math.max(pref.height, availH) : pref.height;
            int x = (p.getWidth() - w) / 2,
                    y =
                            c instanceof TopAligned || c instanceof FillHeight || h >= availH
                                    ? PAD
                                    : PAD + (availH - h) / 2;
            c.setBounds(x, y, w, h);
        }
    }

    /** screen holder that follows the window width (no horizontal scrolling) */
    static class Holder extends JPanel implements Scrollable {
        Holder() {
            super(new StageLayout());
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return 200;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() >= getPreferredSize().height;
        }
    }

    private final Holder holder = new Holder();
    private final JLabel crumbs = Widgets.label("", Theme.body(16), Theme.LIGHT_TEXT);
    private final JLabel toast =
            new JLabel("", SwingConstants.CENTER) {
                @Override
                protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    Theme.quality(g);
                    g.setColor(getBackground());
                    g.fill(Theme.ticket(0, 0, getWidth(), getHeight()));
                    g.dispose();
                    super.paintComponent(g0);
                }
            };
    private Timer toastTimer;
    private Screen current;
    private final GameDialogs dialogs;

    /**
     * Creates the window, sized to fit the screen (at most 1400×930, at least 1100×700). Closing it asks the
     * controller first, so a running game is never closed without a confirmation.
     */
    public MainFrame(AppController app) {
        super("Ludo – Educational Edition · Group Elephant");
        ThemedScrollBarUI.install();                                       // themed scroll bars everywhere, before any screen is built
        this.app = app;
        this.dialogs = new GameDialogs(this);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(
                new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowClosing(java.awt.event.WindowEvent e) {
                        app.exitRequested();
                    }
                });
        setIconImage(Theme.image("cat_die.png"));
        Sound.installButtonClicks();                                       // a click sound for every button of the program
        JPanel root =
                new JPanel(new BorderLayout()) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        g.setColor(Theme.BG);
                        g.fillRect(0, 0, getWidth(), getHeight());
                        if (doodles) Doodles.paint((Graphics2D) g, getWidth(), getHeight());
                    }
                };
        JLabel mini = Widgets.label("LUDO", Theme.title(30), Theme.PINK);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Widgets.row(12, mini, crumbs), BorderLayout.CENTER);
        top.add(muteButton(), BorderLayout.EAST);                            // sound on / off, in the corner of every screen
        top.setBorder(new EmptyBorder(8, 24, 4, 24));
        root.add(top, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(holder);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(sp, BorderLayout.CENTER);
        setContentPane(root);
        toast.setFont(Theme.bodyBold(17));
        toast.setForeground(Theme.INK);
        toast.setVisible(false);
        toast.setBorder(new EmptyBorder(10, 22, 10, 22));
        getLayeredPane().add(toast, JLayeredPane.POPUP_LAYER);
        Rectangle sb = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int w = Math.min(1400, sb.width - 40), h = Math.min(930, sb.height - 30);
        setMinimumSize(new Dimension(Math.min(1100, w), Math.min(700, h)));
        setSize(w, h);
        setLocationRelativeTo(null);
    }

    /**
     * The sound on / off button in the top-right corner of the window, shown on every screen (also during a
     * game, away from the board and the game buttons). It switches all sounds – game effects and button clicks –
     * and the choice is remembered for the next start ({@link Sound#setMuted}).
     */
    private JButton muteButton() {
        JButton b =
                new JButton() {
                    @Override
                    protected void paintComponent(Graphics g0) {
                        Graphics2D g = (Graphics2D) g0.create();
                        Theme.quality(g);
                        boolean hot = getModel().isRollover();
                        Color c = hot ? Theme.PAPER : Theme.LIGHT_TEXT;
                        double d = Math.min(getWidth(), getHeight()) - 3, ox = (getWidth() - d) / 2, oy = (getHeight() - d) / 2;
                        g.setColor(c);
                        g.setStroke(new BasicStroke(1.6f));
                        g.draw(new java.awt.geom.Ellipse2D.Double(ox, oy, d, d));
                        Icons.draw(g, Sound.isMuted() ? Icons.Kind.MUTE : Icons.Kind.SOUND, ox + d / 2 - 9, oy + d / 2 - 9, 18, c);
                        g.dispose();
                    }
                };
        Dimension size = new Dimension(34, 34);
        b.setPreferredSize(size);
        b.setMinimumSize(size);
        b.setMaximumSize(size);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Runnable tip = () -> b.setToolTipText(Sound.isMuted() ? "Sound off – click to turn it on" : "Sound on – click to mute");
        tip.run();
        b.addActionListener(
                e -> {
                    Sound.setMuted(!Sound.isMuted());
                    tip.run();
                    b.repaint();
                    toast(Sound.isMuted() ? "Sound off" : "Sound on", false);
                });
        return b;
    }

    /** The dialogs (question, surprise, confirm, info) shown as cards inside this window. */
    public GameDialogs dialogs() {
        return dialogs;
    }

    /**
     * Replaces the current screen. The old screen's {@link Screen#leaving()} is called first so it can stop
     * its timers and listeners.
     *
     * @param screen the new screen
     * @param crumb text of the breadcrumb in the top bar, for example "Question management › Question bank"
     */
    public void showScreen(JComponent screen, String crumb) {
        if (current != null) current.leaving();
        current = screen instanceof Screen ? (Screen) screen : null;
        holder.removeAll();
        holder.add(screen);
        crumbs.setText(crumb);
        doodles = !(screen instanceof Plain);
        getContentPane().repaint();
        holder.revalidate();
        holder.repaint();
        SwingUtilities.invokeLater(
                () -> {
                    JScrollPane sp =
                            (JScrollPane)
                                    SwingUtilities.getAncestorOfClass(JScrollPane.class, holder);
                    if (sp != null) sp.getVerticalScrollBar().setValue(0);
                    screen.requestFocusInWindow();
                });
    }

    /** Short message at the bottom of the window (lime; pink for errors). */
    public void toast(String text, boolean error) {
        toast.setText(text);
        toast.setBackground(error ? Theme.PINK : Theme.LIME);
        Dimension d = toast.getPreferredSize();
        JLayeredPane lp = getLayeredPane();
        toast.setBounds(
                (lp.getWidth() - d.width) / 2, lp.getHeight() - d.height - 20, d.width, d.height);
        toast.setVisible(true);
        if (toastTimer != null) toastTimer.stop();
        toastTimer = new Timer(2800, e -> toast.setVisible(false));
        toastTimer.setRepeats(false);
        toastTimer.start();
    }
}
