package View;

import Controller.AppController;
import Model.*;
import javax.swing.*;
import java.awt.*;
import java.util.*;

/** Add or edit a question with validation (FR-QM-02, 03, 05). */
public class QuestionFormPanel extends JPanel implements MainFrame.Screen, MainFrame.TopAligned {
    public QuestionFormPanel(AppController app, Integer editingId) {
        setOpaque(false); setLayout(new FlowLayout(FlowLayout.CENTER));
        QuestionBank bank = app.bank(); Question q = editingId == null ? null : bank.byId(editingId);
        JPanel col = Widgets.column(); col.setPreferredSize(new Dimension(780, 860));
        col.add(Widgets.left(new Widgets.Scrap(q == null ? "Add question" : "Edit question #" + q.id)));
        Widgets.Paper paper = new Widgets.Paper(); JPanel f = Widgets.column(); paper.setLayout(new BorderLayout()); paper.add(f); paper.setAlignmentX(0);
        JTextArea text = Widgets.styleField(new JTextArea(3, 40)); text.setLineWrap(true); text.setWrapStyleWord(true);
        ((javax.swing.text.AbstractDocument) text.getDocument()).setDocumentFilter(new Widgets.MaxLen(300));
        JTextField topic = Widgets.textField(QuestionBank.MAX_TOPIC);
        JComboBox<String> level = Widgets.combo(new String[]{"Easy", "Medium", "Hard"});
        JTextField[] opts = new JTextField[4]; JRadioButton[] corr = new JRadioButton[4]; ButtonGroup grp = new ButtonGroup();
        f.add(Widgets.left(Widgets.label("Question text (1–300 characters)", Theme.bodyBold(17), Theme.INK)));
        JScrollPane ts = new JScrollPane(text); ts.setBorder(null); ts.setAlignmentX(0); ts.setPreferredSize(new Dimension(700, 90)); f.add(ts);
        JLabel eText = Widgets.label(" ", Theme.bodyBold(16), Theme.BAD); f.add(Widgets.left(eText)); f.add(Box.createVerticalStrut(6));
        JPanel tl = Widgets.column(); tl.add(Widgets.left(Widgets.label("Topic", Theme.bodyBold(17), Theme.INK))); tl.add(Widgets.left(topic));
        JPanel ll = Widgets.column(); ll.add(Widgets.left(Widgets.label("Level", Theme.bodyBold(17), Theme.INK))); ll.add(Widgets.left(level));
        topic.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46)); level.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        f.add(Widgets.row(16, tl, ll));
        JLabel eLevel = Widgets.label(" ", Theme.bodyBold(16), Theme.BAD); f.add(Widgets.left(eLevel)); f.add(Box.createVerticalStrut(6));
        f.add(Widgets.left(Widgets.label("<html><b>Four answers (1–150 characters each)</b> <span style='color:#5d4058'>– select the correct one</span></html>", Theme.body(17), Theme.INK)));
        f.add(Box.createVerticalStrut(6));
        for (int i = 0; i < 4; i++) {
            corr[i] = Widgets.radio(); grp.add(corr[i]);
            opts[i] = Widgets.textField(150); opts[i].setToolTipText("Answer " + "ABCD".charAt(i)); opts[i].setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            JLabel l = Widgets.label(String.valueOf("ABCD".charAt(i)), Theme.bodyBold(17), Theme.INK);
            f.add(Widgets.row(8, corr[i], l, opts[i])); f.add(Box.createVerticalStrut(8));
        }
        JLabel eOpts = Widgets.label(" ", Theme.bodyBold(16), Theme.BAD); f.add(Widgets.left(eOpts)); f.add(Box.createVerticalStrut(4));
        JTextArea expl = Widgets.styleField(new JTextArea(2, 40)); expl.setLineWrap(true); expl.setWrapStyleWord(true);
        ((javax.swing.text.AbstractDocument) expl.getDocument()).setDocumentFilter(new Widgets.MaxLen(QuestionBank.MAX_EXPLANATION));
        f.add(Widgets.left(Widgets.label("<html><b>Explanation</b> <span style='color:#5d4058'>– optional, shown after the question is answered (up to " + QuestionBank.MAX_EXPLANATION + " characters)</span></html>", Theme.body(17), Theme.INK)));
        JScrollPane es = new JScrollPane(expl); es.setBorder(null); es.setAlignmentX(0); es.setPreferredSize(new Dimension(700, 62)); f.add(es);
        JLabel eExpl = Widgets.label(" ", Theme.bodyBold(16), Theme.BAD); f.add(Widgets.left(eExpl)); f.add(Box.createVerticalStrut(6));
        if (q != null) { text.setText(q.text); topic.setText(q.topic); level.setSelectedItem(q.level.label); for (int i = 0; i < 4; i++) opts[i].setText(q.options[i]); corr[q.correct].setSelected(true); expl.setText(q.explanation); }
        else corr[0].setSelected(true);
        Widgets.Ticket cancel = new Widgets.Ticket("Cancel", Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.NORMAL).onPaper(), save = new Widgets.Ticket("Save", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.NORMAL);
        cancel.addActionListener(e -> app.go("questions"));
        save.addActionListener(e -> {
            String t = text.getText().trim(), tp = topic.getText().trim().isEmpty() ? "General" : topic.getText().trim();
            Difficulty lv = Difficulty.fromCsv(((String) level.getSelectedItem()).toLowerCase());
            String[] o = new String[4]; for (int i = 0; i < 4; i++) o[i] = opts[i].getText().trim();
            int sel = -1; for (int i = 0; i < 4; i++) if (corr[i].isSelected()) sel = i;
            String ex = expl.getText().trim();
            QuestionBank.Problems pr = bank.check(q, lv, t, o, sel, ex);                   // the rules are in the Model (FR-QM-05, FR-QM-06)
            eText.setText(pr.text == null ? " " : pr.text);
            eOpts.setText(pr.answers == null ? " " : pr.answers);
            eLevel.setText(pr.level == null ? " " : pr.level);
            eExpl.setText(pr.explanation == null ? " " : pr.explanation);
            if (!pr.ok()) { app.frame().toast("Not saved – fix the highlighted fields", true); return; }
            try {
                if (q != null) bank.update(q, lv, tp, t, o, sel, ex); else bank.add(lv, tp, t, o, sel, ex);
            } catch (RuntimeException ex2) { app.frame().toast("Not saved – close the question database if it is open in Access", true); return; }
            app.go("questions"); app.frame().toast(q != null ? "Question updated" : "Question added", false);
        });
        f.add(Widgets.row(10, cancel, Widgets.glue(), save));
        col.add(paper); add(col);
    }
}
