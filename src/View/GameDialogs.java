package View;

import Controller.GameUI;
import Model.*;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.concurrent.atomic.*;

/** Dialogs used during a game (questions, surprises, choosing an opponent) and simple confirm/info boxes. */
public class GameDialogs implements GameUI {
    private final MainFrame frame;

    /** @param f the window the cards are shown in */
    public GameDialogs(MainFrame f) {
        frame = f;
    }

    private static void onEdt(Runnable r) {
        if (SwingUtilities.isEventDispatchThread()) r.run();
        else
            try {
                SwingUtilities.invokeAndWait(r);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
    }

    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /* ---------- question ---------- */

    /** The letters that choose an answer: a–d, A–D and the letters the same keys type with a Hebrew layout (ש, נ, ב, ג). */
    private static final String[] ANSWER_LETTERS = {"aA\u05E9", "bB\u05E0", "cC\u05D1", "dD\u05D2"};
    /** After the answer is shown, Enter waits this long (ms), so a double press cannot skip the explanation. */
    private static final int ENTER_PAUSE = 600;

    /**
     * Which answer a key chooses on the question card (bonus: keyboard).
     *
     * @param keyCode the key code ({@code KeyEvent.VK_…}), or VK_UNDEFINED for a typed character
     * @param ch the character it types, or {@code KeyEvent.CHAR_UNDEFINED}
     * @return 0–3 for A–D, 1–4 (also on the numeric keypad) and the same keys with a Hebrew layout, otherwise −1
     */
    public static int answerKey(int keyCode, char ch) {
        for (int i = 0; i < 4; i++)
            if (ANSWER_LETTERS[i].indexOf(ch) >= 0 || ch == '1' + i) return i;
        if (keyCode >= KeyEvent.VK_A && keyCode <= KeyEvent.VK_D) return keyCode - KeyEvent.VK_A;
        if (keyCode >= KeyEvent.VK_1 && keyCode <= KeyEvent.VK_4) return keyCode - KeyEvent.VK_1;
        if (keyCode >= KeyEvent.VK_NUMPAD1 && keyCode <= KeyEvent.VK_NUMPAD4) return keyCode - KeyEvent.VK_NUMPAD1;
        return -1;
    }

    /** Connects A–D and 1–4 to the four answers: by key code and by typed character, so every keyboard layout works. */
    private static void answerKeys(Modal m, Option[] opts) {
        int[] codes = {
            KeyEvent.VK_A, KeyEvent.VK_B, KeyEvent.VK_C, KeyEvent.VK_D, KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4,
            KeyEvent.VK_NUMPAD1, KeyEvent.VK_NUMPAD2, KeyEvent.VK_NUMPAD3, KeyEvent.VK_NUMPAD4
        };
        for (int code : codes) {
            Option o = opts[answerKey(code, KeyEvent.CHAR_UNDEFINED)];
            m.onKey(KeyStroke.getKeyStroke(code, 0), o::choose);
        }
        for (char ch : (String.join("", ANSWER_LETTERS) + "1234").toCharArray()) {
            Option o = opts[answerKey(KeyEvent.VK_UNDEFINED, ch)];
            m.onKey(KeyStroke.getKeyStroke(ch), o::choose);
        }
    }

    /** Tells a real press of Enter from the repeats of a key that is held down, so one press never does two things. */
    private static final class EnterKey {
        private boolean down;
        private long last = -10_000, blockedUntil;

        /** @return true if this is a new press that may act now */
        boolean pressed() {
            long now = System.nanoTime() / 1_000_000;
            boolean repeat = down && now - last < 2_000 || now - last < 60;    // some systems send release + press while a key is held
            down = true;
            last = now;
            return !repeat && now >= blockedUntil;
        }

        void released() {
            down = false;
            last = System.nanoTime() / 1_000_000;
        }

        /** Enter does nothing for a moment (the answer has just appeared). */
        void pause() {
            blockedUntil = System.nanoTime() / 1_000_000 + ENTER_PAUSE;
        }
    }

    @Override
    public boolean askQuestion(Question q) { return askQuestion(q, 0); }

    /**
     * Shows the question card. With a time limit (bonus) a countdown is shown; when it reaches 0 before Confirm,
     * the answer counts as wrong: the correct answer is marked and the player presses Continue.
     * @param q the question
     * @param seconds the time limit, or 0 for none
     * @return true if the answer was right
     */
    @Override
    public boolean askQuestion(Question q, int seconds) { return ask(q, seconds, null, null); }

    /**
     * Shows the question card for practice mode (bonus): the same card as in a game, with the explanation after the
     * answer, but no piece moves, so the card says nothing about steps. There is no time limit. The answer is recorded
     * in the round; <i>Stop practice</i> (or Esc) ends the round, before or after answering the question.
     * @param round the practice round; its current question is shown
     */
    public void practiceQuestion(PracticeSession round) {
        AtomicBoolean answered = new AtomicBoolean(), stop = new AtomicBoolean();
        boolean right = ask(round.current(), 0, round, new AtomicBoolean[]{answered, stop});
        if (answered.get()) round.answer(right);
        if (stop.get()) round.stop();
    }

    /**
     * The question card of a game ({@code practice} null) or of a practice round.
     * @param flags practice only: [0] is set when the question was answered, [1] when the player stopped the round
     */
    private boolean ask(Question q, int seconds, PracticeSession practice, AtomicBoolean[] flags) {
        AtomicBoolean result = new AtomicBoolean();
        onEdt(
                () -> {
                    Modal m = new Modal(frame, practice == null ? "Question time!" : "Practice – question " + practice.number() + " of " + practice.size());
                    m.art("frog_cheer.png", 0.90, 0.0, 190, 0, -58, 3)
                            .art("rabbit_sit.png", 0.0, 0.93, 230, -62, 0, -2)
                            .art("bird_edge.png", 1.0, 0.86, 150, 58, 40, 2);
                    int steps = q.level.questionSteps;
                    String st = steps == 1 ? "1 step" : steps + " steps";
                    JLabel chip =
                            new JLabel(
                                    q.level.letter
                                            + " · "
                                            + q.level.label
                                            + " question · "
                                            + q.topic) {
                                @Override
                                protected void paintComponent(Graphics g0) {
                                    Graphics2D g = (Graphics2D) g0.create();
                                    Theme.quality(g);
                                    RoundRectangle2D r =
                                            new RoundRectangle2D.Double(
                                                    1,
                                                    1,
                                                    getWidth() - 3,
                                                    getHeight() - 3,
                                                    getHeight(),
                                                    getHeight());
                                    g.setColor(Theme.level(q.level));
                                    g.fill(r);
                                    g.setColor(Theme.INK);
                                    g.setStroke(new BasicStroke(1.5f));
                                    g.draw(r);
                                    g.dispose();
                                    super.paintComponent(g0);
                                }
                            };
                    chip.setFont(Theme.bodyBold(16));
                    chip.setForeground(Theme.INK);
                    chip.setBorder(new EmptyBorder(2, 12, 2, 12));
                    chip.setAlignmentX(0);
                    m.body.add(Widgets.row(0, chip, Widgets.glue()));
                    m.body.add(Box.createVerticalStrut(6));
                    m.body.add(Modal.text(esc(q.text), Theme.bodyBold(24), Theme.INK, 540));
                    m.body.add(Box.createVerticalStrut(6));
                    m.body.add(
                            Modal.text(
                                    practice != null ? "Practice: no piece moves · No time limit" : "Correct: "
                                            + st
                                            + " forward · Wrong: "
                                            + st
                                            + " back · "
                                            + (seconds > 0 ? "Time limit: " + seconds + " s" : "No time limit"),
                                    Theme.body(16),
                                    Theme.MUTED,
                                    540));
                    m.body.add(Box.createVerticalStrut(12));
                    Option[] opts = new Option[4];
                    AtomicInteger chosen = new AtomicInteger(-1);
                    EnterKey enter = new EnterKey();
                    Widgets.Ticket confirm =
                            new Widgets.Ticket(
                                    "Confirm",
                                    Widgets.Ticket.Variant.LIME,
                                    Widgets.Ticket.Size.BIG);
                    confirm.setEnabled(false);
                    Widgets.Note fb = new Widgets.Note("", "info").width(540);
                    javax.swing.Timer[] clock = new javax.swing.Timer[1];   // the question timer (bonus), started below if there is a limit
                    fb.setVisible(false);
                    fb.setAlignmentX(0);
                    for (int i = 0; i < 4; i++) {
                        int idx = i;
                        opts[i] = new Option("ABCD".charAt(i), q.options[i]);
                        opts[i].addActionListener(
                                e -> {
                                    chosen.set(idx);
                                    for (Option o : opts) o.setSelectedState(o == opts[idx]);
                                    confirm.setEnabled(true);
                                });
                        m.body.add(opts[i]);
                        m.body.add(Box.createVerticalStrut(10));
                    }
                    JLabel countdown = Widgets.label(seconds > 0 ? "Time left: " + seconds + " s" : "", Theme.bodyBold(18), Theme.INK);
                    countdown.setAlignmentX(0);
                    if (seconds > 0) { m.body.add(countdown); m.body.add(Box.createVerticalStrut(6)); }
                    m.body.add(fb);
                    m.body.add(Box.createVerticalStrut(14));
                    Widgets.Ticket stop = new Widgets.Ticket("Stop practice", Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.NORMAL).onPaper();
                    if (practice == null) m.body.add(Widgets.row(0, Widgets.glue(), confirm, Widgets.glue()));
                    else {                                                      // a practice round can be left at any question
                        Runnable leave = () -> { flags[1].set(true); m.dispose(); };
                        stop.setToolTipText("End this round and see your score so far (Esc)");
                        stop.addActionListener(e -> leave.run());
                        m.onEscape(leave);
                        m.body.add(Widgets.row(10, stop, Widgets.glue(), confirm));
                    }
                    m.body.add(Box.createVerticalStrut(8));
                    String escHint = practice == null ? "" : " · Esc stops";
                    JLabel keys = Widgets.label("Keyboard: A–D or 1–4 choose · Enter confirms" + escHint, Theme.body(15), Theme.MUTED);
                    m.body.add(Widgets.row(0, Widgets.glue(), keys, Widgets.glue()));
                    answerKeys(m, opts);
                    m.onKey(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0, true), enter::released);
                    m.onKey(
                            KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0),
                            () -> {
                                if (!enter.pressed() || !confirm.isEnabled()) return;   // nothing chosen yet, or the key is held down
                                Sound.play(Sound.Effect.CLICK);
                                confirm.doClick(0);
                            });
                    confirm.addActionListener(
                            e -> {
                                if (confirm.getText().equals("CONTINUE")) {
                                    m.dispose();
                                    return;
                                }
                                if (chosen.get() < 0) return;
                                if (clock[0] != null) clock[0].stop();
                                boolean ok = chosen.get() == q.correct;
                                result.set(ok);
                                if (practice != null) {
                                    flags[0].set(true);
                                    stop.setVisible(practice.number() < practice.size());   // after the last question Continue already ends the round
                                }
                                for (int i = 0; i < 4; i++) {
                                    opts[i].lock();
                                    if (i == q.correct) opts[i].mark(true);
                                    else if (i == chosen.get()) opts[i].mark(false);
                                }
                                fb.setKind(ok ? "info" : "err");
                                String check = Theme.symbolHtml("✓"), cross = Theme.symbolHtml("✗");
                                fb.setText(
                                        (practice != null
                                                ? (ok ? "<b>" + check + " Correct!</b>" : "<b>" + cross + " Wrong. The correct answer is marked " + check + ".</b>")
                                                : ok
                                                ? "<b>"
                                                        + check
                                                        + " Correct! The piece moves "
                                                        + st
                                                        + " forward.</b>"
                                                : "<b>"
                                                        + cross
                                                        + " Wrong. The correct answer is marked "
                                                        + check
                                                        + ". The piece moves "
                                                        + st
                                                        + " back.</b>")
                                        + (q.explanation == null || q.explanation.isBlank()
                                                ? ""
                                                : "<br><b>Why:</b> " + esc(q.explanation)));   // the educational part: why the answer is right
                                fb.setVisible(true);
                                confirm.setText("CONTINUE");
                                keys.setText("Keyboard: Enter continues" + escHint);
                                enter.pause();
                                m.pack();
                                m.setLocationRelativeTo(frame);
                                confirm.requestFocusInWindow();
                            });
                    if (seconds > 0) {
                        int[] left = {seconds};
                        clock[0] = new javax.swing.Timer(1000, ev -> {
                            left[0]--;
                            countdown.setText("Time left: " + Math.max(0, left[0]) + " s");
                            countdown.setForeground(left[0] <= 5 ? Theme.BAD : Theme.INK);
                            if (left[0] > 0) return;
                            clock[0].stop();                                   // time is up: the answer counts as wrong
                            result.set(false);
                            for (int i = 0; i < 4; i++) { opts[i].lock(); if (i == q.correct) opts[i].mark(true); }
                            String check = Theme.symbolHtml("✓"), cross = Theme.symbolHtml("✗");
                            fb.setKind("err");
                            fb.setText("<b>" + cross + " Time is up – the answer counts as wrong. The correct answer is marked " + check + ". The piece moves " + st + " back.</b>"
                                    + (q.explanation == null || q.explanation.isBlank() ? "" : "<br><b>Why:</b> " + esc(q.explanation)));
                            fb.setVisible(true);
                            confirm.setEnabled(true);
                            confirm.setText("CONTINUE");
                            keys.setText("Keyboard: Enter continues");
                            enter.pause();                                     // an Enter meant as Confirm must not skip the explanation
                            m.pack();
                            m.setLocationRelativeTo(frame);
                            confirm.requestFocusInWindow();
                        });
                        clock[0].start();
                    }
                    m.open(640);
                    if (clock[0] != null) clock[0].stop();
                });
        return result.get();
    }

    /** answer option (.opt) */
    static class Option extends JButton {
        private final char letter;
        private boolean sel;
        private Boolean mark;

        Option(char letter, String text) {
            super("<html>" + esc(text) + "</html>");
            this.letter = letter;
            setFont(Theme.body(18));
            setForeground(Theme.INK);
            setHorizontalAlignment(LEFT);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setBorder(new EmptyBorder(8, 56, 8, 40));
            setAlignmentX(0);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        /** Chooses this answer from the keyboard, like a click; does nothing once the question is answered. */
        void choose() {
            if (getActionListeners().length == 0 || sel) return;                // locked, or already chosen (the key is held down)
            Sound.play(Sound.Effect.CLICK);
            requestFocusInWindow();                                             // Space and Tab go on from the chosen answer
            doClick(0);
        }

        void setSelectedState(boolean b) {
            sel = b;
            repaint();
        }

        void mark(boolean correct) {
            mark = correct;
            repaint();
        }

        /** after the answer: no more clicks, but the text stays fully readable */
        void lock() {
            for (java.awt.event.ActionListener l : getActionListeners()) removeActionListener(l);
            setCursor(Cursor.getDefaultCursor());
            setFocusable(false);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(560, Math.max(48, d.height));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.quality(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D r = new RoundRectangle2D.Double(4, 4, w - 8, h - 8, 22, 22);
            Color bg =
                    mark != null
                            ? (mark ? new Color(0xDFF0D8) : new Color(0xF6D6D2))
                            : sel ? new Color(0xF3F9D6) : Theme.FIELD;
            if (sel && mark == null) {
                g.setColor(Theme.LIME);
                g.setStroke(new BasicStroke(8));
                g.draw(r);
            }
            g.setColor(bg);
            g.fill(r);
            g.setColor(mark != null ? (mark ? Theme.OK : Theme.BAD) : Theme.INK);
            g.setStroke(new BasicStroke(2.5f));
            g.draw(r);
            g.setColor(Theme.PINK);
            g.fillOval(16, h / 2 - 15, 30, 30);
            g.setColor(Theme.INK);
            g.setFont(Theme.bodyBold(17));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(String.valueOf(letter), 31 - fm.charWidth(letter) / 2, h / 2 + 6);
            if (mark != null) {
                g.setFont(Theme.symbol(20, true));
                g.setColor(mark ? Theme.OK : Theme.BAD);
                g.drawString(mark ? "✓" : "✗", w - 34, h / 2 + 7);
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /* ---------- surprise ---------- */
    @Override
    public void showSurprise(String title, String text) {
        onEdt(
                () -> {
                    Modal m = new Modal(frame, "Surprise!", Theme.LIME, 44);
                    JPanel content = new JPanel(new BorderLayout(12, 0));
                    content.setOpaque(false);
                    content.setAlignmentX(0);
                    JPanel col = Widgets.column();
                    col.add(Modal.text(esc(title), Theme.bodyBold(24), Theme.INK, 400));
                    col.add(Box.createVerticalStrut(8));
                    col.add(Modal.text(esc(text), Theme.body(17), Theme.INK, 400));
                    col.add(Box.createVerticalStrut(8));
                    col.add(
                            Modal.text(
                                    "Outcome drawn with the probabilities of the SRS (FR-SUR-01).",
                                    Theme.body(16),
                                    Theme.MUTED,
                                    400));
                    content.add(col, BorderLayout.CENTER);
                    content.add(new Widgets.Picture("gift.png", 110), BorderLayout.EAST);
                    m.body.add(content);
                    m.body.add(Box.createVerticalStrut(14));
                    Widgets.Ticket ok =
                            new Widgets.Ticket(
                                    "OK", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.NORMAL);
                    ok.addActionListener(e -> m.dispose());
                    m.body.add(Widgets.row(0, ok, Widgets.glue()));
                    m.onEscape(m::dispose); // Esc = OK
                    m.open(640);
                });
    }

    @Override
    public Player chooseOpponent(List<Player> opponents) {
        AtomicReference<Player> res = new AtomicReference<>(opponents.get(0));
        onEdt(
                () -> {
                    Modal m = new Modal(frame, "Surprise!", Theme.LIME, 44);
                    m.body.add(
                            Modal.text("Choose an opponent", Theme.bodyBold(24), Theme.INK, 520));
                    m.body.add(Box.createVerticalStrut(6));
                    m.body.add(
                            Modal.text(
                                    "One of their pieces will move back half of your roll, rounded"
                                        + " up.",
                                    Theme.body(17),
                                    Theme.INK,
                                    520));
                    m.body.add(Box.createVerticalStrut(12));
                    JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
                    row.setOpaque(false);
                    row.setAlignmentX(0);
                    for (Player p : opponents) {
                        Widgets.Ticket b =
                                new Widgets.Ticket(
                                        p.name,
                                        Widgets.Ticket.Variant.CREAM,
                                        Widgets.Ticket.Size.NORMAL) {
                                    {
                                        leftPad(38);
                                    }

                                    @Override
                                    protected void paintComponent(Graphics g) {
                                        super.paintComponent(g);
                                        Widgets.paintBadge(
                                                (Graphics2D) g,
                                                p.animal,
                                                18,
                                                (getHeight() - 30) / 2.0,
                                                30,
                                                true);
                                    }
                                };
                        b.onPaper();
                        b.addActionListener(
                                e -> {
                                    res.set(p);
                                    m.dispose();
                                });
                        row.add(b);
                    }
                    m.body.add(row);
                    m.open(600);
                });
        return res.get();
    }

    @Override
    public int rollForOpponent(Player opp) {
        AtomicInteger v = new AtomicInteger(0);
        onEdt(
                () -> {
                    Modal m = new Modal(frame, "Surprise!", Theme.LIME, 44);
                    m.body.add(
                            Modal.text(
                                    "Roll for " + esc(opp.name),
                                    Theme.bodyBold(24),
                                    Theme.INK,
                                    480));
                    m.body.add(Box.createVerticalStrut(8));
                    DieView die = new DieView(96);
                    JPanel dieRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
                    dieRow.setOpaque(false);
                    dieRow.setAlignmentX(0);
                    dieRow.add(die);
                    dieRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
                    m.body.add(dieRow);
                    JLabel res = Widgets.label(" ", Theme.bodyBold(17), Theme.INK);
                    res.setHorizontalAlignment(SwingConstants.CENTER);
                    res.setAlignmentX(0);
                    res.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
                    m.body.add(Box.createVerticalStrut(8));
                    m.body.add(res);
                    m.body.add(Box.createVerticalStrut(14));
                    Widgets.Ticket b =
                            new Widgets.Ticket(
                                    "Roll dice",
                                    Widgets.Ticket.Variant.LIME,
                                    Widgets.Ticket.Size.NORMAL,
                                    Icons.Kind.DIE,
                                    true);
                    b.addActionListener(
                            e -> {
                                if (v.get() == 0) {
                                    int d = 1 + (int) (Math.random() * 6);
                                    v.set(d);
                                    die.setValue(d);
                                    res.setText(
                                            "You rolled "
                                                    + d
                                                    + ": the piece moves back "
                                                    + ((d + 1) / 2)
                                                    + " step"
                                                    + (d > 1 ? "s" : "")
                                                    + ".");
                                    b.setText("CHOOSE THE PIECE");
                                    m.pack();
                                    m.setLocationRelativeTo(frame);
                                } else m.dispose();
                            });
                    m.body.add(Widgets.row(0, Widgets.glue(), b, Widgets.glue()));
                    m.open(560);
                });
        return v.get() == 0 ? 1 + (int) (Math.random() * 6) : v.get();
    }

    @Override
    public boolean saveFailed(String error) {
        AtomicBoolean retry = new AtomicBoolean();
        onEdt(
                () ->
                        retry.set(
                                confirm(
                                        "Could not save the result",
                                        "The history file could not be written: "
                                                + esc(error)
                                                + ". Close the file if it is open in another"
                                                + " program, then try again.",
                                        "Skip",
                                        "Try again",
                                        false)));
        return retry.get();
    }

    /* ---------- generic boxes ---------- */
    /** Returns true when the right (main) button is pressed. */
    public boolean confirm(
            String title, String html, String noText, String yesText, boolean yesPink) {
        AtomicBoolean yes = new AtomicBoolean();
        Modal m = new Modal(frame, title, Theme.PINK, 38);
        m.body.add(Modal.text(html, Theme.body(18), Theme.INK, 520));
        m.body.add(Box.createVerticalStrut(20));
        Widgets.Ticket no =
                new Widgets.Ticket(noText, Widgets.Ticket.Variant.CREAM, Widgets.Ticket.Size.NORMAL)
                        .onPaper();
        Widgets.Ticket y =
                new Widgets.Ticket(
                        yesText,
                        yesPink ? Widgets.Ticket.Variant.PINK : Widgets.Ticket.Variant.LIME,
                        Widgets.Ticket.Size.NORMAL);
        no.addActionListener(e -> m.dispose());
        y.addActionListener(
                e -> {
                    yes.set(true);
                    m.dispose();
                });
        m.body.add(Widgets.row(10, no, Widgets.glue(), y));
        m.onEscape(m::dispose); // Esc = the left (cancel) button
        m.open(600);
        return yes.get();
    }

    /**
     * Shows a message with an OK button and waits until it is closed (OK or Esc).
     *
     * @param title card title
     * @param html the message (HTML allowed)
     */
    public void info(String title, String html) {
        Modal m = new Modal(frame, title, Theme.PINK, 38);
        m.body.add(Modal.text(html, Theme.body(18), Theme.INK, 520));
        m.body.add(Box.createVerticalStrut(20));
        Widgets.Ticket ok =
                new Widgets.Ticket("OK", Widgets.Ticket.Variant.LIME, Widgets.Ticket.Size.NORMAL);
        ok.addActionListener(e -> m.dispose());
        m.body.add(Widgets.row(0, ok, Widgets.glue()));
        m.onEscape(m::dispose); // Esc = OK
        m.open(600);
    }
}
