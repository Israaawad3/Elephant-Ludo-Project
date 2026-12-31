package View;

import Controller.AppController;
import javax.swing.*;
import java.awt.*;

/** Game rules screen: the whole game flow, from setup to the results (also shown by ? in the pause menu). */
public class RulesPanel extends JPanel implements MainFrame.Screen, MainFrame.TopAligned {
    static final String RULES =
            "<p><b>Goal:</b> each player has four pieces in a castle. Bring all four to the finish in the middle of the board before the others. The game ends when all players except one have finished; the order in which they finish is the ranking.</p>"
            + ""
            + "<h3>1. Before the game</h3><ul>"
            + "<li>Choose 2&#8211;4 players. Each one needs a name (1&#8211;15 characters, no commas, all names different) and a different animal: Cat (red), Bird (green), Rabbit (yellow) or Frog (blue).</li>"
            + "<li>Each player is <b>Human</b> or <b>Bot</b> (at least one Human). A bot has a level: <b>E</b> (Easy, random moves), <b>M</b> (Medium) or <b>H</b> (Hard, the strongest).</li>"
            + "<li>Choose the difficulty (Easy, Medium or Hard) and, if you like, a turn timer and a question timer (both Off by default).</li></ul>"
            + ""
            + "<h3>2. The boards</h3><table><tr><th>Level</th><th>Board</th><th>Dice</th><th>Special squares</th></tr>"
            + "<tr><td>Easy</td><td>15&#215;15, the classic 52-square track</td><td>Regular (1&#8211;6)</td><td>4 start #, 4 arrows, 4 safe &#9733;</td></tr>"
            + "<tr><td>Medium</td><td>17&#215;17, + a 64-square outer track</td><td>Regular + Boost (1&#8211;3)</td><td>4 start, 8 arrows, 8 safe, 6 question (2 of each level), 2 surprise</td></tr>"
            + "<tr><td>Hard</td><td>19&#215;19, + 64 and 72-square outer tracks</td><td>Regular + UltraBoost (1&#8211;6)</td><td>4 start, 12 arrows, 12 safe, 9 question (3 of each level), 3 surprise</td></tr></table>"
            + "<p>Safe, question and surprise squares are placed at random at the start of every game, only on the shared tracks (never on a home path); the start and arrow squares are always in the same place. A piece starts on its start square <b>#</b>, goes once around the board, follows the <b>arrows &#8594;</b> of its own color inward (from an outer track to the next track, and finally into its <b>home path</b> &#8211; the last 5 squares before the finish, which only its owner may use).</p>"
            + ""
            + "<h3>3. A turn, step by step</h3><ol>"
            + "<li>The first player is chosen at random; then turns pass clockwise (Bird &#8594; Rabbit &#8594; Frog &#8594; Cat), skipping players who have finished.</li>"
            + "<li>Press <b>Roll dice</b>. On Medium and Hard the two dice give <b>steps = regular &#215; (N &#8722; 1)</b>, where N is the Boost / UltraBoost result (so a 1 on it gives 0 steps).</li>"
            + "<li>The pieces that can move <b>pulse</b>. Click one of them &#8211; exactly one piece moves, the steps cannot be split, and you must move if any move is possible. If no piece can move, press <b>OK &#8211; continue</b> and the turn passes.</li>"
            + "<li>If the piece lands on an opponent, a question square or a surprise square, that happens now (see below).</li>"
            + "<li>A regular <b>6</b> gives another roll (even if no move was possible). A <b>third 6 in a row</b> cancels that roll and ends the turn. Otherwise the next player plays.</li></ol>"
            + ""
            + "<h3>4. Moving</h3><ul>"
            + "<li><b>Leaving the castle</b> needs a regular 6; the piece goes to its start square and the Boost / UltraBoost result is not used for it (you may instead use the full result for a piece already on the board). It is not possible while an opponent Double Block stands on your start square.</li>"
            + "<li><b>Home path:</b> pieces there move by the regular die only.</li>"
            + "<li><b>Finish:</b> needs the exact count &#8211; if the roll is too big, another piece must move, and if none can, the turn passes. Reaching the finish or capturing does not give an extra turn.</li>"
            + "<li><b>Moving back</b> (a wrong answer or a surprise) never goes behind your own start square &#8211; the piece stops there.</li></ul>"
            + ""
            + "<h3>5. Captures, safe squares and blocks</h3><ul>"
            + "<li><b>Capture:</b> landing &#8211; by any movement, also a question or surprise move &#8211; on an unsafe square with exactly <b>one</b> opponent piece sends that piece back to its castle.</li>"
            + "<li><b>Safe squares</b> (no capture): star &#9733;, start #, home path, surprise <img src=\"GIFT\" width=\"20\" height=\"20\"> and the finish. Question squares are <b>not</b> safe.</li>"
            + "<li><b>Double Block:</b> two or more pieces of one player on a square. Opponents cannot pass it or land on it, in both directions; the owner's own pieces may pass. Moving one of the pieces breaks it.</li>"
            + "<li>If a piece's path is closed by a Double Block, it may stop on the square before the block &#8211; but only when no other piece can make the full move.</li></ul>"
            + ""
            + "<h3>6. Question squares (Medium and Hard)</h3><table><tr><th>Square</th><th>Correct answer</th><th>Wrong answer</th></tr>"
            + "<tr><td><span style=\"background:#89A881;color:#291327;font-weight:bold\">&nbsp;E &#183; Easy&nbsp;</span></td><td>+1 step forward</td><td>1 step back</td></tr>"
            + "<tr><td><span style=\"background:#E4CB78;color:#291327;font-weight:bold\">&nbsp;M &#183; Medium&nbsp;</span></td><td>+2 steps forward</td><td>2 steps back</td></tr>"
            + "<tr><td><span style=\"background:#C87570;color:#291327;font-weight:bold\">&nbsp;H &#183; Hard&nbsp;</span></td><td>+3 steps forward</td><td>3 steps back</td></tr></table>"
            + "<ul><li>A multiple-choice question on software engineering of the square's level appears. Choose an answer and press <b>Confirm</b>; the correct answer and a short explanation (&#8220;Why&#8221;) are shown, then press <b>Continue</b>.</li>"
            + "<li>A question is not repeated in the same game until all questions of its level were used. A forward move that would pass the finish is not made.</li>"
            + "<li>If the piece lands on another question or surprise square after moving, that square works too. A capture on the square happens before the question.</li>"
            + "<li><b>Practice</b> (main menu): answer 10 questions of one level without a game, each with its explanation. No piece moves, nothing is saved, and the answers do not count in the question statistics. At the end you see your score and the correct answers of the questions you missed; <b>Try again</b> starts a new round. <b>Stop practice</b> (or Esc) ends a round early.</li></ul>"
            + ""
            + "<h3>7. Surprise squares <img src=\"GIFT\" width=\"22\" height=\"22\"> (Medium and Hard)</h3><table><tr><th>Surprise</th><th>Chance</th><th>What happens</th></tr>"
            + "<tr><td>Move to finish</td><td>10%</td><td>The piece goes straight into the finish.</td></tr>"
            + "<tr><td>Move an opponent back</td><td>10%</td><td>Choose an opponent, roll the regular die, then click one of that opponent's pieces: it moves back half the roll, rounded up.</td></tr>"
            + "<tr><td>Back to castle</td><td>10%</td><td>The piece returns to its castle.</td></tr>"
            + "<tr><td>Back 3 steps</td><td>30%</td><td>The piece moves 3 steps back.</td></tr>"
            + "<tr><td>Lose next turn</td><td>30%</td><td>Your next turn is skipped (and a pending extra roll is lost).</td></tr>"
            + "<tr><td>Extra UltraBoost roll</td><td>10%</td><td>Roll again at once with the regular die and the UltraBoost die (on every level). This roll is given whatever 6s were rolled before and does not count toward the three 6s in a row.</td></tr></table>"
            + ""
            + "<h3>8. Timers (optional)</h3><ul>"
            + "<li><b>Turn timer</b> (15, 30 or 60 s): the seconds left are shown in the side panel during a human player's turn. When the time is up the game plays for the player &#8211; it rolls, makes a sensible move, continues or picks a piece.</li>"
            + "<li><b>Question timer</b> (30 or 60 s): a question that is not answered in time counts as wrong.</li>"
            + "<li>Both stop while the game is paused.</li></ul>"
            + ""
            + "<h3>9. Bot players</h3><p>A bot rolls and moves by itself after a short pause. Easy bots pick a random move, Medium bots prefer captures and safe squares, Hard bots weigh the risk of every move. Bots answer questions at random (a 50% chance to be right).</p>"
            + ""
            + "<h3>10. During and after the game</h3><ul>"
            + "<li><b>3D and classic board:</b> the round buttons in the corner of the 3D board show it from the top (<b>TOP</b> / <b>3D</b>), turn it left or right, or switch to the classic board (<b>2D</b>); you can also drag the board to turn it. A <b>3D</b> button under the classic board switches back. Only the drawing changes, never the game.</li>"
            + "<li><b>?</b> shows these rules and <b>pause</b> stops the game and its clock; both open the pause menu, with <b>Resume</b>, <b>Game rules</b>, <b>Save &amp; leave</b> (keeps the game to continue later) and <b>Main menu</b> (leaves the game). The speaker in the top-right corner turns the sound on or off on every screen.</li><li><b>Keyboard:</b> <b>R</b> rolls, <b>1–4</b> moves the piece with that number (the number is shown on every piece that can move), <b>Enter</b> is OK &#8211; continue, <b>P</b> pauses (P again resumes) and <b>H</b> shows these rules (H again closes them). The numeric keypad and a Hebrew keyboard layout work too, and the keys are shown under the board. On a question, <b>A–D</b> or <b>1–4</b> chooses the answer and <b>Enter</b> confirms it, then continues. The game keys do nothing while a card is open or during a bot&#39;s turn.</li>"
            + "<li>The <b>Move log</b> at the bottom of the side panel lists everything that happened.</li>"
            + "<li>When the game ends, the results screen shows the ranking, the time, and each player's correct answers and captures. The game is saved in the game history, and new personal records are shown (a first win, a win streak, a fastest win…). <b>Statistics</b> (main menu or Game history) shows each player's games, wins, win rate and fastest win. A game that is left before the end is not saved in the history; with <b>Save &amp; leave</b> it can be continued later with <b>Continue saved game</b> on the main menu (one saved game at a time).</li>"
            + "<li><b>After the game</b> (results screen): <b>Watch replay</b> shows the whole game again on the board, with a race chart (click or drag on it to jump), three speeds and <b>Next highlight</b> for the next capture, finished piece or new leader; <b>Save report</b> saves the game as a web page. <b>Review questions</b> shows the questions of the game with the correct answers, <b>Save certificate</b> saves a picture for the winner, and the ranking shows awards such as <i>Quiz master</i>.</li></ul>"
            + "<p style=\"color:#5d4058\">Source: Elephant SRS, the Ludo project description V2 and the course staff's answers. This Java version implements all of these rules.</p>";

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
                                                "<table border='0' cellpadding='6' cellspacing='2'"
                                                    + " width='100%'>")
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
        JPanel head = new JPanel(new MaxWidth(1000));                         // title and Back line up with the text column below
        head.setOpaque(false);
        head.add(Widgets.row(10, new Widgets.Scrap("Game rules"), Widgets.glue(), back));
        add(head, BorderLayout.NORTH);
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
