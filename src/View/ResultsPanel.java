package View;

import Controller.AppController;
import Controller.GameController;
import Model.*;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.List;

/** Game over: winner portrait, ranking, facts, and Play again / Home / History. */
public class ResultsPanel extends JPanel implements MainFrame.Screen {
    /**
     * @param app for the Play again / Home / History buttons
     * @param r the finished game: ranking, the saved history record, and the save error if saving failed
     */
    public ResultsPanel(AppController app, GameController.GameResult r) {
        setOpaque(false);
        setLayout(new GridBagLayout());
        List<Player> ranked = r.ranked;
        Player w = ranked.get(0);
        JPanel col = Widgets.column();
        col.add(Widgets.left(new Cutout()));
        col.add(Box.createVerticalStrut(18));
        for (int i = 0; i < ranked.size(); i++) {
            col.add(new RankRow(i + 1, ranked.get(i)));
            col.add(Box.createVerticalStrut(10));
        }
        HistoryRecord h = r.record;
        col.add(
                Widgets.left(
                        Widgets.label(
                                "<html>Game ID <b style='color:#ffffff'>"
                                        + h.gameId
                                        + "</b> &nbsp; Difficulty: <b style='color:#ffffff'>"
                                        + h.difficulty.label
                                        + "</b> &nbsp; Duration: <b style='color:#ffffff'>"
                                        + h.duration
                                        + "</b> &nbsp; "
                                        + h.timestamp
                                        + "</html>",
                                Theme.body(16),
                                new Color(0xEAD6E4))));
        col.add(Box.createVerticalStrut(10));
        Widgets.Note note =
                new Widgets.Note(
                        r.saveError == null
                                ? "Saved to the history file: data/" + DataPaths.HISTORY_FILE
                                : "The result could not be saved: " + GameDialogs.esc(r.saveError),
                        r.saveError == null ? "info" : "err");
        note.width(560);
        note.setAlignmentX(0);
        note.setMaximumSize(new Dimension(640, 70));
        col.add(note);
        col.add(Box.createVerticalStrut(14));
        Widgets.Ticket again =
                new Widgets.Ticket(
                        "Play again",
                        Widgets.Ticket.Variant.LIME,
                        Widgets.Ticket.Size.BIG,
                        Icons.Kind.AGAIN,
                        false);
        Widgets.Ticket home =
                new Widgets.Ticket(
                        "Home",
                        Widgets.Ticket.Variant.PINK,
                        Widgets.Ticket.Size.BIG,
                        Icons.Kind.HOME,
                        false);
        Widgets.Ticket hist =
                new Widgets.Ticket(
                        "History",
                        Widgets.Ticket.Variant.CREAM,
                        Widgets.Ticket.Size.SMALL,
                        Icons.Kind.TROPHY,
                        false);
        again.addActionListener(e -> app.startGame());
        home.addActionListener(e -> app.go("home"));
        hist.addActionListener(e -> app.go("history"));
        col.add(Widgets.row(12, again, home, hist, Widgets.glue()));
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.insets = new Insets(0, 0, 0, 40);
        add(new Portrait(w), gc);
        gc.gridx = 1;
        gc.insets = new Insets(0, 0, 0, 0);
        add(col, gc);
    }

    static class Portrait extends JComponent {
        private final Player w;

        Portrait(Player w) {
            this.w = w;
            setPreferredSize(new Dimension(330, 470));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            java.awt.image.BufferedImage img = Theme.image(Theme.portrait(w.animal));
            int iw = 260,
                    ih = img.getWidth() == 0 ? 300 : img.getHeight() * iw / img.getWidth(),
                    fw = iw + 20,
                    fh = ih + 54;
            g.translate(getWidth() / 2.0, getHeight() / 2.0);
            g.rotate(Math.toRadians(-3));
            g.translate(-fw / 2.0, -fh / 2.0);
            g.setColor(new Color(0x12040E));
            g.fillRect(6, 8, fw, fh);
            g.setColor(Theme.PAPER);
            g.fillRect(0, 0, fw, fh);
            g.drawImage(img, 10, 10, iw, ih, null);
            g.setColor(Theme.INK);
            g.setFont(Theme.title(28));
            String cap = (w.name + " · " + w.animal.displayName()).toUpperCase();
            FontMetrics fm = g.getFontMetrics();
            g.drawString(cap, (fw - fm.stringWidth(cap)) / 2, ih + 42);
            g.dispose();
        }
    }

    static class Cutout extends JComponent {
        Cutout() {
            setPreferredSize(new Dimension(600, 110));
            setMaximumSize(new Dimension(600, 110));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            g.setFont(Theme.title(96));
            FontMetrics fm = g.getFontMetrics();
            String[] words = {"YOU", "DID", "IT!"};
            double[] rot = {-3, 2.5, -3};
            int x = 4;
            for (int i = 0; i < 3; i++) {
                int ww = fm.stringWidth(words[i]) + 22, hh = 92;
                Graphics2D gi = (Graphics2D) g.create();
                gi.translate(x + ww / 2.0, 54);
                gi.rotate(Math.toRadians(rot[i]));
                Path2D p = new Path2D.Double();
                p.moveTo(-ww / 2.0 + ww * .02, -hh / 2.0 + hh * .06);
                p.lineTo(ww / 2.0 - ww * .03, -hh / 2.0);
                p.lineTo(ww / 2.0, hh / 2.0 - hh * .08);
                p.lineTo(-ww / 2.0 + ww * .04, hh / 2.0);
                p.closePath();
                gi.setColor(i % 2 == 0 ? Theme.PAPER : Theme.PINK);
                gi.fill(p);
                gi.setColor(Theme.BG);
                gi.drawString(words[i], -fm.stringWidth(words[i]) / 2f, 34);
                gi.dispose();
                x += ww + 6;
            }
            g.dispose();
        }
    }

    static class RankRow extends JComponent {
        private final int n;
        private final Player p;

        RankRow(int n, Player p) {
            this.n = n;
            this.p = p;
            setPreferredSize(new Dimension(600, 64));
            setMaximumSize(new Dimension(640, 64));
            setAlignmentX(0);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            int h = getHeight();
            g.setColor(Theme.PAPER);
            g.fill(Theme.ticket(0, 0, getWidth(), h));
            Ellipse2D c = new Ellipse2D.Double(16, (h - 46) / 2.0, 46, 46);
            g.setColor(
                    n == 1
                            ? new Color(0xE4CB78)
                            : n == 2
                                    ? new Color(0xD6D6D9)
                                    : n == 3 ? new Color(0xD9A88A) : Color.WHITE);
            g.fill(c);
            g.setColor(Theme.INK);
            g.setStroke(new BasicStroke(2.5f));
            g.draw(c);
            g.setFont(new Font("Arial Black", Font.BOLD, 24));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(String.valueOf(n), 39 - fm.stringWidth(String.valueOf(n)) / 2, h / 2 + 9);
            Widgets.paintBadge(g, p.animal, 74, (h - 44) / 2.0, 44, true);
            g.setColor(Theme.INK);
            g.setFont(Theme.title(32));
            g.drawString(p.name, 130, h / 2 + 11);
            int nameEnd = 130 + g.getFontMetrics().stringWidth(p.name);
            // Plain words (no ★ – that glyph shows as an empty box in Arial on Windows).
            String stats = "Questions " + p.questionsCorrect + "/" + p.questionsAsked
                    + " · Captures " + p.capturesMade;
            g.setFont(Theme.bodyBold(15));
            g.setColor(Theme.INK);
            int right = n == 1 ? getWidth() - 64 : getWidth() - 36; // keep clear of the torn ticket edge
            int sw = g.getFontMetrics().stringWidth(stats);
            if (right - sw < nameEnd + 16) { // long name: shorter form so the texts never overlap
                stats = "Q " + p.questionsCorrect + "/" + p.questionsAsked + " · C " + p.capturesMade;
                sw = g.getFontMetrics().stringWidth(stats);
            }
            int statsX = right - sw;
            g.drawString(stats, statsX, h / 2 + 11);
            if (n == 1)
                Icons.symbol(
                        g,
                        Model.Animal.CAT,
                        getWidth() - 54,
                        (h - 30) / 2.0,
                        30,
                        new Color(0xB8860B));
            g.dispose();
        }
    }
}
