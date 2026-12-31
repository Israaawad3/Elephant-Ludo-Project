package View;

import Model.Question;
import java.awt.*;
import java.util.List;
import javax.swing.*;

/** Question review (bonus): a card on the game-over screen with the questions of the game, their correct answers and why. */
class QuestionReviewCard {
    private static final int TEXT_WIDTH = 560, MAX_HEIGHT = 360;
    private final Modal card;

    /**
     * @param frame the main window
     * @param questions the questions to show, in this order
     */
    QuestionReviewCard(MainFrame frame, List<Question> questions) {
        card = new Modal(frame, "Questions of this game", Theme.LIME, 40);
        JLabel text = Modal.text(html(questions), Theme.body(16), Theme.INK, TEXT_WIDTH);
        text.setVerticalAlignment(SwingConstants.TOP);
        JScrollPane scroll = new JScrollPane(text, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.setAlignmentX(0);
        Dimension size = new Dimension(TEXT_WIDTH + 40, Math.min(MAX_HEIGHT, text.getPreferredSize().height + 4));
        scroll.setPreferredSize(size);
        scroll.setMaximumSize(size);
        card.body.add(scroll);
        card.body.add(Box.createVerticalStrut(16));
        Widgets.Ticket close = new Widgets.Ticket("Close", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.NORMAL);
        close.addActionListener(e -> card.dispose());
        card.body.add(Widgets.row(10, Widgets.glue(), close));
        card.onEscape(card::dispose);
    }

    /** Opens the card and waits until it is closed. */
    void open() {
        card.open(TEXT_WIDTH + 80);
    }

    /** @return the questions as HTML: number, level, text, correct answer and explanation (if there is one) */
    static String html(List<Question> questions) {
        StringBuilder b = new StringBuilder();
        int n = 0;
        for (Question q : questions) {
            if (n++ > 0) b.append("<br><br>");
            b.append("<b>").append(n).append(". ").append(GameDialogs.esc(q.text)).append("</b> (").append(q.level.label).append(")");
            b.append("<br>Correct answer: <b>").append(GameDialogs.esc(q.options[q.correct])).append("</b>");
            if (!q.explanation.isEmpty()) b.append("<br>Why: ").append(GameDialogs.esc(q.explanation));
        }
        return b.toString();
    }
}
