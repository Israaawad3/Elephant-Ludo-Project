package View;

import Controller.AppController;
import javax.swing.*;
import java.awt.*;

/** Game rules screen (same text as the prototype). */
public class RulesPanel extends JPanel implements MainFrame.Screen, MainFrame.TopAligned {
    static final String RULES =
            "<p>Each player starts with four pieces in the castle. Goal: bring all four pieces to"
                + " the finish before the others. The game ends when all players except one have"
                + " finished.</p>  <h3>Turns</h3><ul><li>The first player is chosen at random;"
                + " turns then pass clockwise.</li><li>A piece leaves the castle to its start"
                + " square (#) only on a 6.</li><li>A 6 gives another roll, even without a legal"
                + " move. A third 6 in a row cancels the roll and passes the turn.</li><li>A piece"
                + " enters the finish only with an exact count.</li></ul>  <h3>On the"
                + " board</h3><ul><li><b>Capture:</b> landing on a single opponent piece on an"
                + " unsafe square sends it back to its castle.</li><li><b>Safe squares:</b> star"
                + " &#9733;, start #, home path and surprise <img src=\"GIFT\" width=\"20\""
                + " height=\"20\">. Question squares are not safe.</li><li><b>Double Block:</b> two"
                + " or more pieces of one player on a square block opponents in both"
                + " directions.</li><li><b>Arrow &#8594;</b> (in its owner's color): the owner's"
                + " piece turns to the next inner track, and finally into its home"
                + " path.</li><li><b>Home path:</b> pieces there move by the regular die only (the"
                + " Boost/UltraBoost result is used on the shared tracks).</li></ul>  <h3>Dice per"
                + " level</h3><table><tr><th>Level</th><th>Dice</th></tr><tr><td>Easy</td><td>Regular"
                + " (1&#8211;6)</td></tr><tr><td>Medium</td><td>Regular + Boost (1&#8211;3): steps"
                + " = regular &#215; (N &#8722; 1)</td></tr><tr><td>Hard</td><td>Regular +"
                + " UltraBoost (1&#8211;6): steps = regular &#215; (N &#8722; 1)</td></tr></table> "
                + " <h3>Question squares (Medium and"
                + " Hard)</h3><table><tr><th>Square</th><th>Correct</th><th>Wrong</th></tr><tr><td><span"
                + " style=\"background:#89A881;color:#291327;font-weight:bold\">&nbsp;E &#183;"
                + " Easy&nbsp;</span></td><td>+1</td><td>&#8722;1</td></tr><tr><td><span"
                + " style=\"background:#E4CB78;color:#291327;font-weight:bold\">&nbsp;M &#183;"
                + " Medium&nbsp;</span></td><td>+2</td><td>&#8722;2</td></tr><tr><td><span"
                + " style=\"background:#C87570;color:#291327;font-weight:bold\">&nbsp;H &#183;"
                + " Hard&nbsp;</span></td><td>+3</td><td>&#8722;3</td></tr></table>  <h3>Surprise"
                + " squares <img src=\"GIFT\" width=\"22\" height=\"22\"></h3><p>Move to finish 10%"
                + " &#183; Move an opponent back 10% &#183; Back to castle 10% &#183; Back 3 steps"
                + " 30% &#183; Lose next turn 30% &#183; Extra UltraBoost roll 10%.</p>  <p"
                + " style=\"color:#5d4058\">Source: Elephant SRS v1.1 and the Ludo project"
                + " description V2. This Java version implements all of these rules.</p>";

    /**
     * The rules text as a read-only HTML pane. Used by this screen and by the "Game rules" card of the pause menu.
     */
    public static JEditorPane rulesPane() {
        String gift = String.valueOf(RulesPanel.class.getResource("/art/gift_small.png"));
        JEditorPane p =
                new JEditorPane(
                        "text/html",
                        "<html><body style='font-family:Arial;font-size:15px;color:#291327'>"
                                + RULES.replace("GIFT", gift)
                                        .replace(
                                                "<table>",
                                                "<table border='0' cellpadding='7' cellspacing='2'"
                                                    + " width='64%'>")
                                        .replace("<th>", "<th align='left' bgcolor='#E3CDA8'>")
                                        .replace("<td>", "<td bgcolor='#FBF3E3'>")
                                        .replace(
                                                "<h3>",
                                                "<h3 style='font-size:17px;margin:10px 0 4px'>")
                                + "</body></html>");
        p.setEditable(false);
        p.setOpaque(false);
        p.setBorder(null);
        return p;
    }

    /** Builds the rules screen; "Back" returns to the screen the rules were opened from. */
    public RulesPanel(AppController app) {
        setOpaque(false);
        setLayout(new BorderLayout(0, 10));
        Widgets.Ticket back = Widgets.back("Back");
        back.addActionListener(e -> app.rulesBack());
        add(
                Widgets.row(10, new Widgets.Scrap("Game rules"), Widgets.glue(), back),
                BorderLayout.NORTH);
        Widgets.Paper paper = new Widgets.Paper();
        paper.setLayout(new BorderLayout());
        paper.add(rulesPane());
        JPanel wrap = new JPanel(new MaxWidth(1000));
        wrap.setOpaque(false);
        wrap.add(paper);
        add(wrap, BorderLayout.CENTER);
    }

    /** keeps the text column at a readable width and centers it; the height follows the wrapped text */
    static class MaxWidth implements LayoutManager {
        private final int max;

        MaxWidth(int max) {
            this.max = max;
        }

        public void addLayoutComponent(String n, Component c) {}

        public void removeLayoutComponent(Component c) {}

        private int heightFor(Component c, int w) {
            c.setSize(w, 20000);
            c.invalidate();
            if (c instanceof Container) {
                ((Container) c).doLayout();
                for (Component x : ((Container) c).getComponents()) x.invalidate();
            }
            return c.getPreferredSize().height;
        }

        @Override
        public Dimension preferredLayoutSize(Container p) {
            return p.getComponentCount() == 0
                    ? new Dimension()
                    : new Dimension(max, heightFor(p.getComponent(0), max));
        }

        @Override
        public Dimension minimumLayoutSize(Container p) {
            return preferredLayoutSize(p);
        }

        @Override
        public void layoutContainer(Container p) {
            if (p.getComponentCount() == 0) return;
            Component c = p.getComponent(0);
            int w = Math.min(max, p.getWidth());
            int h = heightFor(c, w);
            c.setBounds((p.getWidth() - w) / 2, 0, w, h);
            c.validate();
        }
    }
}
