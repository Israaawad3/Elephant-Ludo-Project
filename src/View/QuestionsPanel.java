package View;

import Controller.AppController;
import Model.*;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/** Question bank management: view, search, filter, add, edit, delete (FR-QM-01…08), change password, log out. */
public class QuestionsPanel extends JPanel implements MainFrame.Screen, MainFrame.FillHeight {
    private final AppController app; private final QuestionBank bank = AppController.get().bank();
    private final JTextField search = Widgets.textField(100);
    private final JComboBox<String> level = Widgets.combo(new String[]{"All levels", "Easy", "Medium", "Hard"});
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"ID", "Question", "Topic", "Level", "Correct answer", "Actions"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
    private final JTable table = new JTable(model);
    private final JLabel counts = Widgets.label("", Theme.body(17), Theme.INK);
    private final List<Question> shown = new ArrayList<>();

    public QuestionsPanel(AppController app) {
        this.app = app; setOpaque(false); setLayout(new BorderLayout(0, 12));
        Widgets.Ticket pass = new Widgets.Ticket("Change password", Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.SMALL, Icons.Kind.LOCK, false);
        Widgets.Ticket logout = new Widgets.Ticket("Log out", Widgets.Ticket.Variant.PINK, Widgets.Ticket.Size.SMALL);
        pass.addActionListener(e -> changePassword()); logout.addActionListener(e -> app.go("home"));
        add(Widgets.row(10, new Widgets.Scrap("Question bank"), Widgets.glue(), Widgets.hint("Logged in as admin", true), pass, logout), BorderLayout.NORTH);
        Widgets.Paper paper = new Widgets.Paper(); paper.setLayout(new BorderLayout(0, 10));
        JPanel top = Widgets.column();
        top.add(Widgets.left(counts)); top.add(Box.createVerticalStrut(10));
        search.setToolTipText("Search question text…"); search.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46)); level.setMaximumSize(new Dimension(170, 44));
        Widgets.Ticket add = new Widgets.Ticket("+ Add question", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.NORMAL);
        add.addActionListener(e -> app.editQuestion(null));
        top.add(Widgets.row(10, Widgets.label("Search:", Theme.bodyBold(17), Theme.INK), search, level, add));
        paper.add(top, BorderLayout.NORTH);
        JScrollPane sp = Widgets.paperTable(table, 56, 400);
        int[] wd = {60, 470, 150, 140, 220, 210}; for (int i = 0; i < wd.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(wd[i]);
        table.getColumnModel().getColumn(0).setMaxWidth(70); table.getColumnModel().getColumn(5).setMinWidth(200); table.getColumnModel().getColumn(5).setMaxWidth(220);
        table.getColumnModel().getColumn(3).setCellRenderer(new Widgets.LevelPill());
        table.getColumnModel().getColumn(5).setCellRenderer(new ActionsRenderer());
        table.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) {
            int r = table.rowAtPoint(e.getPoint()), c = table.columnAtPoint(e.getPoint()); if (r < 0) return;
            Question q = shown.get(table.convertRowIndexToModel(r));
            if (c == 5) { Rectangle cell = table.getCellRect(r, c, false); int x = e.getX() - cell.x;
                if (x >= ActionsRenderer.EDIT_X && x <= ActionsRenderer.EDIT_X + ActionsRenderer.EDIT_W) app.editQuestion(q.id);
                else if (x >= ActionsRenderer.DEL_X && x <= ActionsRenderer.DEL_X + ActionsRenderer.DEL_W) delete(q); }
            else if (e.getClickCount() == 2) app.editQuestion(q.id);
        } });
        table.addMouseMotionListener(new MouseMotionAdapter() { public void mouseMoved(MouseEvent e) {
            table.setCursor(Cursor.getPredefinedCursor(table.columnAtPoint(e.getPoint()) == 5 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR)); } });
        paper.add(sp, BorderLayout.CENTER);
        add(paper, BorderLayout.CENTER);
        Widgets.Ticket home = Widgets.back("Main menu (ends session)"); home.addActionListener(e -> app.go("home"));
        add(Widgets.row(0, home, Widgets.glue()), BorderLayout.SOUTH);
        search.setText(app.qSearch()); level.setSelectedItem(app.qLevel());
        search.getDocument().addDocumentListener(new DocumentListener() { void c() { app.setQFilter(search.getText(), (String) level.getSelectedItem()); fill(); }
            public void insertUpdate(DocumentEvent e) { c(); } public void removeUpdate(DocumentEvent e) { c(); } public void changedUpdate(DocumentEvent e) { c(); } });
        level.addActionListener(e -> { app.setQFilter(search.getText(), (String) level.getSelectedItem()); fill(); });
        fill();
    }
    private void fill() {
        model.setRowCount(0); shown.clear();
        String s = search.getText().toLowerCase(), l = (String) level.getSelectedItem();
        for (Question q : bank.all()) if ((l.equals("All levels") || q.level.label.equals(l)) && (s.isEmpty() || q.text.toLowerCase().contains(s))) {
            shown.add(q); model.addRow(new Object[]{q.id, q.text, q.topic, q.level.letter + " · " + q.level.label, q.options[q.correct], ""}); }
        counts.setText("<html>" + bank.all().size() + " questions: " + bank.count(Difficulty.EASY) + " easy, " + bank.count(Difficulty.MEDIUM) + " medium, " + bank.count(Difficulty.HARD)
            + " hard. A deletion is blocked if fewer than 30 questions in total, or fewer than 5 in a level, would remain." + (shown.isEmpty() ? "<br><i>No questions match your search.</i>" : "") + "</html>");
    }
    private void delete(Question q) {
        String reason = bank.deletionBlockedReason(q);
        if (reason != null) { app.dialogs().info("Deletion blocked", reason); return; }
        if (app.dialogs().confirm("Delete this question?", "\"" + GameDialogs.esc(q.text) + "\"<br><span style='color:#5d4058'>This cannot be undone.</span>", "Cancel", "Delete", true)) {
            bank.delete(q); fill(); app.frame().toast("Question deleted", false); }
    }
    /** Edit and Delete ticket buttons in every row (.ticket.small) */
    static class ActionsRenderer extends Widgets.CellRenderer {
        static final int EDIT_X = 10, EDIT_W = 78, DEL_X = 98, DEL_W = 98;
        private boolean sel;
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) { super.getTableCellRendererComponent(t, "", s, f, r, c); sel = s; setOpaque(false); return this; }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); Theme.quality(g);
            if (sel) { g.setColor(new Color(0xF3F9D6)); g.fillRect(0, 0, getWidth(), getHeight()); }
            int h = 40, y = (getHeight() - h) / 2; g.setFont(Theme.title(22)); FontMetrics fm = g.getFontMetrics();
            g.setColor(new Color(0xE3CDA8)); g.fill(Theme.ticket(EDIT_X, y, EDIT_W, h)); g.setColor(Theme.PINK); g.fill(Theme.ticket(DEL_X, y, DEL_W, h));
            g.setColor(Theme.INK); g.drawString("EDIT", EDIT_X + (EDIT_W - fm.stringWidth("EDIT")) / 2, y + 28); g.drawString("DELETE", DEL_X + (DEL_W - fm.stringWidth("DELETE")) / 2, y + 28);
            g.dispose(); super.paintComponent(g0);
        }
    }
    private void changePassword() {
        Modal m = new Modal(app.frame(), "Change password", Theme.PINK, 38);
        JPasswordField a = pf(), b = pf(), c = pf();
        for (Object[] x : new Object[][]{{"Current password", a}, {"New password", b}, {"Repeat new password", c}}) {
            m.body.add(Widgets.left(Widgets.label((String) x[0], Theme.bodyBold(17), Theme.INK))); m.body.add(Widgets.left((JComponent) x[1])); m.body.add(Box.createVerticalStrut(10)); }
        m.body.add(Widgets.left(Widgets.hint("At least 8 characters, with at least one letter and one digit.", false)));
        JLabel err = Widgets.label(" ", Theme.bodyBold(16), Theme.BAD); m.body.add(Widgets.left(err)); m.body.add(Box.createVerticalStrut(10));
        Widgets.Ticket no = new Widgets.Ticket("Cancel", Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.NORMAL).onPaper(), yes = new Widgets.Ticket("Save password", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.NORMAL);
        no.addActionListener(e -> m.dispose());
        m.onEscape(m::dispose);   // Esc = Cancel
        yes.addActionListener(e -> {
            String p1 = new String(a.getPassword()), p2 = new String(b.getPassword()), p3 = new String(c.getPassword());
            if (!app.admin().checkPassword(p1)) { err.setText("The current password is incorrect."); return; }
            if (!AdminAccount.validNewPassword(p2)) { err.setText("The new password needs at least 8 characters, with a letter and a digit."); return; }
            if (!p2.equals(p3)) { err.setText("The two new passwords do not match."); return; }
            app.admin().setPassword(p2); m.dispose(); app.frame().toast("Password changed", false);
        });
        m.body.add(Widgets.row(10, no, Widgets.glue(), yes)); m.open(560);
    }
    private static JPasswordField pf() { JPasswordField p = Widgets.styleField(new JPasswordField()); p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46)); p.setPreferredSize(new Dimension(480, 46)); return p; }
}
