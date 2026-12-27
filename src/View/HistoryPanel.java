package View;

import Controller.AppController;
import Model.*;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/**
 * Game history screen (FR-HIS-01…03): the games saved in the course's CSV file, newest first,
 * with a difficulty filter and an Export CSV button. Problems with the file (it cannot be read, or
 * some rows are invalid) are shown as a note above the table; the screen never crashes on them
 * (FR-HIS-02, NFR-10).
 */
public class HistoryPanel extends JPanel implements MainFrame.Screen, MainFrame.TopAligned {
    private static final String ALL = "All";
    private static final String[] COLUMNS = {"Game ID", "Date and time", "Difficulty", "Duration", "1st", "2nd", "3rd", "4th", "Players"};
    private static final int DIFFICULTY_COLUMN = 2;
    private static final int FIRST_PLACE_COLUMN = 4;
    private static final int LAST_PLACE_COLUMN = 7;
    /** Extra width on top of the widest text of a column, so nothing is cut at the edge. */
    private static final int COLUMN_SLACK = 18;
    /** A name column is never narrower than this, so short names still leave room for longer ones. */
    private static final int MIN_NAME_COLUMN = 100;
    private static final int NOTE_WIDTH = 900;
    private static final int ROW_HEIGHT = 46;
    private static final int MAX_TABLE_HEIGHT = 520;

    private final AppController app;
    private final JPanel content = Widgets.column();
    private final JComboBox<String> filter = Widgets.combo(new String[]{ALL, "Easy", "Medium", "Hard"});
    private final JTextField nameSearch = Widgets.textField(15);

    /**
     * Creates the history screen and loads the history file. The last chosen difficulty filter is
     * kept in the controller, so it is still selected when the user comes back.
     *
     * @param app the application controller that owns the history file and the navigation
     */
    public HistoryPanel(AppController app) {
        this.app = app;
        setOpaque(false);
        setLayout(new BorderLayout(0, 10));

        Widgets.Ticket stats = new Widgets.Ticket("Statistics", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.SMALL, Icons.Kind.TROPHY, false);
        stats.addActionListener(e -> app.go("stats"));                          // bonus: statistics of these games
        Widgets.Ticket back = Widgets.back("Main menu");
        back.addActionListener(e -> app.go("home"));
        add(Widgets.row(10, new Widgets.Scrap("Game history"), Widgets.glue(), stats, back), BorderLayout.NORTH);

        Widgets.Paper paper = new Widgets.Paper();
        paper.setLayout(new BorderLayout(0, 10));
        Widgets.Ticket export = new Widgets.Ticket("Export CSV", Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.SMALL).onPaper();
        export.addActionListener(e -> exportCsv());
        filter.setSelectedItem(app.historyFilter());
        filter.addActionListener(e -> {
            app.setHistoryFilter((String) filter.getSelectedItem());
            fill();
        });
        filter.setMaximumSize(new Dimension(170, 44));
        JLabel filterLabel = Widgets.label("Filter by difficulty:", Theme.bodyBold(17), Theme.INK);
        JLabel nameLabel = Widgets.label("Search by name:", Theme.bodyBold(17), Theme.INK);
        nameSearch.setText(app.historyNameFilter());
        nameSearch.setToolTipText("Part of a name – any place, any case");
        Dimension ns = new Dimension(220, filter.getPreferredSize().height);    // same height as the difficulty filter next to it
        nameSearch.setPreferredSize(ns);
        nameSearch.setMaximumSize(ns);
        nameSearch.getDocument().addDocumentListener(new DocumentListener() {
            private void onChange() { app.setHistoryNameFilter(nameSearch.getText().trim()); fill(); }
            public void insertUpdate(DocumentEvent e) { onChange(); }
            public void removeUpdate(DocumentEvent e) { onChange(); }
            public void changedUpdate(DocumentEvent e) { onChange(); }
        });
        paper.add(Widgets.row(10, filterLabel, filter, Box.createHorizontalStrut(16), nameLabel, nameSearch, Widgets.glue(), export), BorderLayout.NORTH);
        paper.add(content, BorderLayout.CENTER);
        add(paper, BorderLayout.CENTER);
        fill();
    }

    /** Reads the file again and shows the notes and the table for the chosen filter. */
    private void fill() {
        content.removeAll();
        HistoryRepository.LoadResult res = app.history().load();
        String level = (String) filter.getSelectedItem();
        String nameFilter = app.historyNameFilter().toLowerCase(java.util.Locale.ROOT);
        List<HistoryRecord> rows = new ArrayList<>();
        for (HistoryRecord h : res.records) {
            if (!level.equals(ALL) && !h.difficulty.label.equals(level)) continue;
            if (!nameFilter.isEmpty()) {
                boolean found = false;
                for (String pl : h.places) if (pl != null && pl.toLowerCase(java.util.Locale.ROOT).contains(nameFilter)) { found = true; break; }
                if (!found) continue;
            }
            rows.add(h);
        }
        Collections.reverse(rows);   // newest first

        if (res.readError != null) addNote(res.readError, "err");
        if (res.invalidRows > 0) {
            boolean many = res.invalidRows > 1;
            addNote(res.invalidRows + " invalid row" + (many ? "s" : "") + " in the history file " + (many ? "were" : "was")
                    + " skipped. The other records are shown below.", "err");
        }
        addNote("History file: <b>data/" + DataPaths.HISTORY_FILE + "</b> – the course template with its 8 columns, unchanged."
                + " Every finished game appends one row.", "note");

        if (rows.isEmpty()) content.add(emptyMessage(res.missing, !res.records.isEmpty()));
        else content.add(table(rows));
        content.revalidate();
        content.repaint();
    }

    /**
     * Adds a note above the table.
     *
     * @param html the text (may contain simple HTML)
     * @param kind the look of the note: "err" for a problem, "note" for information
     */
    private void addNote(String html, String kind) {
        Widgets.Note note = new Widgets.Note(html, kind).width(NOTE_WIDTH);
        note.setAlignmentX(0);
        note.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        content.add(note);
        content.add(Box.createVerticalStrut(10));
    }

    /**
     * @param missing  true if the history file does not exist
     * @param filtered true if there are saved games but the filters hide all of them
     * @return the "No games played yet" message with a New game button (FR-HIS-02),
     *         or a "No games match" message when only the filters are the reason
     */
    private JComponent emptyMessage(boolean missing, boolean filtered) {
        JPanel empty = Widgets.column();
        if (filtered) {   // games exist – say so instead of "No games played yet"
            JLabel title = Widgets.label("NO GAMES MATCH", Theme.title(32), Theme.INK);
            title.setAlignmentX(0.5f);
            JLabel sub = Widgets.label("No saved game matches this difficulty and name. Change or clear the filters.", Theme.body(17), Theme.MUTED);
            sub.setAlignmentX(0.5f);
            Widgets.Ticket clear = new Widgets.Ticket("Clear filters", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.SMALL);
            clear.setAlignmentX(0.5f);
            clear.addActionListener(e -> { nameSearch.setText(""); filter.setSelectedItem(ALL); });
            empty.add(Box.createVerticalStrut(20));
            empty.add(title);
            empty.add(sub);
            empty.add(Box.createVerticalStrut(10));
            empty.add(clear);
            empty.setAlignmentX(0);
            return empty;
        }
        JLabel title = Widgets.label("NO GAMES PLAYED YET", Theme.title(32), Theme.INK);
        title.setAlignmentX(0.5f);
        String why = missing ? "The history file is missing; it will be created when a game ends." : "Finished games will appear here.";
        JLabel sub = Widgets.label(why, Theme.body(17), Theme.MUTED);
        sub.setAlignmentX(0.5f);
        Widgets.Ticket newGame = new Widgets.Ticket("New game", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.SMALL);
        newGame.setAlignmentX(0.5f);
        newGame.addActionListener(e -> app.go("setup"));
        empty.add(Box.createVerticalStrut(20));
        empty.add(title);
        empty.add(sub);
        empty.add(Box.createVerticalStrut(10));
        empty.add(newGame);
        empty.setAlignmentX(0);
        return empty;
    }

    /**
     * @param rows the games to show, newest first
     * @return the history table (FR-HIS-01) inside its scroll pane
     */
    private JScrollPane table(List<HistoryRecord> rows) {
        DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        for (HistoryRecord h : rows) {
            model.addRow(new Object[]{h.gameId, h.timestamp, h.difficulty.letter + " · " + h.difficulty.label, h.duration,
                    dash(h.places[0]), dash(h.places[1]), dash(h.places[2]), dash(h.places[3]), h.playerCount()});
        }
        JTable table = new JTable(model) {
            /** Shows the full text of a cell, for names shortened with "…" on small windows. */
            @Override
            public String getToolTipText(java.awt.event.MouseEvent e) {
                int r = rowAtPoint(e.getPoint());
                int c = columnAtPoint(e.getPoint());
                return r < 0 || c < 0 ? null : String.valueOf(getValueAt(r, c));
            }
        };
        ToolTipManager.sharedInstance().registerComponent(table);
        JScrollPane scroll = Widgets.paperTable(table, ROW_HEIGHT, MAX_TABLE_HEIGHT);
        table.getColumnModel().getColumn(DIFFICULTY_COLUMN).setCellRenderer(new Widgets.LevelPill());
        fitColumns(table);
        return scroll;
    }

    /**
     * Sizes every column to its widest header or cell text, measured with the fonts in use, so
     * that headers such as "Players" and full timestamps are not cut off on small windows or on
     * platforms with wider fonts. Only the name columns grow when the window has spare room.
     *
     * @param table the history table, already set up by {@link Widgets#paperTable}
     */
    private static void fitColumns(JTable table) {
        TableColumnModel columns = table.getColumnModel();
        for (int c = 0; c < columns.getColumnCount(); c++) {
            TableColumn column = columns.getColumn(c);
            int width = textWidth(table.getTableHeader().getDefaultRenderer()
                    .getTableCellRendererComponent(table, column.getHeaderValue(), false, false, -1, c), String.valueOf(column.getHeaderValue()));
            for (int r = 0; r < table.getRowCount(); r++) {
                Component cell = table.prepareRenderer(table.getCellRenderer(r, c), r, c);
                width = Math.max(width, cell.getPreferredSize().width);
            }
            width += COLUMN_SLACK;
            boolean nameColumn = c >= FIRST_PLACE_COLUMN && c <= LAST_PLACE_COLUMN;
            column.setMinWidth(nameColumn ? Math.min(width, MIN_NAME_COLUMN) : width);
            column.setPreferredWidth(nameColumn ? Math.max(width, MIN_NAME_COLUMN) : width);
            if (!nameColumn) column.setMaxWidth(width + 2 * COLUMN_SLACK);
        }
    }

    /**
     * Width of a text in a header label. The header renderer reports a fixed preferred size, so
     * the text is measured with its font and border instead.
     */
    private static int textWidth(Component renderer, String text) {
        JComponent label = (JComponent) renderer;
        Insets in = label.getInsets();
        return label.getFontMetrics(label.getFont()).stringWidth(text) + in.left + in.right;
    }

    /** @return the name, or a dash for a place that was not used (fewer than 4 players) */
    private static String dash(String s) {
        return s == null || s.isBlank() ? "—" : s;
    }

    /** Saves a copy of the history file where the user chooses, and reports the result. */
    private void exportCsv() {
        java.io.File file = Widgets.chooseFile(this, "Export game history", true, "ludo_history.csv", "csv");
        if (file == null) return;
        try {
            app.history().exportTo(file.toPath());
            app.frame().toast("History exported", false);
        } catch (Exception ex) {
            app.frame().toast("Export failed: " + ex.getMessage(), true);
        }
    }
}
