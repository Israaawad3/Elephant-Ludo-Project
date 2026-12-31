package View;

import Controller.AppController;
import Model.Game;
import Model.GameRecording;
import Model.GameReport;
import Model.KeyMoment;
import Model.Player;
import Model.QuestionReview;
import java.awt.*;
import java.util.List;
import javax.swing.*;

/**
 * Replay screen (bonus): the finished game once more on the board, with the race chart, play / pause, one moment back
 * or forward, and three speeds (the fastest shows any game in 30 seconds). It works on a copy of the game, so nothing is played or saved again.
 */
public class ReplayPanel extends JPanel implements MainFrame.Screen {
    private static final int TICK = 30, MOMENT_MS = 900, STEP_MS = 120, SIDE = 400, BOARD = 470;
    /** The fastest speed shows the whole game in this time, however long the game was. */
    static final int WHOLE_GAME_MS = 30_000;

    private final GameRecording recording;
    private final Game copy;
    private final BoardView board;
    private final RaceChart chart;
    private final JLabel message = Widgets.label(" ", Theme.body(16), Theme.INK), leader = Widgets.label(" ", Theme.bodyBold(16), Theme.INK);
    private final JLabel[] percents;
    private final JPanel controls = Widgets.row(6);
    private final javax.swing.Timer timer = new javax.swing.Timer(TICK, e -> tick());
    private final int leadChanges;
    private final List<KeyMoment> moments;
    private int index;
    private double speed = 8;
    private double waited;

    /**
     * @param app for the way back to the game-over screen
     * @param recording the recorded game
     */
    public ReplayPanel(AppController app, GameRecording recording) {
        this.recording = recording;
        this.copy = recording.copyOfGame();
        this.leadChanges = recording.leadChanges();
        this.moments = KeyMoment.of(recording, copy);
        this.percents = new JLabel[copy.players.size()];
        setOpaque(false);
        setLayout(new GridBagLayout());

        board = new BoardView(copy, null); // the classic board; no piece can be clicked in the replay
        board.setPreferredSize(new Dimension(BOARD, BOARD));
        Widgets.Paper boardPaper = new Widgets.Paper();
        boardPaper.setLayout(new BorderLayout());
        boardPaper.add(board);

        chart = new RaceChart(recording, copy, i -> { pause(); show(i); });
        chart.setPreferredSize(new Dimension(SIDE, 165));
        chart.setMaximumSize(new Dimension(SIDE, 165));
        chart.setAlignmentX(0);
        message.setVerticalAlignment(SwingConstants.TOP);
        message.setPreferredSize(new Dimension(SIDE, 62));
        message.setMaximumSize(new Dimension(SIDE, 62));
        message.setAlignmentX(0);

        JPanel inside = Widgets.column();
        inside.add(Widgets.left(leader));
        inside.add(Box.createVerticalStrut(4));
        inside.add(chart);
        inside.add(Box.createVerticalStrut(4));
        inside.add(legend());
        inside.add(Box.createVerticalStrut(10));
        inside.add(message);
        Widgets.Paper sidePaper = new Widgets.Paper();
        sidePaper.setLayout(new BorderLayout());
        sidePaper.add(inside);
        sidePaper.setAlignmentX(0);

        Widgets.Ticket back = Widgets.back("Game over");
        back.addActionListener(e -> app.go("results"));
        controls.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        JPanel side = Widgets.column();
        side.add(Widgets.row(10, new Widgets.Scrap("Replay"), Widgets.glue(), back));
        side.add(Box.createVerticalStrut(6));
        side.add(sidePaper);
        side.add(Box.createVerticalStrut(12));
        side.add(controls);
        JPanel extras = Widgets.row(6);
        extras.add(button("Next highlight", "Jump to the next capture, finished piece or new leader", false, this::nextHighlight));
        extras.add(Box.createHorizontalStrut(6));
        extras.add(button("Save report", "Save this game as a web page: ranking, race chart, key moments and questions", false, () -> saveReport(app)));
        extras.add(Widgets.glue());
        side.add(Box.createVerticalStrut(6));
        side.add(extras);

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.insets = new Insets(0, 0, 0, 18);
        add(boardPaper, gc);
        gc.gridx = 1;
        gc.insets = new Insets(0, 0, 0, 0);
        add(side, gc);
        show(0);
        timer.start();
        buildControls();
    }

    /** Stops the replay when the screen is left. */
    @Override
    public void leaving() {
        timer.stop();
        board.stop();
    }

    /** Game report (bonus): saves the page where the user chooses, and reports the result. */
    private void saveReport(AppController app) {
        pause();
        java.io.File file = Widgets.chooseFile(this, "Save game report", true, "ludo_game_report.html", "html");
        if (file == null) return;
        try {
            Game game = app.gameController().game();
            String html = GameReport.html(game, recording, QuestionReview.of(app.bank().all(), game.usedQuestions), RaceChart.png(recording, copy));
            java.nio.file.Files.writeString(file.toPath(), html);
            app.frame().toast("Report saved – open it in a browser", false);
        } catch (Exception ex) {
            app.frame().toast("The report could not be saved: " + ex.getMessage(), true);
        }
    }

    /** @return the players in two columns: symbol, name and how far they are */
    private JPanel legend() {
        JPanel legend = new JPanel(new GridLayout(0, 2, 10, 4));
        legend.setOpaque(false);
        legend.setAlignmentX(0);
        legend.setMaximumSize(new Dimension(SIDE, 60));
        for (int p = 0; p < percents.length; p++) {
            Player player = copy.players.get(p);
            percents[p] = Widgets.label("", Theme.body(15), Theme.INK);
            legend.add(Widgets.row(6, new Widgets.Badge(player.animal, 24), percents[p], Widgets.glue()));
        }
        return legend;
    }

    private void buildControls() {
        controls.removeAll();
        controls.add(button("Back", "One moment back", false, () -> { pause(); show(recording.previousMoment(index)); }));
        controls.add(Box.createHorizontalStrut(6));
        controls.add(button(timer.isRunning() ? "Pause" : "Play", "Play or pause the replay", timer.isRunning(), this::playOrPause));
        controls.add(Box.createHorizontalStrut(6));
        controls.add(button("Next", "One moment forward", false, () -> { pause(); show(recording.nextMoment(index)); }));
        controls.add(Box.createHorizontalStrut(18));
        addSpeed("1x", "Normal speed", 1);
        addSpeed("8x", "Eight times as fast", 8);
        addSpeed("30 s", "The whole game in 30 seconds", wholeGameSpeed(recording));
        controls.add(Widgets.glue());
        controls.revalidate();
        controls.repaint();
    }

    private void addSpeed(String text, String tip, double value) {
        controls.add(button(text, tip, speed == value, () -> { speed = value; buildControls(); }));
        controls.add(Box.createHorizontalStrut(4));
    }

    /** @return how long a frame is shown at speed 1, in milliseconds */
    private static int duration(GameRecording recording, int frame) {
        return recording.frame(frame).moment ? MOMENT_MS : STEP_MS;
    }

    /** @return the speed that shows the whole recording in {@link #WHOLE_GAME_MS}; at least 1, so a very short game is not slowed down */
    static double wholeGameSpeed(GameRecording recording) {
        double total = 0;
        for (int i = 0; i < recording.size() - 1; i++) total += duration(recording, i);
        return Math.max(1, total / WHOLE_GAME_MS);
    }

    private static Widgets.Ticket button(String text, String tip, boolean pressed, Runnable action) {
        Widgets.Ticket b = new Widgets.Ticket(text, Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.SMALL);
        b.setPressedState(pressed);
        b.setToolTipText(tip);
        b.addActionListener(e -> action.run());
        return b;
    }

    /** Plays on; at the end of the game it starts again from the beginning. */
    private void playOrPause() {
        if (timer.isRunning()) {
            pause();
            return;
        }
        if (index == recording.size() - 1) show(0);
        waited = 0;
        timer.start();
        buildControls();
    }

    /** Jumps to the next key moment (bonus) and says what happened; after the last one it starts again with the first. */
    private void nextHighlight() {
        pause();
        KeyMoment next = KeyMoment.next(moments, index);
        if (next == null) next = KeyMoment.next(moments, -1);
        if (next == null) return;
        show(next.frame);
        message.setText("<html><b>" + GameDialogs.esc(next.text) + ".</b><br>" + GameDialogs.esc(recording.frame(index).message) + "</html>");
    }

    private void pause() {
        if (!timer.isRunning()) return;
        timer.stop();
        buildControls();
    }

    /** One tick of the clock: shows as many frames as fit in the time that passed at the chosen speed. */
    private void tick() {
        waited += TICK * speed;
        int next = index;
        while (next < recording.size() - 1) {
            int needed = duration(recording, next);
            if (waited < needed) break;
            waited -= needed;
            next++;
        }
        if (next != index) show(next);
        if (index == recording.size() - 1) pause();
    }

    /** Shows one frame on the board, in the chart and in the texts. */
    private void show(int frame) {
        index = frame;
        recording.show(copy, index);
        message.setText("<html>" + GameDialogs.esc(recording.frame(index).message) + "</html>");
        int first = recording.leader(index);
        leader.setText((first < 0 ? "No clear leader" : copy.players.get(first).name + " is ahead") + " · " + leadChanges + (leadChanges == 1 ? " lead change" : " lead changes") + " in this game");
        for (int p = 0; p < percents.length; p++) percents[p].setText(copy.players.get(p).name + "  " + Math.round(recording.percent(index, p)) + "%");
        chart.setIndex(index);
        board.repaint();
    }
}
