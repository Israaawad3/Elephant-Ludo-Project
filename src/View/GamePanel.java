package View;

import Controller.*;
import Model.*;
import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * Game screen: the board on torn paper, and the side panel (timer, players, dice, roll, message, log, legend).
 * The game can also be played with the keyboard: R rolls, 1–4 moves that piece, Enter continues, P pauses, H shows the rules.
 * <p>
 * Observer pattern – Concrete Observer: the side panel registers with the {@link Game} (the Subject) and
 * updates the player cards, dice, status message and move log when it is notified. The board itself is a
 * separate observer ({@link BoardView}).
 */
public class GamePanel extends JPanel
        implements MainFrame.Screen, MainFrame.FillHeight, MainFrame.Plain, GameObserver {
    private final AppController app;
    private final GameController ctl;
    private final Game game;
    /** The board: the 3D board ({@link BoardView3D}) or the classic flat one ({@link BoardView}), as the player chose. */
    private JComponent board;
    private Widgets.Paper paper;
    private final JPanel cards = Widgets.column();
    private final DieView die1 = new DieView(), die2 = new DieView();
    /** Observer pattern – Concrete Observer that plays the sound effects of this game. */
    private final SoundEffects sounds = new SoundEffects();
    /** The level, and the seconds left in the turn when the turn timer is on (bonus). */
    private final JLabel levelHint;
    private final JLabel die2Label = Widgets.label("", Theme.body(16), new Color(0xE8D2E1)),
            stepsHint = Widgets.label(" ", Theme.body(16), new Color(0xE2C9DA));
    private final JPanel die2Box;
    private final Widgets.Ticket roll =
            new Widgets.Ticket(
                    "Roll dice",
                    Widgets.Ticket.Variant.LIME,
                    Widgets.Ticket.Size.BIG,
                    Icons.Kind.DIE,
                    true);
    private final Widgets.Ticket pass =
            new Widgets.Ticket(
                    "OK – continue", Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.NORMAL);
    private final JTextArea msg = new JTextArea();
    private final JLabel timer = Widgets.label("00:00:00", Theme.bodyBold(20), Theme.INK),
            logList = new JLabel();
    private final Timer clock;
    private JPanel area;
    private java.awt.event.ComponentListener viewportWatcher;
    private JViewport watched;
    /** true after the screen was left: late events from the game-flow thread are ignored */
    private volatile boolean left;

    /**
     * Builds the game screen and starts listening to the game (Observer) and the clock.
     *
     * @param app the application controller (dialogs, navigation)
     * @param ctl the controller of the running game; buttons and piece clicks go to it
     */
    public GamePanel(AppController app, GameController ctl) {
        this.app = app;
        this.ctl = ctl;
        this.game = ctl.game();
        setOpaque(false);
        setLayout(new BorderLayout(22, 0));
        board = newBoard(BoardView3D.chosen());
        // left: board on torn paper (a square that fills the free space) + hint
        paper = new Widgets.Paper(Theme.PAPER, 14);
        paper.setLayout(new BorderLayout());
        to3dButton.setContentAreaFilled(false);
        to3dButton.setBorderPainted(false);
        to3dButton.setFocusPainted(false);
        to3dButton.setRolloverEnabled(true);
        to3dButton.setToolTipText("Show the 3D board");
        to3dButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        to3dButton.addActionListener(e -> switchBoard());
        to3dButton.setVisible(!(board instanceof BoardView3D));
        paper.add(board);
        JLabel hint =
                Widgets.label(
                        "<html><div style='text-align:center'>"
                                + game.difficulty.label
                                + " board: "
                                + game.difficulty.trackInfo()
                                + ". Safe, question and surprise squares were placed at random for"
                                + " this game.</div></html>",
                        Theme.body(15),
                        new Color(0xE2C9DA));
        hint.setHorizontalAlignment(SwingConstants.CENTER);
        hint.setVerticalAlignment(SwingConstants.TOP);
        KeyHints keyHints = new KeyHints();                                      // the keyboard shortcuts, always visible under the board
        area =
                new JPanel(null) {
                    @Override
                    public void doLayout() {
                        // the board always fits the visible window; only the side panel may scroll
                        // on very small windows
                        JViewport vp =
                                (JViewport)
                                        SwingUtilities.getAncestorOfClass(JViewport.class, this);
                        int availH =
                                vp == null
                                        ? getHeight()
                                        : Math.min(getHeight(), vp.getHeight() - 2 * MainFrame.PAD);
                        int keysH = KeyHints.HEIGHT, hintH = 40,
                                size = Math.max(300, Math.min(getWidth() - 10, availH - keysH - hintH - 10));
                        int x = (getWidth() - size) / 2,
                                y = Math.max(0, (availH - size - keysH - hintH - 10) / 2);
                        paper.setBounds(x, y, size, size);
                        if (to3dButton.isVisible()) {                     // classic board: the 3D button under its left corner, the key hints beside it
                            to3dButton.setBounds(x + 4, y + size + 6 + keysH / 2 - 15, 30, 30);
                            keyHints.setBounds(x + 40, y + size + 6, Math.max(0, size - 40), keysH);
                        } else keyHints.setBounds(0, y + size + 6, getWidth(), keysH);
                        hint.setBounds(
                                Math.max(0, x - 40),
                                y + size + 6 + keysH + 4,
                                Math.min(getWidth(), size + 80),
                                hintH);
                    }

                    @Override
                    public Dimension getPreferredSize() {
                        return new Dimension(560, 600);
                    }
                };
        area.setOpaque(false);
        area.add(paper);
        area.add(keyHints);
        area.add(to3dButton);
        area.add(hint);
        add(area, BorderLayout.CENTER);

        // right: side panel
        JPanel side =
                new JPanel() {
                    @Override
                    public Dimension getPreferredSize() {
                        return new Dimension(360, super.getPreferredSize().height);
                    }
                };
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        JComponent pill =
                new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)) {
                    {
                        setOpaque(false);
                    }

                    @Override
                    protected void paintComponent(Graphics g0) {
                        Graphics2D g = (Graphics2D) g0.create();
                        Theme.quality(g);
                        g.setColor(Theme.PAPER);
                        g.fill(Theme.ticket(0, 0, getWidth(), getHeight()));
                        g.dispose();
                    }
                };
        JLabel clockIcon =
                new JLabel() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Icons.draw((Graphics2D) g, Icons.Kind.CLOCK, 0, 1, 22, Theme.INK);
                    }
                };
        clockIcon.setPreferredSize(new Dimension(22, 24));
        pill.add(clockIcon);
        pill.add(timer);
        pill.setBorder(new EmptyBorder(0, 8, 0, 10));
        levelHint = Widgets.hint(game.difficulty.label, true);
        JButton help = circle(Icons.Kind.HELP, "Game rules (H)"),
                pause = circle(Icons.Kind.PAUSE, "Pause (P)");
        help.addActionListener(e -> pauseMenu(true));
        pause.addActionListener(e -> pauseMenu(false));
        side.add(
                Widgets.row(
                        8,
                        pill,
                        levelHint,
                        Widgets.glue(),
                        help,
                        pause));
        side.add(Box.createVerticalStrut(8));
        side.add(cards);
        side.add(Box.createVerticalStrut(2));
        JPanel d1 = dieBox(die1, Widgets.label("Regular", Theme.body(16), new Color(0xE8D2E1)));
        die2Box = dieBox(die2, die2Label);
        JPanel dice = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        dice.setOpaque(false);
        dice.add(d1);
        dice.add(die2Box);
        dice.setAlignmentX(0);
        dice.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        side.add(dice);
        stepsHint.setHorizontalAlignment(SwingConstants.CENTER);
        side.add(Widgets.row(0, Widgets.glue(), stepsHint, Widgets.glue()));
        side.add(Box.createVerticalStrut(6));
        roll.addActionListener(e -> ctl.rollClicked());
        pass.addActionListener(e -> ctl.passClicked());
        roll.setToolTipText("Roll the dice (key R)");
        pass.setToolTipText("No move is possible – continue (key Enter)");
        side.add(full(roll, 62));
        side.add(Box.createVerticalStrut(6));
        side.add(full(pass, 48));
        side.add(Box.createVerticalStrut(6));
        Widgets.Paper msgBox = new Widgets.Paper(Theme.PAPER2, 12);
        msgBox.setLayout(new BorderLayout());
        msg.setFont(Theme.body(16));
        msg.setForeground(Theme.INK);
        msg.setLineWrap(true);
        msg.setWrapStyleWord(true);
        msg.setEditable(false);
        msg.setOpaque(false);
        msg.setFocusable(false);
        msg.setBorder(null);
        msgBox.add(msg);
        msgBox.setAlignmentX(0);
        side.add(msgBox);
        side.add(Box.createVerticalStrut(8));
        logList.setFont(Theme.body(15));
        logList.setForeground(Theme.INK);
        logList.setVerticalAlignment(SwingConstants.TOP);
        JScrollPane logScroll = new JScrollPane(logList);
        logScroll.setBorder(null);
        logScroll.setOpaque(false);
        logScroll.getViewport().setOpaque(false);
        logScroll.setPreferredSize(new Dimension(300, 150));
        side.add(collapsible("Move log", logScroll, false));
        side.add(Box.createVerticalStrut(8));
        side.add(collapsible("Board legend", legend(), false));
        add(side, BorderLayout.EAST);

        installKeys(); // keyboard shortcuts: R, 1–4, Enter, P, H
        game.addObserver(this); // Observer pattern: register with the Subject
        game.addObserver(sounds); // Observer pattern: the sound effects react to the same events
        clock =
                new Timer(
                        1000,
                        e -> {
                            timer.setText(GameController.formatDuration(game.elapsedMillis()));
                            showTurnTimer();
                        });
        clock.start();
        refresh();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        watched = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, this);
        if (watched != null) {
            viewportWatcher =
                    new java.awt.event.ComponentAdapter() {
                        @Override
                        public void componentResized(java.awt.event.ComponentEvent e) {
                            area.revalidate();
                            area.repaint();
                        }
                    };
            watched.addComponentListener(viewportWatcher);
        }
    }

    /** While the turn timer counts, shows the seconds left in a human player's turn instead of the level (red in the last 5 seconds). */
    private void showTurnTimer() {
        int left = game.turnSecondsLeft;
        levelHint.setText(left >= 0 ? left + " s" : game.difficulty.label);   // short, so the clock and the 3 round buttons still fit at 1100 px
        levelHint.setToolTipText(left >= 0 ? "Seconds left in this turn (turn timer)" : null);
        levelHint.setForeground(left >= 0 && left <= 5 ? new Color(0xFF8A80) : new Color(0xE2C9DA));
    }

    @Override
    public void leaving() {
        left = true;
        game.removeObserver(this); // Observer pattern: unregister when the screen is left
        game.removeObserver(sounds);
        clock.stop();
        stopBoard(); // the board unregisters itself too
        if (watched != null && viewportWatcher != null)
            watched.removeComponentListener(viewportWatcher);
    }

    /**
     * Observer pattern – Concrete Observer: updates the side panel. A single step of a moving piece
     * ({@link GameEvent.Type#PIECE_MOVED}) only changes the board, which repaints itself, so the side panel
     * is not rebuilt for every step. Called on the game-flow thread, so the update runs on the Swing thread.
     */
    @Override
    public void update(GameEvent event) {
        if (event.type == GameEvent.Type.PIECE_MOVED) return;
        if (event.type == GameEvent.Type.DICE_ROLLED) SwingUtilities.invokeLater(() -> { die1.roll(); die2.roll(); });   // animation
        SwingUtilities.invokeLater(this::refresh);
    }

    private static JPanel full(JComponent c, int h) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(c);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
        p.setPreferredSize(new Dimension(360, h));
        p.setAlignmentX(0);
        return p;
    }

    private static JPanel dieBox(DieView d, JLabel l) {
        JPanel p = Widgets.column();
        d.setAlignmentX(0.5f);
        l.setAlignmentX(0.5f);
        p.add(d);
        p.add(Box.createVerticalStrut(4));
        p.add(l);
        return p;
    }

    private JButton circle(Icons.Kind k, String tip) { return circle(() -> k, tip); }

    /* ---------- 3D or classic board (bonus) ---------- */

    /** Stops the board that is shown now (its timers and its Observer registration). */
    private void stopBoard() {
        if (board instanceof BoardView3D) ((BoardView3D) board).stop();
        else if (board instanceof BoardView) ((BoardView) board).stop();
    }

    /**
     * The round 3D button of the classic board, under the board's left corner, so it never covers a square (the 3D
     * board has its own 2D button among its view buttons). It looks like the 3D board's buttons; the choice is remembered for the next games. Only the drawing changes.
     */
    private final JButton to3dButton =
            new JButton() {
                @Override
                protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    Theme.quality(g);
                    double d = Math.min(getWidth(), getHeight()) - 3, ox = (getWidth() - d) / 2, oy = (getHeight() - d) / 2;
                    Ellipse2D c = new Ellipse2D.Double(ox, oy, d, d);
                    g.setColor(getModel().isRollover() ? Theme.LIME : Theme.PAPER2);
                    g.fill(c);
                    g.setColor(Theme.INK);
                    g.setStroke(new BasicStroke(2f));
                    g.draw(c);
                    g.setFont(Theme.title(17));
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString("3D", (float) (ox + (d - fm.stringWidth("3D")) / 2), (float) (oy + 1 + (d + fm.getAscent() - fm.getDescent()) / 2));
                    g.dispose();
                }
            };

    /** A new board of the chosen kind; the 3D board also gets a 2D button that switches back to the classic board. */
    private JComponent newBoard(boolean in3d) {
        if (!in3d) return new BoardView(game, ctl);
        BoardView3D b = new BoardView3D(game, ctl);
        b.onClassicBoard(this::switchBoard);
        return b;
    }

    /** Switches between the 3D and the classic board; the game goes on, the old board stops and unregisters. */
    private void switchBoard() {
        if (left) return;
        boolean to3d = !(board instanceof BoardView3D);
        BoardView3D.choose(to3d);
        stopBoard();
        paper.remove(board);
        board = newBoard(to3d);
        paper.add(board);
        to3dButton.setVisible(!to3d);
        paper.revalidate();
        area.revalidate();
        area.repaint();
    }

    /** A round button whose icon is chosen when it is painted. */
    private JButton circle(java.util.function.Supplier<Icons.Kind> k, String tip) {
        JButton b =
                new JButton() {
                    @Override
                    protected void paintComponent(Graphics g0) {
                        Graphics2D g = (Graphics2D) g0.create();
                        Theme.quality(g);
                        g.setColor(Theme.PAPER);
                        g.setStroke(new BasicStroke(2f));
                        double d = Math.min(getWidth(), getHeight()) - 3, ox = (getWidth() - d) / 2, oy = (getHeight() - d) / 2;
                        g.draw(new Ellipse2D.Double(ox, oy, d, d));                   // always a circle, even if the layout gives more width
                        Icons.draw(g, k.get(), ox + d / 2 - 10.5, oy + d / 2 - 10.5, 21, Theme.PAPER);
                        g.dispose();
                    }
                };
        b.setPreferredSize(new Dimension(40, 40));
        b.setMinimumSize(new Dimension(40, 40));
        b.setMaximumSize(new Dimension(40, 40));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setToolTipText(tip);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JComponent collapsible(String title, JComponent content, boolean open) {
        Widgets.Paper p = new Widgets.Paper(Theme.PAPER, 8);
        p.setLayout(new BorderLayout());
        p.setAlignmentX(0);
        JButton head = new JButton(title.toUpperCase());
        head.setIcon(new Arrow(open));
        head.setIconTextGap(8);
        head.setFont(Theme.title(26));
        head.setForeground(Theme.INK);
        head.setContentAreaFilled(false);
        head.setBorderPainted(false);
        head.setFocusPainted(false);
        head.setHorizontalAlignment(SwingConstants.LEFT);
        head.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        content.setVisible(open);
        head.addActionListener(
                e -> {
                    boolean v = !content.isVisible();
                    content.setVisible(v);
                    head.setIcon(new Arrow(v));
                    revalidate();
                    repaint();
                });
        p.add(head, BorderLayout.NORTH);
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    /** disclosure triangle of a collapsible box (▶ / ▼) */
    static class Arrow implements Icon {
        private final boolean open;

        Arrow(boolean open) {
            this.open = open;
        }

        @Override
        public int getIconWidth() {
            return 14;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            g.setColor(Theme.INK);
            Path2D p = new Path2D.Double();
            if (open) {
                p.moveTo(x, y + 3);
                p.lineTo(x + 14, y + 3);
                p.lineTo(x + 7, y + 12);
            } else {
                p.moveTo(x + 2, y);
                p.lineTo(x + 12, y + 7);
                p.lineTo(x + 2, y + 14);
            }
            p.closePath();
            g.fill(p);
            g.dispose();
        }
    }

    private JComponent legend() {
        JPanel g = new JPanel(new GridBagLayout());
        g.setOpaque(false);
        Object[][] items = {
            {"start", "Start square (safe)"},
            {"star", "Safe square"},
            {
                "arrow",
                "Arrow – in its owner's color; leads to the next inner track or the home path"
            },
            {"qe", "Easy question (green ?E)"},
            {"qm", "Medium question (yellow ?M)"},
            {"qh", "Hard question (red ?H)"},
            {"gift", "Surprise square (safe)"},
            {"piece", "Pulsing piece = it can move now; its number is the key that moves it"}
        };
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(2, 0, 2, 8);
        int r = 0;
        for (Object[] it : items) {
            String kind = (String) it[0];
            JComponent key =
                    new JComponent() {
                        @Override
                        protected void paintComponent(Graphics g0) {
                            Graphics2D q = (Graphics2D) g0.create();
                            Theme.quality(q);
                            Rectangle2D rect = new Rectangle2D.Double(0, 0, 29, 25);
                            q.setColor(
                                    kind.equals("start") ? Theme.board(Animal.BIRD) : Color.WHITE);
                            q.fill(rect);
                            q.setColor(new Color(0xBBA9A0));
                            q.draw(rect);
                            q.setFont(Theme.boardFont(15));
                            switch (kind) {
                                case "start":
                                    q.setColor(Color.WHITE);
                                    q.drawString("#", 10, 18);
                                    break;
                                case "star":
                                    q.setColor(new Color(0xC08A00));
                                    q.fill(Icons.star(15, 13, 8, 3.5, 5));
                                    break;
                                case "arrow":
                                    q.setColor(Theme.board(Animal.BIRD));
                                    q.setStroke(new BasicStroke(2.2f));
                                    q.drawLine(8, 13, 21, 13);
                                    q.drawLine(17, 9, 21, 13);
                                    q.drawLine(17, 17, 21, 13);
                                    break;
                                case "qe":
                                    BoardView.questionMark(q, Difficulty.EASY, 15, 13, 29);
                                    break;
                                case "qm":
                                    BoardView.questionMark(q, Difficulty.MEDIUM, 15, 13, 29);
                                    break;
                                case "qh":
                                    BoardView.questionMark(q, Difficulty.HARD, 15, 13, 29);
                                    break;
                                case "gift":
                                    q.drawImage(Theme.image("gift_small.png"), 5, 2, 20, 20, null);
                                    break;
                                default:
                                    q.setColor(Color.WHITE);
                                    q.fillOval(5, 3, 19, 19);
                                    q.setColor(new Color(0x1B2333));
                                    q.setStroke(new BasicStroke(2));
                                    q.drawOval(4, 2, 21, 21);
                                    q.setColor(Theme.board(Animal.BIRD));
                                    q.fillOval(7, 5, 15, 15);
                            }
                            q.dispose();
                        }
                    };
            key.setPreferredSize(new Dimension(30, 26));
            c.gridx = 0;
            c.gridy = r;
            g.add(key, c);
            c.gridx = 1;
            c.weightx = 1;
            g.add(
                    Widgets.label(
                            "<html><div style='width:"
                                    + Theme.css(236)
                                    + "px'>"
                                    + it[1]
                                    + "</div></html>",
                            Theme.body(15),
                            Theme.INK),
                    c);
            c.weightx = 0;
            r++;
        }
        c.gridx = 0;
        c.gridy = r;
        c.gridwidth = 2;
        c.insets = new Insets(8, 0, 2, 8);
        g.add(
                Widgets.label(
                        "<html><div style='width:"
                                + Theme.css(270)
                                + "px'><b>Keyboard:</b> R roll · 1–4 move that piece · Enter OK – continue · P pause · H rules</div></html>",
                        Theme.body(15),
                        Theme.INK),
                c);
        return g;
    }

    /**
     * The keyboard shortcuts as small key caps under the board ("R Roll · 1–4 Move piece · Enter Continue · P Pause ·
     * H Rules"), so a player sees them without opening the legend or the rules. Centered; painted, so it never wraps.
     */
    static final class KeyHints extends JComponent {
        static final int HEIGHT = 24;
        private static final String[][] KEYS = {{"R", "Roll"}, {"1–4", "Move piece"}, {"Enter", "Continue"}, {"P", "Pause"}, {"H", "Rules"}};

        KeyHints() {
            setToolTipText("Keyboard shortcuts – they work during your turn; P and H work any time");
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            Font keyFont = Theme.bodyBold(13), labelFont = Theme.body(14);
            FontMetrics kf = g.getFontMetrics(keyFont), lf = g.getFontMetrics(labelFont);
            int gap = 16, pad = 7, total = 0;
            for (String[] k : KEYS) total += kf.stringWidth(k[0]) + 2 * pad + 5 + lf.stringWidth(k[1]) + gap;
            total -= gap;
            int x = Math.max(0, (getWidth() - total) / 2), capH = 19, capY = (getHeight() - capH) / 2;
            for (String[] k : KEYS) {
                int w = kf.stringWidth(k[0]) + 2 * pad;
                g.setColor(Theme.PAPER2);
                g.fill(new RoundRectangle2D.Double(x, capY, w, capH, 7, 7));
                g.setColor(new Color(0xB49CA9));
                g.draw(new RoundRectangle2D.Double(x + 0.5, capY + 0.5, w - 1, capH - 1, 7, 7));
                g.setColor(Theme.INK);
                g.setFont(keyFont);
                g.drawString(k[0], x + pad, capY + (capH + kf.getAscent() - kf.getDescent()) / 2);
                x += w + 5;
                g.setColor(new Color(0xE2C9DA));
                g.setFont(labelFont);
                g.drawString(k[1], x, capY + (capH + lf.getAscent() - lf.getDescent()) / 2);
                x += lf.stringWidth(k[1]) + gap;
            }
            g.dispose();
        }
    }

    /* ---------- keyboard shortcuts ---------- */

    /** What a key does in the game (see {@link #keyAction}). */
    public enum KeyKind { NONE, ROLL, CONTINUE, MOVE, CHOOSE, PAUSE, RULES }

    /**
     * The result of a key: what to do, and for MOVE / CHOOSE the piece (0–3).
     *
     * @param kind what the key does
     * @param piece the piece index for MOVE and CHOOSE, otherwise −1
     */
    public record KeyAction(KeyKind kind, int piece) {
        static final KeyAction NONE = new KeyAction(KeyKind.NONE, -1);
    }

    /**
     * Decides what a key does in the game, so the keys follow exactly the same rules as the mouse. A key does nothing
     * while a card is open (question, surprise, pause, confirm), after the game is over, or – except P and H – during
     * a bot's turn. R rolls only when the game waits for a roll, Enter continues only when no move is possible, and
     * 1–4 moves only a piece that pulses (or, in the "move an opponent back" surprise, picks one of the offered pieces
     * of the chosen opponent). The State pattern in the controller still decides what really happens.
     *
     * @param keyCode the key ({@code KeyEvent.VK_…})
     * @param g the game
     * @param cardOpen true while a card is shown over the window
     * @return what to do; {@link KeyKind#NONE} if the key does nothing now
     */
    public static KeyAction keyAction(int keyCode, Game g, boolean cardOpen) {
        if (cardOpen || g.phase == Game.Phase.OVER) return KeyAction.NONE;
        if (keyCode == java.awt.event.KeyEvent.VK_P) return new KeyAction(KeyKind.PAUSE, -1);
        if (keyCode == java.awt.event.KeyEvent.VK_H) return new KeyAction(KeyKind.RULES, -1);
        if (g.current().isBot) return KeyAction.NONE;                          // a bot's turn: the player does not act
        if (keyCode == java.awt.event.KeyEvent.VK_R) return g.phase == Game.Phase.ROLL ? new KeyAction(KeyKind.ROLL, -1) : KeyAction.NONE;
        if (keyCode == java.awt.event.KeyEvent.VK_ENTER) return g.phase == Game.Phase.NO_MOVE ? new KeyAction(KeyKind.CONTINUE, -1) : KeyAction.NONE;
        int k = keyCode >= java.awt.event.KeyEvent.VK_1 && keyCode <= java.awt.event.KeyEvent.VK_4 ? keyCode - java.awt.event.KeyEvent.VK_1
              : keyCode >= java.awt.event.KeyEvent.VK_NUMPAD1 && keyCode <= java.awt.event.KeyEvent.VK_NUMPAD4 ? keyCode - java.awt.event.KeyEvent.VK_NUMPAD1 : -1;
        if (k < 0) return KeyAction.NONE;
        if (g.phase == Game.Phase.MOVE && g.moves.containsKey(k)) return new KeyAction(KeyKind.MOVE, k);
        if (g.phase == Game.Phase.CHOOSE && g.chooserPlayer != null && g.chooserPieces.contains(k)) return new KeyAction(KeyKind.CHOOSE, k);
        return KeyAction.NONE;
    }

    /**
     * Turns a pressed key into the key code the game uses, from its key code or the character it types. This makes the
     * shortcuts work on every keyboard: the number row and the numeric keypad give 1–4, and with a Hebrew keyboard layout
     * the R, P and H keys (which type ר, פ and י) still work.
     *
     * @param keyCode the key code of the event ({@code KeyEvent.VK_…})
     * @param ch the character the key types, or {@code KeyEvent.CHAR_UNDEFINED}
     * @return VK_R, VK_P, VK_H, VK_ENTER or VK_1 … VK_4, or 0 for a key the game does not use
     */
    public static int normalizeKey(int keyCode, char ch) {
        if (keyCode >= java.awt.event.KeyEvent.VK_1 && keyCode <= java.awt.event.KeyEvent.VK_4) return keyCode;
        if (keyCode >= java.awt.event.KeyEvent.VK_NUMPAD1 && keyCode <= java.awt.event.KeyEvent.VK_NUMPAD4)
            return java.awt.event.KeyEvent.VK_1 + keyCode - java.awt.event.KeyEvent.VK_NUMPAD1;
        if (ch >= '1' && ch <= '4') return java.awt.event.KeyEvent.VK_1 + ch - '1';
        if (keyCode == java.awt.event.KeyEvent.VK_ENTER) return keyCode;
        if (keyCode == java.awt.event.KeyEvent.VK_R || "rR\u05E8".indexOf(ch) >= 0) return java.awt.event.KeyEvent.VK_R;   // ר
        if (keyCode == java.awt.event.KeyEvent.VK_P || "pP\u05E4".indexOf(ch) >= 0) return java.awt.event.KeyEvent.VK_P;   // פ
        if (keyCode == java.awt.event.KeyEvent.VK_H || "hH\u05D9".indexOf(ch) >= 0) return java.awt.event.KeyEvent.VK_H;   // י
        return 0;
    }

    /** Closes the pause / rules card that is open now (= Resume), or null when none is open. Set by {@link #pauseMenu}. */
    private Runnable closeCard;
    /** Switches the open pause card to the rules, or null when none is open. */
    private Runnable showRulesCard;
    /** true while the open pause card shows the rules */
    private boolean rulesCardOpen;

    /** When the last key was used, so one press that arrives twice (as a key and as a typed character) counts once. */
    private long lastKeyMillis;

    /**
     * Connects the keys to the game screen with key bindings, which work wherever the focus is in the window, also while
     * a card is open. Every key is bound by its key code (R, P, H, Enter, 1–4, numpad 1–4, and the Hebrew ר, פ, י keys),
     * and the digits and Hebrew letters also by the character they type, so the keys work on every keyboard.
     */
    private void installKeys() {
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();
        int[] codes = {
            java.awt.event.KeyEvent.VK_R, java.awt.event.KeyEvent.VK_P, java.awt.event.KeyEvent.VK_H, java.awt.event.KeyEvent.VK_ENTER,
            java.awt.event.KeyEvent.VK_1, java.awt.event.KeyEvent.VK_2, java.awt.event.KeyEvent.VK_3, java.awt.event.KeyEvent.VK_4,
            java.awt.event.KeyEvent.VK_NUMPAD1, java.awt.event.KeyEvent.VK_NUMPAD2, java.awt.event.KeyEvent.VK_NUMPAD3, java.awt.event.KeyEvent.VK_NUMPAD4,
            java.awt.event.KeyEvent.getExtendedKeyCodeForChar('\u05E8'), java.awt.event.KeyEvent.getExtendedKeyCodeForChar('\u05E4'),
            java.awt.event.KeyEvent.getExtendedKeyCodeForChar('\u05D9')
        };
        char[] hebrew = {'\u05E8', '\u05E4', '\u05D9'};
        for (int i = 0; i < codes.length; i++) {
            int key = i >= 12 ? normalizeKey(java.awt.event.KeyEvent.VK_UNDEFINED, hebrew[i - 12]) : normalizeKey(codes[i], java.awt.event.KeyEvent.CHAR_UNDEFINED);
            bind(im, am, KeyStroke.getKeyStroke(codes[i], 0), "ludo.key." + i, key);
        }
        char[] typed = {'1', '2', '3', '4', '\u05E8', '\u05E4', '\u05D9'};
        for (char ch : typed) bind(im, am, KeyStroke.getKeyStroke(ch), "ludo.typed." + (int) ch, normalizeKey(java.awt.event.KeyEvent.VK_UNDEFINED, ch));
    }

    private void bind(InputMap im, ActionMap am, KeyStroke stroke, String name, int key) {
        im.put(stroke, name);
        am.put(name, new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) { onKey(key); }
        });
    }

    /**
     * Handles one key (already turned into the game's key code by {@link #normalizeKey}). While the pause or rules card
     * is open, P closes it (Resume) and H closes the rules or opens them from the pause menu; every other card ignores
     * the keys. Otherwise {@link #keyAction} decides what the key does.
     */
    private void onKey(int key) {
        long now = System.currentTimeMillis();
        if (left || key == 0 || now - lastKeyMillis < 150) return;              // the same press, delivered twice
        boolean cardOpen = Modal.shownCard(app.frame()) != null;
        if (cardOpen) {
            if (closeCard == null) return;                                       // a question, surprise or confirm card: keys do nothing
            lastKeyMillis = now;
            if (key == java.awt.event.KeyEvent.VK_P || (key == java.awt.event.KeyEvent.VK_H && rulesCardOpen)) closeCard.run();
            else if (key == java.awt.event.KeyEvent.VK_H) showRulesCard.run();
            return;
        }
        KeyAction a = keyAction(key, game, false);
        if (a.kind() == KeyKind.NONE) return;
        lastKeyMillis = now;
        switch (a.kind()) {
            case ROLL: ctl.rollClicked(); break;
            case CONTINUE: ctl.passClicked(); break;
            case MOVE: ctl.pieceClicked(game.current(), a.piece()); break;
            case CHOOSE: ctl.pieceClicked(game.chooserPlayer, a.piece()); break;
            case PAUSE: pauseMenu(false); break;
            case RULES: pauseMenu(true); break;
            default: break;
        }
    }

    private void refresh() {
        if (left) return;
        Player cur = game.current();
        cards.removeAll();
        for (int i = 0; i < game.players.size(); i++) {
            cards.add(new PlayerCard(game, game.players.get(i), i == game.turn));
            cards.add(Box.createVerticalStrut(6));
        }
        die1.setValue(game.roll);
        String mult =
                game.rolled
                        ? game.multiplierName
                        : (game.extraUltra ? "UltraBoost" : game.difficulty.multiplierDie);
        die2Box.setVisible(mult != null);
        die2Label.setText(mult == null ? "" : mult);
        die2.setValue(game.boost);
        stepsHint.setText(
                game.rolled && game.boost != null
                        ? "<html>Steps = "
                                + game.roll
                                + " × ("
                                + game.boost
                                + " − 1) = <b>"
                                + game.steps
                                + "</b> · home path: <b>"
                                + game.roll
                                + "</b></html>"
                        : " ");
        roll.setEnabled(game.phase == Game.Phase.ROLL);
        pass.getParent().setVisible(game.phase == Game.Phase.NO_MOVE);
        msg.setText(game.message());
        StringBuilder sb = new StringBuilder("<html><div style='width:" + Theme.css(290) + "px'>");
        java.util.List<String> log = game.log();
        if (log.isEmpty()) sb.append("No moves yet.");
        for (int i = 0; i < Math.min(12, log.size()); i++)
            sb.append("<div style='border-bottom:1px dashed #cdb8c4;padding:2px 0'>")
                    .append(GameDialogs.esc(log.get(i)))
                    .append("</div>");
        logList.setText(sb.append("</div></html>").toString());
        timer.setText(GameController.formatDuration(game.elapsedMillis()));
        cards.revalidate();
        revalidate();
        repaint();
    }

    private void pauseMenu(boolean showRules) {
        if (game.pausedAt == 0) game.pausedAt = System.currentTimeMillis();
        while (true) {
            Modal m = new Modal(app.frame(), showRules ? "Game rules" : "Paused", Theme.PINK, 38);
            m.body.add(
                    Widgets.left(
                            Widgets.label("The timer is stopped.", Theme.body(17), Theme.INK)));
            if (showRules) {
                JScrollPane sp = new JScrollPane(RulesPanel.rulesPane());
                sp.setPreferredSize(new Dimension(560, 330));
                sp.setAlignmentX(0);
                sp.setBorder(
                        BorderFactory.createDashedBorder(new Color(0xB49CA9), 1.5f, 4, 3, false));
                m.body.add(Box.createVerticalStrut(8));
                m.body.add(sp);
            }
            m.body.add(Box.createVerticalStrut(14));
            final int[] choice = {0};
            Widgets.Ticket res =
                    new Widgets.Ticket(
                            "Resume", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.NORMAL);
            Widgets.Ticket rules =
                    new Widgets.Ticket(
                                    "Game rules",
                                    Widgets.Ticket.Variant.CREAM,
                                    Widgets.Ticket.Size.NORMAL)
                            .onPaper();
            Widgets.Ticket home =
                    new Widgets.Ticket(
                            "Main menu",
                            Widgets.Ticket.Variant.PINK,
                            Widgets.Ticket.Size.NORMAL,
                            Icons.Kind.HOME,
                            false);
            Widgets.Ticket save =
                    new Widgets.Ticket(
                                    "Save & leave",
                                    Widgets.Ticket.Variant.CREAM,
                                    Widgets.Ticket.Size.NORMAL)
                            .onPaper();
            save.setToolTipText("Keep this game and continue it later from the main menu");
            save.addActionListener(
                    e -> {
                        choice[0] = 3;
                        m.dispose();
                    });
            res.addActionListener(
                    e -> {
                        choice[0] = 0;
                        m.dispose();
                    });
            rules.addActionListener(
                    e -> {
                        choice[0] = 1;
                        m.dispose();
                    });
            home.addActionListener(
                    e -> {
                        choice[0] = 2;
                        m.dispose();
                    });
            m.onEscape(
                    () -> {
                        choice[0] = 0;
                        m.dispose();
                    }); // Esc = Resume
            m.body.add(
                    showRules
                            ? Widgets.row(10, res, Widgets.glue(), save, home)
                            : Widgets.row(10, res, rules, Widgets.glue(), save, home));
            final boolean rulesNow = showRules;
            closeCard = () -> { choice[0] = 0; m.dispose(); };                    // keyboard: P (and H on the rules) = Resume
            showRulesCard = () -> { choice[0] = 1; m.dispose(); };                // keyboard: H in the pause menu = Game rules
            rulesCardOpen = rulesNow;
            try {
                m.open(620);
            } finally {
                closeCard = null; showRulesCard = null; rulesCardOpen = false;
            }
            if (choice[0] == 1) {
                showRules = true;
                continue;
            }
            if (choice[0] == 3) {                                                     // save and resume (bonus)
                if (app.savedGame() != null
                        && !app.dialogs().confirm("Replace the saved game?", "Only one game can be saved. The game saved before will be replaced.", "Cancel", "Replace", true)) {
                    showRules = false;
                    continue;
                }
                if (ctl.savablePhase() == null) { saveAfterThisMove(); break; }       // a piece is moving: finish the move first
                String problem = app.saveAndLeave();                                  // saves and opens the main menu
                if (problem == null) return;
                app.dialogs().info("Not saved", problem);
                showRules = false;
                continue;
            }
            if (choice[0] == 2) {
                if (app.dialogs()
                        .confirm(
                                "Leave the game?",
                                "This game will not be saved. To keep it, use Save & leave.",
                                "Stay",
                                "Leave",
                                true)) {
                    app.leaveGame();
                    return;
                }
                showRules = false;
                continue;
            }
            break;
        }
        endPause();
    }

    /** Resume: the time of the pause does not count as playing time. */
    private void endPause() {
        if (game.pausedAt == 0) return;
        game.startMillis += System.currentTimeMillis() - game.pausedAt;
        game.pausedAt = 0;
    }

    private Timer saveSoon;
    /**
     * Save &amp; leave in the middle of a move: the move is finished first (with its question or surprise), and as soon as
     * the game waits for the next input it is held and saved. If the move ends the game, nothing is left to save.
     */
    private void saveAfterThisMove() {
        if (saveSoon != null && saveSoon.isRunning()) return;
        app.frame().toast("The game is saved after this move", false);
        saveSoon = new Timer(40, e -> {
            if (left || game.phase == Game.Phase.OVER) { saveSoon.stop(); return; }
            if (Modal.shownCard(app.frame()) != null) return;                         // a question or surprise of this move
            if (ctl.savablePhase() == null) { endPause(); return; }
            if (game.pausedAt == 0) { game.pausedAt = System.currentTimeMillis(); return; }   // hold the game, save in the next tick
            saveSoon.stop();
            String problem = app.saveAndLeave();
            if (problem != null) { app.dialogs().info("Not saved", problem); endPause(); }
        });
        saveSoon.start();
    }
}
