import Controller.*;
import Model.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Checks the Esc key on the in-window dialog cards:
 * Esc closes confirm / info / surprise cards (as Cancel or OK), but never skips a question.
 * On a question, A–D / 1–4 (also keypad and Hebrew layout) choose the answer and Enter confirms and continues.
 * Needs a display. Run: {@code java -cp bin;test-bin DialogKeyTest}
 */
public class DialogKeyTest {
    static int pass = 0, fail = 0;
    static AppController app;

    static void check(boolean ok, String what) {
        if (ok) pass++; else fail++;
        System.out.println((ok ? "PASS " : "FAIL ") + what);
    }

    public static void main(String[] args) throws Exception {
        app = AppController.get();
        app.start();
        Thread.sleep(1500);

        // a confirm box: Esc must close it and answer "no" (the cancel button)
        AtomicReference<Boolean> answer = new AtomicReference<>();
        Thread t = open(() -> answer.set(app.dialogs().confirm("Leave the game?", "Unfinished games are not saved.", "Stay", "Leave", true)));
        check(cardOpen(), "confirm card is shown");
        pressEscape();
        t.join(2000);
        check(!cardOpen() && Boolean.FALSE.equals(answer.get()), "Esc closes the confirm card and chooses Cancel/Stay");

        // an info box: Esc = OK
        t = open(() -> app.dialogs().info("Saved", "The question was saved."));
        pressEscape();
        t.join(2000);
        check(!cardOpen() && !t.isAlive(), "Esc closes the info card");

        // a surprise card: Esc = OK
        t = open(() -> app.dialogs().showSurprise("Lose next turn", "Samah will skip the next turn."));
        pressEscape();
        t.join(2000);
        check(!cardOpen() && !t.isAlive(), "Esc closes the surprise card");

        // the "Change password" card: Esc = Cancel, even while the player is typing in a password field
        SwingUtilities.invokeAndWait(() -> app.adminLoggedIn());
        Thread.sleep(700);
        t = open(() -> {
            try {
                SwingUtilities.invokeAndWait(() -> findButton(app.frame().getContentPane(), "CHANGE PASSWORD").doClick());
            } catch (Exception e) { e.printStackTrace(); }
        });
        check(cardOpen(), "change-password card is shown");
        SwingUtilities.invokeAndWait(() -> {
            JPasswordField f = findPasswordField(View.Modal.shownCard(app.frame()));
            f.requestFocusInWindow();
            f.setText("abc");
        });
        Thread.sleep(200);
        pressEscape();
        check(!cardOpen(), "Esc closes the change-password card (Cancel)");
        SwingUtilities.invokeAndWait(() -> app.go("home"));
        Thread.sleep(500);

        // a question: Esc must NOT close it – the player has to answer
        Question q = app.bank().all().get(0);
        t = open(() -> app.dialogs().askQuestion(q));
        pressEscape();
        Thread.sleep(300);
        check(cardOpen() && t.isAlive(), "Esc does not skip a question");
        questionKeys(t, q);

        System.out.println();
        System.out.println(pass + " passed, " + fail + " failed");
        System.exit(fail == 0 ? 0 : 1);
    }

    /** Bonus: the whole question card with the keyboard. Starts with the open, unanswered question {@code q}. */
    static void questionKeys(Thread t, Question q) throws Exception {
        final int none = KeyEvent.VK_UNDEFINED; final char no = KeyEvent.CHAR_UNDEFINED;
        tap(KeyEvent.VK_ENTER, '\n', 0);
        check(!answered(), "Enter does nothing before an answer is chosen");
        int[] codes = {KeyEvent.VK_A, KeyEvent.VK_B, KeyEvent.VK_C, KeyEvent.VK_D};
        for (int i = 0; i < 4; i++) { tap(codes[i], (char) ('a' + i), 0); check(selected() == i && !answered(), "key " + (char) ('A' + i) + " chooses the answer without confirming it"); }
        for (int i = 0; i < 4; i++) { tap(KeyEvent.VK_1 + i, (char) ('1' + i), 0); check(selected() == i, "key " + (i + 1) + " chooses the answer"); }
        for (int i = 0; i < 4; i++) { tap(KeyEvent.VK_NUMPAD1 + i, (char) ('1' + i), 0); check(selected() == i, "numeric keypad " + (i + 1) + " chooses the answer"); }
        char[] hebrew = {'\u05E9', '\u05E0', '\u05D1', '\u05D2'};
        for (int i = 0; i < 4; i++) { tap(KeyEvent.getExtendedKeyCodeForChar(hebrew[i]), hebrew[i], 0); check(selected() == i, "Hebrew layout: the " + (char) ('A' + i) + " key chooses the answer"); }
        tap(KeyEvent.VK_A, 'A', KeyEvent.SHIFT_DOWN_MASK);
        check(selected() == 0, "Shift + A also works");
        tap(KeyEvent.VK_C, 'c', KeyEvent.META_DOWN_MASK); tap(KeyEvent.VK_C, (char) 3, KeyEvent.CTRL_DOWN_MASK);
        check(selected() == 0, "Cmd + C and Ctrl + C are not the letter C");
        tap(KeyEvent.VK_E, 'e', 0); tap(KeyEvent.VK_5, '5', 0); tap(KeyEvent.VK_R, 'r', 0); tap(KeyEvent.VK_P, 'p', 0); tap(KeyEvent.VK_H, 'h', 0);
        check(selected() == 0 && cardOpen() && !answered(), "E, 5, R, P and H do nothing on a question");

        // closing the window over a question: "Exit Ludo?" is on top, and Cancel brings the question back
        SwingUtilities.invokeLater(() -> app.exitRequested());
        Thread.sleep(700);
        send(KeyEvent.KEY_PRESSED, KeyEvent.VK_B, 'b', 0);
        check(options().isEmpty(), "the exit card covers the question");
        pressEscape();
        check(cardOpen() && t.isAlive() && selected() == 0, "Cancel brings the question back, and keys did not reach it meanwhile");

        // holding Enter down confirms once and does not skip the explanation
        tap(KeyEvent.VK_1 + q.correct, (char) ('1' + q.correct), 0);
        for (int i = 0; i < 12; i++) { send(KeyEvent.KEY_PRESSED, KeyEvent.VK_ENTER, '\n', 0); Thread.sleep(80); }
        check(cardOpen() && answered(), "Enter confirms; holding it down does not skip the explanation");
        send(KeyEvent.KEY_RELEASED, KeyEvent.VK_ENTER, '\n', 0);
        tap(KeyEvent.VK_1 + (q.correct + 1) % 4, (char) ('1' + (q.correct + 1) % 4), 0);
        check(selected() == q.correct, "the answer cannot be changed after Confirm");
        Thread.sleep(200);
        tap(KeyEvent.VK_ENTER, '\n', 0);
        t.join(2000);
        check(!cardOpen() && !t.isAlive(), "a new Enter continues the game");

        // the result reaches the game: right and wrong
        for (int k : new int[]{q.correct, (q.correct + 1) % 4}) {
            AtomicReference<Boolean> r = new AtomicReference<>();
            t = open(() -> r.set(app.dialogs().askQuestion(q)));
            tap(codes[k], (char) ('a' + k), 0); tap(KeyEvent.VK_ENTER, '\n', 0); tap(KeyEvent.VK_ENTER, '\n', 0);
            check(cardOpen(), "a double Enter does not skip the explanation");
            Thread.sleep(700); tap(KeyEvent.VK_ENTER, '\n', 0); t.join(2000);
            check(r.get() != null && r.get() == (k == q.correct), "keyboard answer counts as " + (k == q.correct ? "right" : "wrong"));
        }

        // time limit: the time runs out with an answer chosen but not confirmed
        AtomicReference<Boolean> late = new AtomicReference<>();
        t = open(() -> late.set(app.dialogs().askQuestion(q, 2)));
        tap(codes[q.correct], (char) ('a' + q.correct), 0);
        for (int i = 0; i < 60 && !answered(); i++) Thread.sleep(50);
        tap(KeyEvent.VK_ENTER, '\n', 0);
        check(cardOpen() && answered(), "Enter just after the time ran out does not skip the explanation");
        Thread.sleep(700); tap(KeyEvent.VK_ENTER, '\n', 0); t.join(2000);
        check(Boolean.FALSE.equals(late.get()) && !cardOpen(), "time up counts as wrong, then Enter continues");

        // time runs out while the player is in another window: back in the game, Enter must work at once
        t = open(() -> app.dialogs().askQuestion(q, 1));
        for (int i = 0; i < 60 && !answered(); i++) Thread.sleep(50);
        SwingUtilities.invokeAndWait(() -> app.frame().toFront());
        Thread.sleep(700);
        boolean[] active = {false}, onCard = {false};
        SwingUtilities.invokeAndWait(() -> { active[0] = app.frame().isFocused(); KeyboardFocusManager.getCurrentKeyboardFocusManager().clearFocusOwner(); });
        Thread.sleep(200);
        SwingUtilities.invokeAndWait(() -> { for (java.awt.event.WindowFocusListener l : app.frame().getWindowFocusListeners()) l.windowGainedFocus(new java.awt.event.WindowEvent(app.frame(), java.awt.event.WindowEvent.WINDOW_GAINED_FOCUS)); });
        Thread.sleep(300);
        SwingUtilities.invokeAndWait(() -> { Component f = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner(); onCard[0] = f instanceof AbstractButton && "CONTINUE".equals(((AbstractButton) f).getText()); });
        if (active[0]) check(onCard[0], "back from another window, the focus is on Continue"); else System.out.println("SKIP focus check: the game window is not the active one");
        tap(KeyEvent.VK_ENTER, '\n', 0); t.join(2000);
        check(!cardOpen(), "and Enter continues");
        check(View.GameDialogs.answerKey(none, no) == -1, "a key without a character is ignored");
    }

    /** One full key press: pressed, typed, released. */
    static void tap(int code, char ch, int mods) throws Exception {
        send(KeyEvent.KEY_PRESSED, code, ch, mods);
        if (ch != KeyEvent.CHAR_UNDEFINED) send(KeyEvent.KEY_TYPED, KeyEvent.VK_UNDEFINED, ch, mods);
        send(KeyEvent.KEY_RELEASED, code, ch, mods);
        Thread.sleep(90);
    }

    static void send(int id, int code, char ch, int mods) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Component target = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            Container card = View.Modal.shownCard(app.frame());
            if (target == null && card != null) target = firstButton(card);
            if (target != null) target.dispatchEvent(new KeyEvent(target, id, System.currentTimeMillis(), mods, code, ch));
        });
    }

    /** @return the answer buttons of the card on top (empty if it is not a question) */
    static java.util.List<JButton> options() throws Exception {
        java.util.List<JButton> out = new java.util.ArrayList<>();
        SwingUtilities.invokeAndWait(() -> { Container c = View.Modal.shownCard(app.frame()); if (c != null) collect(c, out); });
        return out;
    }

    static void collect(Container c, java.util.List<JButton> out) {
        for (Component x : c.getComponents()) {
            if (x.getClass().getName().endsWith("$Option")) out.add((JButton) x);
            else if (x instanceof Container) collect((Container) x, out);
        }
    }

    /** @return the index of the chosen answer, or -1 */
    static int selected() throws Exception {
        java.util.List<JButton> o = options();
        for (int i = 0; i < o.size(); i++) {
            java.lang.reflect.Field f = o.get(i).getClass().getDeclaredField("sel");
            f.setAccessible(true);
            if (f.getBoolean(o.get(i))) return i;
        }
        return -1;
    }

    /** @return true if the answer is shown (the button says CONTINUE) */
    static boolean answered() throws Exception {
        boolean[] r = {false};
        SwingUtilities.invokeAndWait(() -> { Container c = View.Modal.shownCard(app.frame()); r[0] = c != null && findButton(c, "CONTINUE") != null; });
        return r[0];
    }

    /** Opens a (blocking) dialog from a helper thread, like the game flow does. */
    static Thread open(Runnable dialog) throws InterruptedException {
        Thread t = new Thread(dialog, "dialog-opener");
        t.setDaemon(true);
        t.start();
        Thread.sleep(700);
        return t;
    }

    static boolean cardOpen() throws Exception {
        boolean[] open = {false};
        SwingUtilities.invokeAndWait(() -> open[0] = View.Modal.shownCard(app.frame()) != null);
        return open[0];
    }

    /** Sends an Esc key press to the focused part of the open card (or its first button if nothing has focus). */
    static void pressEscape() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Container card = View.Modal.shownCard(app.frame());
            if (card == null) return;
            Component target = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            if (target == null || !SwingUtilities.isDescendingFrom(target, card)) target = firstButton(card);
            if (target == null) return;
            target.dispatchEvent(new KeyEvent(target, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, KeyEvent.VK_ESCAPE, KeyEvent.CHAR_UNDEFINED));
        });
        Thread.sleep(300);
    }

    /** @return the button with this text inside {@code c}, or null */
    static AbstractButton findButton(Container c, String text) {
        for (Component x : c.getComponents()) {
            if (x instanceof AbstractButton && text.equals(((AbstractButton) x).getText())) return (AbstractButton) x;
            if (x instanceof Container) { AbstractButton r = findButton((Container) x, text); if (r != null) return r; }
        }
        return null;
    }

    /** @return the first password field inside {@code c}, or null */
    static JPasswordField findPasswordField(Container c) {
        for (Component x : c.getComponents()) {
            if (x instanceof JPasswordField) return (JPasswordField) x;
            if (x instanceof Container) { JPasswordField r = findPasswordField((Container) x); if (r != null) return r; }
        }
        return null;
    }

    static Component firstButton(Container c) {
        for (Component x : c.getComponents()) {
            if (x instanceof AbstractButton && x.isShowing() && x.isEnabled() && x.isFocusable()) return x;
            if (x instanceof Container) { Component r = firstButton((Container) x); if (r != null) return r; }
        }
        return null;
    }
}
