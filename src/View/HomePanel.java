package View;

import Controller.AppController;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** Main menu (FR-MNU-01): the LUDO title and the cat on the left, the bird and the menu buttons on the right. */
public class HomePanel extends JPanel implements MainFrame.Screen {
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

        Fixed left = new Fixed(436, 550);
        LudoTitle title = new LudoTitle();
        title.setBounds(15, 0, 420, 176);
        Widgets.Picture cat = new Widgets.Picture("cat_die.png", 340);
        cat.setBounds(55, 190, 340, cat.getPreferredSize().height);
        left.add(title);
        left.add(cat);

        JPanel menu = Widgets.column();
        JLabel intro =
                Widgets.label(
                        "<html><div style='width:"
                                + Theme.css(430)
                                + "px'>Educational Ludo for 2–4 players, with software engineering"
                                + " questions.</div></html>",
                        Theme.body(23),
                        Theme.PAPER);
        intro.setAlignmentX(0);
        menu.add(intro);
        menu.add(Box.createVerticalStrut(22));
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
        nw.addActionListener(e -> app.go("setup"));
        hist.addActionListener(e -> app.go("history"));
        stats.addActionListener(e -> app.go("stats"));
        rules.addActionListener(e -> app.showRules("home"));
        admin.addActionListener(e -> app.go("login"));
        exit.addActionListener(e -> app.exitRequested());
        java.util.List<Widgets.Ticket> buttons = new java.util.ArrayList<>(java.util.List.of(nw, hist, rules, admin, exit));
        if (cont != null) buttons.add(1, cont);
        for (Widgets.Ticket t : buttons) {
            int h = t.getPreferredSize().height;
            JPanel holder = new JPanel(t == hist ? new GridLayout(1, 2, 12, 0) : new BorderLayout());
            holder.setOpaque(false);
            holder.add(t);
            if (t == hist) holder.add(stats);
            holder.setAlignmentX(0);
            holder.setMaximumSize(new Dimension(440, h));
            holder.setPreferredSize(new Dimension(440, h));
            menu.add(holder);
            if (t == cont) {                                                        // which game is waiting, under the button
                JLabel info = Widgets.label("Saved " + saved.savedAt + " · " + saved.summary, Theme.body(15), Theme.LIGHT_TEXT);
                info.setAlignmentX(0);
                info.setBorder(BorderFactory.createEmptyBorder(4, 14, 0, 0));
                menu.add(info);
            }
            menu.add(Box.createVerticalStrut(14));
        }
        int menuH = Math.max(410, menu.getPreferredSize().height);
        Fixed right = new Fixed(622, menuH + 20);
        Widgets.Picture bird = new Widgets.Picture("bird_edge.png", 150);
        bird.setBounds(0, 20, 150, bird.getPreferredSize().height);
        menu.setBounds(166, 14, 450, menuH);
        right.add(bird);
        right.add(menu);

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.insets = new Insets(0, 0, 0, 8);
        gc.anchor = GridBagConstraints.CENTER;
        add(left, gc);
        gc.gridx = 1;
        gc.insets = new Insets(0, 0, 0, 0);
        add(right, gc);
    }

    /** "LUDO" in tilted pink cut-out letters (.ludo). */
    static class LudoTitle extends JComponent {
        LudoTitle() {
            setPreferredSize(new Dimension(420, 176));
            setMaximumSize(new Dimension(420, 176));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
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
            int x = (getWidth() - total) / 2;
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
