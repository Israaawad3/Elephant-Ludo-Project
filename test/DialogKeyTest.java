import Controller.*;
import Model.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Checks the Esc key on the in-window dialog cards:
 * Esc closes confirm / info / surprise cards (as Cancel or OK), but never skips a question.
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

        System.out.println();
        System.out.println(pass + " passed, " + fail + " failed");
        System.exit(fail == 0 ? 0 : 1);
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
            if (x instanceof AbstractButton && x.isShowing()) return x;
            if (x instanceof Container) { Component r = firstButton((Container) x); if (r != null) return r; }
        }
        return null;
    }
}
