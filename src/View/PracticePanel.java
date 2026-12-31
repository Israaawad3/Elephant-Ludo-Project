package View;

import Controller.AppController;
import Model.Difficulty;
import Model.PracticeSession;
import Model.QuestionBank;
import Model.Question;
import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Random;

/**
 * Practice screen (bonus: practice mode): the player chooses a question level and practises up to
 * {@link PracticeSession#LENGTH} questions of it outside a game, with the explanation after each answer.
 * Practice answers do not move pieces and are not counted in the question statistics.
 */
public class PracticePanel extends JPanel implements MainFrame.Screen {
    private final AppController app;
    private final QuestionBank bank;
    private final JPanel levels = Widgets.row(6);
    private final JLabel info = Widgets.label(" ", Theme.body(17), Theme.INK);
    private Difficulty level = Difficulty.EASY;

    /**
     * Creates the practice screen.
     * @param app the application controller that owns the question bank and the navigation
     */
    public PracticePanel(AppController app) {
        this.app = app; this.bank = app.bank();
        setOpaque(false); setLayout(new GridBagLayout());
        JPanel col = Widgets.column();
        col.add(Widgets.left(new Widgets.Scrap("Practice questions")));
        Widgets.Paper paper = new Widgets.Paper() { @Override public Dimension getPreferredSize() { Dimension d = super.getPreferredSize(); return new Dimension(Math.max(d.width, 600), d.height); } };
        JPanel f = Widgets.column(); paper.setLayout(new BorderLayout()); paper.add(f); paper.setAlignmentX(0); paper.setMaximumSize(new Dimension(640, 600));
        f.add(Widgets.left(Widgets.label("<html><div style='width:" + Theme.css(540) + "px'>Answer " + PracticeSession.LENGTH + " questions of one level, without a game. "
                + "After each answer you see the correct answer and why it is right. You can stop at any question.</div></html>", Theme.body(17), Theme.INK)));
        f.add(Box.createVerticalStrut(16));
        f.add(Widgets.left(levels));
        f.add(Box.createVerticalStrut(8));
        f.add(Widgets.left(info));
        f.add(Box.createVerticalStrut(18));
        Widgets.Ticket back = Widgets.back("Main menu"); back.onPaper(); back.addActionListener(e -> app.go("home"));
        Widgets.Ticket start = new Widgets.Ticket("Start practice", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.NORMAL);
        start.addActionListener(e -> play());
        f.add(Widgets.row(10, back, Widgets.glue(), start));
        col.add(paper);
        GridBagConstraints gc = new GridBagConstraints(); gc.gridx = 0; gc.insets = new Insets(0, 0, 0, 40);
        add(new Widgets.Picture("rabbit_sit.png", 230), gc);
        gc.gridx = 1; gc.insets = new Insets(0, 0, 0, 0); add(col, gc);
        showLevels();
    }

    /**
     * Plays rounds: the question cards one after another (each card waits for the answer, like a modal dialog),
     * then the result card – also after Stop practice, with the score so far; Try again starts a new round of the same level. Nothing is saved: practice answers are
     * not counted in the question statistics.
     */
    private void play() {
        boolean again = true;
        while (again) {
            PracticeSession round = new PracticeSession(bank.all(), level, new Random());
            if (round.size() == 0) { app.frame().toast("There are no " + level.label.toLowerCase() + " questions to practise", true); return; }
            while (!round.finished()) app.dialogs().practiceQuestion(round);
            if (round.answered() == 0) return;   // stopped at the first question: there is no score to show
            again = showResult(round);
        }
    }

    /** How many missed questions the result card lists (the rest are counted). */
    private static final int MAX_LISTED = 4;

    /**
     * Shows the result card: the score, a comment, and the questions answered wrongly with their correct answers.
     * @return true if the player chose Try again (a new round of the same level)
     */
    private boolean showResult(PracticeSession round) {
        boolean[] again = {false};
        Modal m = new Modal(app.frame(), round.stopped() ? "Practice stopped" : "Practice finished", Theme.LIME, 40);
        m.body.add(Modal.text("<b>" + round.scoreText() + "</b>", Theme.bodyBold(26), Theme.INK, 520));
        m.body.add(Box.createVerticalStrut(4));
        m.body.add(Modal.text(round.verdict(), Theme.body(18), Theme.INK, 520));
        List<Question> wrong = round.wrong();
        if (!wrong.isEmpty()) {
            StringBuilder sb = new StringBuilder("<b>The correct answers of the questions you missed:</b>");
            for (int i = 0; i < Math.min(MAX_LISTED, wrong.size()); i++) {
                Question q = wrong.get(i);
                sb.append("<br>• ").append(GameDialogs.esc(q.text)).append(" <b>→ ").append(GameDialogs.esc(q.options[q.correct])).append("</b>");
            }
            if (wrong.size() > MAX_LISTED) sb.append("<br>… and ").append(wrong.size() - MAX_LISTED).append(" more");
            m.body.add(Box.createVerticalStrut(14));
            m.body.add(Modal.text(sb.toString(), Theme.body(16), Theme.INK, 520));
        }
        m.body.add(Box.createVerticalStrut(20));
        Widgets.Ticket close = new Widgets.Ticket("Close", Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.NORMAL).onPaper();
        Widgets.Ticket retry = new Widgets.Ticket("Try again", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.NORMAL);
        close.addActionListener(e -> m.dispose());
        retry.addActionListener(e -> { again[0] = true; m.dispose(); });
        m.body.add(Widgets.row(10, close, Widgets.glue(), retry));
        m.onEscape(m::dispose);   // Esc = Close
        m.open(600);
        return again[0];
    }

    /** Shows the three level buttons (the chosen one pressed) and how many questions the chosen level has. */
    private void showLevels() {
        levels.removeAll();
        levels.add(Widgets.label("Level:", Theme.bodyBold(17), Theme.INK));
        for (Difficulty d : Difficulty.values()) {
            Widgets.Ticket b = new Widgets.Ticket(d.label, Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.SMALL).onPaper();
            b.setPressedState(level == d);
            b.setToolTipText(bank.count(d) + " " + d.label.toLowerCase() + " questions in the question bank");
            b.addActionListener(e -> { level = d; showLevels(); });
            levels.add(Box.createHorizontalStrut(4)); levels.add(b);
        }
        int n = bank.count(level);
        info.setText(n + " " + level.label.toLowerCase() + " questions in the bank – a round asks " + Math.min(n, PracticeSession.LENGTH) + " of them, each once.");
        levels.revalidate(); levels.repaint();
    }
}
