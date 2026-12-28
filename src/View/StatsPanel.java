package View;

import Controller.AppController;
import Model.*;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.List;

/**
 * Statistics screen (bonus): facts about the saved games and a leaderboard of the players, computed by
 * {@link HistoryStats} from the history CSV file. It only reads the file. The difficulty filter is shared with
 * the history screen. Problems with the file are shown as notes, like on the history screen (NFR-10).
 */
public class StatsPanel extends JPanel implements MainFrame.Screen, MainFrame.TopAligned {
    private static final String ALL = "All";
    private static final String[] COLUMNS = {"#", "Player", "Games", "Wins", "Win rate", "Avg. place", "Hardest win", "Fastest win"};
    private static final Class<?>[] TYPES = {Integer.class, String.class, Integer.class, Integer.class, Integer.class, Double.class, Difficulty.class, Integer.class};
    private static final int[] WIDTHS = {60, 220, 90, 80, 110, 120, 160, 140};
    private static final int RANK = 0, PLACE = 5, HARDEST = 6, FASTEST = 7;
    private static final int ROW_HEIGHT = 46, MAX_TABLE_HEIGHT = 420, NOTE_WIDTH = 900;

    private final AppController app;
    private final JPanel content = Widgets.column();
    private final JComboBox<String> filter = Widgets.combo(new String[]{ALL, "Easy", "Medium", "Hard"});

    /**
     * Creates the statistics screen and reads the history file.
     *
     * @param app the application controller that owns the history file and the navigation
     */
    public StatsPanel(AppController app) {
        this.app = app;
        setOpaque(false);
        setLayout(new BorderLayout(0, 10));

        Widgets.Ticket history = new Widgets.Ticket("Game history", Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.SMALL, Icons.Kind.TROPHY, false);
        history.addActionListener(e -> app.go("history"));
        Widgets.Ticket back = Widgets.back("Main menu");
        back.addActionListener(e -> app.go("home"));
        add(Widgets.row(10, new Widgets.Scrap("Statistics"), Widgets.glue(), history, back), BorderLayout.NORTH);

        Widgets.Paper paper = new Widgets.Paper();
        paper.setLayout(new BorderLayout(0, 14));
        filter.setSelectedItem(app.historyFilter());
        filter.addActionListener(e -> { app.setHistoryFilter((String) filter.getSelectedItem()); fill(); });
        filter.setMaximumSize(new Dimension(170, 44));
        JLabel filterLabel = Widgets.label("Difficulty:", Theme.bodyBold(17), Theme.INK);
        JLabel hint = Widgets.label("From the history file · click a column title to sort", Theme.body(15), Theme.MUTED);
        paper.add(Widgets.row(10, filterLabel, filter, Widgets.glue(), hint), BorderLayout.NORTH);
        paper.add(content, BorderLayout.CENTER);
        add(paper, BorderLayout.CENTER);
        fill();
    }

    /** @return the chosen level, or null for all levels */
    private Difficulty level() {
        String s = (String) filter.getSelectedItem();
        for (Difficulty d : Difficulty.values()) if (d.label.equals(s)) return d;
        return null;
    }

    /** Reads the file again and shows the notes, the facts and the leaderboard for the chosen level. */
    private void fill() {
        content.removeAll();
        HistoryRepository.LoadResult res = app.history().load();
        HistoryStats stats = HistoryStats.of(res.records, level());
        if (res.readError != null) addNote(res.readError, "err");
        if (res.invalidRows > 0) {
            boolean many = res.invalidRows > 1;
            addNote(res.invalidRows + " invalid row" + (many ? "s" : "") + " in the history file " + (many ? "were" : "was")
                + " skipped and not counted.", "err");
        }
        if (stats.games() == 0) {
            content.add(emptyMessage(!res.records.isEmpty()));
        } else {
            content.add(Widgets.left(facts(stats)));
            content.add(Box.createVerticalStrut(18));
            content.add(Widgets.left(Widgets.label("LEADERBOARD", Theme.title(30), Theme.INK)));
            content.add(Box.createVerticalStrut(4));
            content.add(table(stats.players()));
        }
        content.revalidate();
        content.repaint();
    }

    /** Adds a note above the statistics ("err" for a problem with the file). */
    private void addNote(String html, String kind) {
        Widgets.Note note = new Widgets.Note(html, kind).width(NOTE_WIDTH);
        note.setAlignmentX(0);
        note.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        content.add(note);
        content.add(Box.createVerticalStrut(10));
    }

    /** @return the row of fact cards: games per level, average, longest and shortest game */
    private JPanel facts(HistoryStats s) {
        HistoryRecord lo = s.longest(), sh = s.shortest();
        return Widgets.row(14,
            new LevelBars(s),
            new Fact("Average game", s.averageDuration(), "over " + s.games() + (s.games() == 1 ? " game" : " games")),
            new Fact("Longest game", lo.duration, "Game " + lo.gameId + " · " + lo.difficulty.label),
            new Fact("Shortest game", sh.duration, "Game " + sh.gameId + " · " + sh.difficulty.label));
    }

    /**
     * @param filtered true if there are saved games, but none on the chosen level
     * @return the message shown instead of the statistics, with a button that helps
     */
    private JComponent emptyMessage(boolean filtered) {
        JPanel empty = Widgets.column();
        JLabel title = Widgets.label(filtered ? "NO GAMES ON THIS LEVEL" : "NO GAMES PLAYED YET", Theme.title(32), Theme.INK);
        JLabel sub = Widgets.label(filtered ? "No saved game was played on " + filter.getSelectedItem() + "." : "Statistics appear here after the first finished game.",
            Theme.body(17), Theme.MUTED);
        Widgets.Ticket action = new Widgets.Ticket(filtered ? "Show all levels" : "New game", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.SMALL);
        action.addActionListener(e -> { if (filtered) filter.setSelectedItem(ALL); else app.go("setup"); });
        for (JComponent c : new JComponent[]{title, sub, action}) c.setAlignmentX(0.5f);
        empty.add(Box.createVerticalStrut(20));
        empty.add(title);
        empty.add(sub);
        empty.add(Box.createVerticalStrut(10));
        empty.add(action);
        empty.setAlignmentX(0);
        return empty;
    }

    /**
     * @param players the players in leaderboard order
     * @return the sortable leaderboard table inside its scroll pane
     */
    private JScrollPane table(List<HistoryStats.PlayerStats> players) {
        DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
            @Override public Class<?> getColumnClass(int c) { return TYPES[c]; }
        };
        int rank = 0;
        for (HistoryStats.PlayerStats p : players) {
            model.addRow(new Object[]{++rank, p.name, p.games(), p.wins(), p.winRatePercent(), p.averagePlace(), p.hardestWin(),
                p.fastestWinSeconds() < 0 ? null : p.fastestWinSeconds()});
        }
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        JScrollPane scroll = Widgets.paperTable(table, ROW_HEIGHT, MAX_TABLE_HEIGHT);
        TableColumnModel cols = table.getColumnModel();
        for (int c = 0; c < WIDTHS.length; c++) cols.getColumn(c).setPreferredWidth(WIDTHS[c]);
        cols.getColumn(RANK).setCellRenderer(new RankCell());
        cols.getColumn(2).setCellRenderer(text(String::valueOf));                 // numbers in the paper look, not Swing's number cells
        cols.getColumn(3).setCellRenderer(text(String::valueOf));
        cols.getColumn(4).setCellRenderer(text(v -> v + " %"));
        cols.getColumn(PLACE).setCellRenderer(text(v -> String.format(java.util.Locale.ROOT, "%.2f", (Double) v)));
        cols.getColumn(FASTEST).setCellRenderer(text(v -> HistoryStats.format((Integer) v)));
        cols.getColumn(HARDEST).setCellRenderer(new HardestCell());
        TableCellRenderer header = table.getTableHeader().getDefaultRenderer();
        table.getTableHeader().setDefaultRenderer((t, v, s, f, r, c) -> {          // the paper header, with an arrow on the sorted column
            Component comp = header.getTableCellRendererComponent(t, v, s, f, r, c);
            List<? extends RowSorter.SortKey> keys = t.getRowSorter().getSortKeys();
            if (comp instanceof JLabel && !keys.isEmpty() && keys.get(0).getColumn() == t.convertColumnIndexToModel(c)) {
                ((JLabel) comp).setText(v + (keys.get(0).getSortOrder() == SortOrder.ASCENDING ? " ▲" : " ▼"));
            }
            return comp;
        });
        table.getTableHeader().setToolTipText("Click a column title to sort");
        return scroll;
    }

    /** @return a table cell that shows a value as text made by {@code f}, and a dash for an empty value */
    private static TableCellRenderer text(java.util.function.Function<Object, String> f) {
        Widgets.CellRenderer base = new Widgets.CellRenderer();
        return (t, v, s, foc, r, c) -> base.getTableCellRendererComponent(t, v == null ? "—" : f.apply(v), s, foc, r, c);
    }

    /** The hardest level won, as the level pill of the history screen, or a dash if the player never won. */
    private static final class HardestCell implements TableCellRenderer {
        private final Widgets.LevelPill pill = new Widgets.LevelPill();
        private final Widgets.CellRenderer plain = new Widgets.CellRenderer();
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            return v instanceof Difficulty ? pill.getTableCellRendererComponent(t, ((Difficulty) v).label, s, f, r, c)
                                           : plain.getTableCellRendererComponent(t, "—", s, f, r, c);
        }
    }

    /** The leaderboard place in a circle: gold, silver and bronze for the first three, as on the game-over screen. */
    private static final class RankCell extends Widgets.CellRenderer {
        private int rank;
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, "", s, f, r, c);
            rank = (Integer) v;
            setToolTipText("Place " + rank + " on the leaderboard");
            return this;
        }
        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            int d = 32, x = 12, y = (getHeight() - d) / 2;
            Ellipse2D circle = new Ellipse2D.Double(x, y, d, d);
            g.setColor(rank == 1 ? new Color(0xE4CB78) : rank == 2 ? new Color(0xD6D6D9) : rank == 3 ? new Color(0xD9A88A) : Theme.PAPER2);
            g.fill(circle);
            g.setColor(Theme.INK);
            g.setStroke(new BasicStroke(1.8f));
            g.draw(circle);
            g.setFont(Theme.bodyBold(16));
            FontMetrics fm = g.getFontMetrics();
            String n = String.valueOf(rank);
            g.drawString(n, x + (d - fm.stringWidth(n)) / 2f, y + d / 2f + fm.getAscent() / 2f - 2);
            g.dispose();
        }
    }

    /** A card on the paper: a small caption, a big value and a line under it. */
    private static class Card extends JComponent {
        static final int H = 104;
        Card(int w) {
            setPreferredSize(new Dimension(w, H));
            setMinimumSize(new Dimension(w, H));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, H));     // the cards share the whole width, like the table under them
        }
        /** Paints the card background and the caption; returns the graphics for the content. */
        Graphics2D frame(Graphics g0, String caption) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            RoundRectangle2D r = new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
            g.setColor(Theme.PAPER2);
            g.fill(r);
            g.setColor(Theme.INK);
            g.setStroke(new BasicStroke(1.8f));
            g.draw(r);
            g.setFont(Theme.bodyBold(14));
            g.setColor(Theme.MUTED);
            g.drawString(caption.toUpperCase(), 14, 24);
            return g;
        }
    }

    /** A fact card: "AVERAGE GAME · 00:24:10 · over 12 games". */
    private static final class Fact extends Card {
        private final String caption, value, sub;
        Fact(String caption, String value, String sub) {
            super(190);
            this.caption = caption; this.value = value; this.sub = sub;
            setToolTipText(caption + ": " + value + " (" + sub + ")");
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = frame(g0, caption);
            g.setColor(Theme.INK);
            g.setFont(Theme.title(38));
            g.drawString(value, 14, 64);
            g.setFont(Theme.body(14));
            g.setColor(Theme.MUTED);
            g.drawString(sub, 14, 88);
            g.dispose();
        }
    }

    /** "GAMES PLAYED · 12" with one bar per level, in the level colors. */
    private static final class LevelBars extends Card {
        private final HistoryStats s;
        LevelBars(HistoryStats s) {
            super(320);
            this.s = s;
            setToolTipText("Easy " + s.gamesOn(Difficulty.EASY) + " · Medium " + s.gamesOn(Difficulty.MEDIUM) + " · Hard " + s.gamesOn(Difficulty.HARD));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = frame(g0, "Games played · " + s.games());
            int max = 1;
            for (Difficulty d : Difficulty.values()) max = Math.max(max, s.gamesOn(d));
            g.setFont(Theme.bodyBold(14));
            FontMetrics fm = g.getFontMetrics();
            int y = 36, labelW = fm.stringWidth("Medium") + 10, barX = 14 + labelW, barMax = getWidth() - barX - 50;
            for (Difficulty d : Difficulty.values()) {
                int n = s.gamesOn(d);
                g.setColor(Theme.INK);
                g.drawString(d.label, 14, y + 15);
                RoundRectangle2D bar = new RoundRectangle2D.Double(barX, y + 2, Math.max(6, barMax * n / (double) max), 16, 8, 8);
                g.setColor(Theme.level(d));
                g.fill(bar);
                g.setColor(Theme.INK);
                g.setStroke(new BasicStroke(1.2f));
                g.draw(bar);
                g.drawString(String.valueOf(n), (int) (barX + bar.getWidth() + 8), y + 15);
                y += 21;
            }
            g.dispose();
        }
    }
}
