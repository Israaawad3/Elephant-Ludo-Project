package View;

import Controller.AppController;
import Model.*;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/** Game history from the CSV file, newest first, with a difficulty filter (FR-HIS-01…03). */
public class HistoryPanel extends JPanel implements MainFrame.Screen, MainFrame.TopAligned {
    private final AppController app; private final JPanel content = Widgets.column();
    private final JComboBox<String> filter = Widgets.combo(new String[]{"All", "Easy", "Medium", "Hard"});

    public HistoryPanel(AppController app) {
        this.app = app; setOpaque(false); setLayout(new BorderLayout(0, 10));
        Widgets.Ticket back = Widgets.back("Main menu"); back.addActionListener(e -> app.go("home"));
        add(Widgets.row(10, new Widgets.Scrap("Game history"), Widgets.glue(), back), BorderLayout.NORTH);
        Widgets.Paper paper = new Widgets.Paper(); paper.setLayout(new BorderLayout(0, 10));
        Widgets.Ticket export = new Widgets.Ticket("Export CSV", Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.SMALL).onPaper();
        export.addActionListener(e -> exportCsv());
        filter.setSelectedItem(app.historyFilter()); filter.addActionListener(e -> { app.setHistoryFilter((String) filter.getSelectedItem()); fill(); });
        JLabel fl = Widgets.label("Filter by difficulty:", Theme.bodyBold(17), Theme.INK);
        filter.setMaximumSize(new Dimension(170, 44));
        paper.add(Widgets.row(10, fl, filter, Widgets.glue(), export), BorderLayout.NORTH);
        paper.add(content, BorderLayout.CENTER);
        add(paper, BorderLayout.CENTER);
        fill();
    }
    private void fill() {
        content.removeAll();
        HistoryRepository.LoadResult res = app.history().load();
        String f = (String) filter.getSelectedItem();
        List<HistoryRecord> rows = new ArrayList<>();
        for (HistoryRecord h : res.records) if (f.equals("All") || h.difficulty.label.equals(f)) rows.add(h);
        Collections.reverse(rows);
        if (res.readError != null) { Widgets.Note n = new Widgets.Note(res.readError, "err").width(900); n.setAlignmentX(0); n.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60)); content.add(n); content.add(Box.createVerticalStrut(10)); }
        if (res.invalidRows > 0) { Widgets.Note n = new Widgets.Note(res.invalidRows + " invalid row" + (res.invalidRows > 1 ? "s" : "") + " in the history file " + (res.invalidRows > 1 ? "were" : "was") + " skipped. The other records are shown below.", "err").width(900); n.setAlignmentX(0); n.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60)); content.add(n); content.add(Box.createVerticalStrut(10)); }
        Widgets.Note info = new Widgets.Note("History file: <b>data/" + DataPaths.HISTORY_FILE + "</b> – the course template with its 8 columns, unchanged. Every finished game appends one row.", "note").width(900);
        info.setAlignmentX(0); info.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60)); content.add(info); content.add(Box.createVerticalStrut(10));
        if (rows.isEmpty()) {
            JPanel empty = Widgets.column();
            JLabel t = Widgets.label("NO GAMES PLAYED YET", Theme.title(32), Theme.INK); t.setAlignmentX(0.5f);
            JLabel s = Widgets.label(res.missing ? "The history file is missing; it will be created when a game ends." : "Finished games will appear here.", Theme.body(17), Theme.MUTED); s.setAlignmentX(0.5f);
            Widgets.Ticket nw = new Widgets.Ticket("New game", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.SMALL); nw.setAlignmentX(0.5f); nw.addActionListener(e -> app.go("setup"));
            empty.add(Box.createVerticalStrut(20)); empty.add(t); empty.add(s); empty.add(Box.createVerticalStrut(10)); empty.add(nw); empty.setAlignmentX(0);
            content.add(empty);
        } else {
            String[] cols = {"Game ID", "Date and time", "Difficulty", "Duration", "1st", "2nd", "3rd", "4th", "Players"};
            DefaultTableModel m = new DefaultTableModel(cols, 0) { public boolean isCellEditable(int r, int c) { return false; } };
            for (HistoryRecord h : rows) m.addRow(new Object[]{h.gameId, h.timestamp, h.difficulty.letter + " · " + h.difficulty.label, h.duration,
                dash(h.places[0]), dash(h.places[1]), dash(h.places[2]), dash(h.places[3]), h.playerCount()});
            JTable t = new JTable(m); JScrollPane sp = Widgets.paperTable(t, 46, 520);
            t.getColumnModel().getColumn(2).setCellRenderer(new Widgets.LevelPill());
            int[] wd = {110, 200, 150, 110, 130, 130, 130, 130, 90}; for (int i = 0; i < wd.length; i++) t.getColumnModel().getColumn(i).setPreferredWidth(wd[i]);
            content.add(sp);
        }
        content.revalidate(); content.repaint();
    }
    private static String dash(String s) { return s == null || s.isBlank() ? "—" : s; }
    static JTable table(DefaultTableModel m) {
        JTable t = new JTable(m); t.setFont(Theme.body(16)); t.setRowHeight(34); t.setForeground(Theme.INK); t.setBackground(Theme.FIELD);
        t.setGridColor(new Color(0xD9C8BB)); t.setSelectionBackground(new Color(0xF3F9D6)); t.setSelectionForeground(Theme.INK);
        JTableHeader th = t.getTableHeader(); th.setFont(Theme.bodyBold(16)); th.setBackground(new Color(0xE3CDA8)); th.setForeground(Theme.INK); th.setReorderingAllowed(false);
        return t;
    }
    static class LevelRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, s, f, r, c);
            String txt = String.valueOf(v); Color bg = txt.contains("Easy") ? Theme.Q_EASY : txt.contains("Medium") ? Theme.Q_MEDIUM : Theme.Q_HARD;
            l.setBackground(bg); l.setFont(Theme.bodyBold(15)); l.setHorizontalAlignment(CENTER); return l;
        }
    }
    private void exportCsv() {
        JFileChooser fc = new JFileChooser(); fc.setSelectedFile(new java.io.File("ludo_history.csv"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try { app.history().exportTo(fc.getSelectedFile().toPath()); app.frame().toast("History exported", false); }
            catch (Exception ex) { app.frame().toast("Export failed: " + ex.getMessage(), true); }
        }
    }
}
