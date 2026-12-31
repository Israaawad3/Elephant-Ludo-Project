package View;

import Controller.AppController;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** Main menu (FR-MNU-01): the LUDO title with the menu buttons under it in the center, the cat on the left and the bird on the right. */
public class HomePanel extends JPanel implements MainFrame.Screen {
    private static final int MENU_WIDTH = 450;
    /** Both sides have the same width, so the menu is exactly in the center of the window. */
    private static final int SIDE_WIDTH = 276;
    private static final int BIRD_WIDTH = 196;

    /** a panel with a fixed size and absolutely placed children, so nothing can be squeezed on small windows */
    private static class Fixed extends JPanel {
        private final Dimension size;

        Fixed(int w, int h) {
            super(null);
            setOpaque(false);
            size = new Dimension(w, h);
        }

        @Override
        public Dimension getPreferredSize() {
            return size;
        }

        @Override
        public Dimension getMinimumSize() {
            return size;
        }
    }

    /** Builds the main menu: New game, Continue saved game (only when a game was saved), Game history and Statistics (side by side), Game rules, Question management, Exit (FR-MNU-01). */
    public HomePanel(AppController app) {
        setOpaque(false);
        setLayout(new GridBagLayout());

        JPanel menu = Widgets.column();
        JLabel intro = Widgets.label(
                "<html><div style='text-align:center;width:" + Theme.css(MENU_WIDTH - 10) + "px'>"
                        + "Educational Ludo for 2–4 players,<br>with software engineering questions.</div></html>",
                Theme.body(20), Theme.PAPER);
        intro.setHorizontalAlignment(SwingConstants.CENTER);
        menu.add(centered(new LudoTitle()));
        menu.add(Box.createVerticalStrut(8));
        menu.add(centered(intro));
        menu.add(Box.createVerticalStrut(16));
        Widgets.Ticket nw =
                new Widgets.Ticket(
                        "New game",
                        Widgets.Ticket.Variant.LIME,
                        Widgets.Ticket.Size.BIG,
                        Icons.Kind.DIE,
                        true);
        Widgets.Ticket hist =
                new Widgets.Ticket(
                        "Game history",
                        Widgets.Ticket.Variant.CREAM,
                        Widgets.Ticket.Size.NORMAL,
                        Icons.Kind.TROPHY,
                        false);
        Widgets.Ticket rules =
                new Widgets.Ticket(
                        "Game rules",
                        Widgets.Ticket.Variant.CREAM,
                        Widgets.Ticket.Size.NORMAL,
                        Icons.Kind.HELP,
                        false);
        Widgets.Ticket admin =
                new Widgets.Ticket(
                        "Question management",
                        Widgets.Ticket.Variant.PINK,
                        Widgets.Ticket.Size.NORMAL,
                        Icons.Kind.LOCK,
                        false);
        Widgets.Ticket exit =
                new Widgets.Ticket(
                        "Exit",
                        Widgets.Ticket.Variant.CREAM,
                        Widgets.Ticket.Size.SMALL,
                        Icons.Kind.EXIT,
                        false);
        Model.SavedGameStore.Saved saved = app.savedGame();                       // save and resume (bonus): shown only when a game was saved
        Widgets.Ticket cont =
                saved == null
                        ? null
                        : new Widgets.Ticket(
                                "Continue saved game",
                                Widgets.Ticket.Variant.CREAM,
                                Widgets.Ticket.Size.NORMAL,
                                Icons.Kind.AGAIN,
                                false);
        if (cont != null) {
            cont.setToolTipText("Saved " + saved.savedAt + " – " + saved.summary);
            cont.addActionListener(e -> app.continueSaved());
        }
        Widgets.Ticket stats =                                                   // bonus: statistics, next to Game history (the menu keeps its height)
                new Widgets.Ticket(
                        "Statistics",
                        Widgets.Ticket.Variant.CREAM,
                        Widgets.Ticket.Size.NORMAL,
                        Icons.Kind.CHART,
                        false);
        stats.setToolTipText("Wins, win rates and game times of every player, from the game history");
        Widgets.Ticket practice =                                                // bonus: practice mode, next to Game rules (the menu keeps its height)
                new Widgets.Ticket(
                        "Practice",
                        Widgets.Ticket.Variant.CREAM,
                        Widgets.Ticket.Size.NORMAL,
                        Icons.Kind.BOOK,
                        false);
        practice.setToolTipText("Answer 10 questions of one level without a game, with the explanation after each answer");
        nw.addActionListener(e -> app.go("setup"));
        hist.addActionListener(e -> app.go("history"));
        stats.addActionListener(e -> app.go("stats"));
        practice.addActionListener(e -> app.go("practice"));
        rules.addActionListener(e -> app.showRules("home"));
        admin.addActionListener(e -> app.go("login"));
        exit.addActionListener(e -> app.exitRequested());
        java.util.List<Widgets.Ticket> buttons = new java.util.ArrayList<>(java.util.List.of(nw, hist, rules, admin, exit));
        if (cont != null) buttons.add(1, cont);
        for (Widgets.Ticket t : buttons) {
            int h = t.getPreferredSize().height;
            JPanel holder = new JPanel(t == hist || t == rules ? new GridLayout(1, 2, 12, 0) : new BorderLayout());
            holder.setOpaque(false);
            holder.add(t);
            if (t == hist) holder.add(stats);
            if (t == rules) holder.add(practice);
            holder.setAlignmentX(0);
            holder.setMaximumSize(new Dimension(MENU_WIDTH, h));
            holder.setPreferredSize(new Dimension(MENU_WIDTH, h));
            menu.add(holder);
            if (t == cont) {                                                        // which game is waiting, under the button
                JLabel info = Widgets.label("Saved " + saved.savedAt + " · " + saved.summary, Theme.body(15), Theme.LIGHT_TEXT);
                info.setBorder(BorderFactory.createEmptyBorder(3, 0, 0, 0));
                menu.add(centered(info));
            }
            if (t != exit) menu.add(Box.createVerticalStrut(cont == null ? 14 : 10));
        }
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(0, 8, 0, 8);
        add(side("cat_die.png", SIDE_WIDTH), gc);
        add(menu, gc);
        add(side("bird_edge.png", BIRD_WIDTH), gc);
    }

    /** One side of the menu: a picture of the given width in the middle of a panel that is {@link #SIDE_WIDTH} wide. */
    private static Fixed side(String image, int width) {
        Widgets.Picture picture = new Widgets.Picture(image, width);
        int h = picture.getPreferredSize().height;
        Fixed side = new Fixed(SIDE_WIDTH, h);
        picture.setBounds((SIDE_WIDTH - width) / 2, 0, width, h);
        side.add(picture);
        return side;
    }

    /** Puts a component in the middle of a full-width row of the menu column. */
    private static JPanel centered(JComponent c) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        row.setOpaque(false);
        row.add(c);
        row.setAlignmentX(0);
        row.setMaximumSize(new Dimension(MENU_WIDTH, row.getPreferredSize().height));
        return row;
    }

    /** "LUDO" in tilted pink cut-out letters (.ludo). */
    static class LudoTitle extends JComponent {
        private static final double SCALE = 0.88;

        LudoTitle() {
            setPreferredSize(new Dimension((int) (420 * SCALE), (int) (176 * SCALE)));
            setMaximumSize(new Dimension((int) (420 * SCALE), (int) (176 * SCALE)));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            g.scale(SCALE, SCALE);
            Font f = Theme.title(170);
            g.setFont(f);
            FontMetrics fm = g.getFontMetrics();
            String s = "LUDO";
            int[] cw = new int[4];
            int total = 0;
            for (int i = 0; i < 4; i++) {
                cw[i] = fm.stringWidth(String.valueOf(s.charAt(i))) + 30;
                total += cw[i] + 2;
            }
            double[] rot = {-7, 4, -3, 6}, dy = {0.05, 0, 0.08, 0};
            int x = (420 - total) / 2;
            for (int i = 0; i < 4; i++) {
                String ch = String.valueOf(s.charAt(i));
                int ch2 = (int) (170 * 0.86);
                Graphics2D gi = (Graphics2D) g.create();
                gi.translate(x + cw[i] / 2.0, ch2 / 2.0 + dy[i] * 170 + 8);
                gi.rotate(Math.toRadians(rot[i]));
                Path2D p = new Path2D.Double();
                p.moveTo(-cw[i] / 2.0 + cw[i] * 0.03, -ch2 / 2.0 + ch2 * 0.04);
                p.lineTo(cw[i] / 2.0 - cw[i] * 0.04, -ch2 / 2.0);
                p.lineTo(cw[i] / 2.0, ch2 / 2.0 - ch2 * 0.06);
                p.lineTo(-cw[i] / 2.0 + cw[i] * 0.06, ch2 / 2.0);
                p.closePath();
                gi.setColor(Theme.PINK);
                gi.fill(p);
                gi.setColor(Theme.BG);
                gi.drawString(ch, -fm.stringWidth(ch) / 2f, ch2 / 2f - 4);
                gi.dispose();
                x += cw[i] + 2;
            }
            g.dispose();
        }
    }
}
