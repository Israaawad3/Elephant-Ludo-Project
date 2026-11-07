import Controller.*;
import Model.*;
import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/** Plays complete games through the real window: buttons, background thread and dialogs. */
public class GuiPlayTest {
    static <T> T find(Container c, Class<T> cls, String text) {
        for (Component x : c.getComponents()) {
            if (cls.isInstance(x) && (text == null || (x instanceof AbstractButton && ((AbstractButton) x).getText().toUpperCase().contains(text)))) return cls.cast(x);
            if (x instanceof Container) { T r = find((Container) x, cls, text); if (r != null) return r; }
        }
        return null;
    }
    public static void main(String[] a) throws Exception {
        GameController.FAST = true;
        AppController app = AppController.get(); app.start(); Thread.sleep(1500);
        Random r = new Random(); int qs = 0, ss = 0;
        for (Difficulty d : new Difficulty[]{Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD}) {
            SwingUtilities.invokeAndWait(() -> { AppController.Setup s = app.setup(); s.count = d == Difficulty.EASY ? 2 : d == Difficulty.MEDIUM ? 3 : 4;
                for (int i = 0; i < 4; i++) s.names[i] = "P" + i; s.difficulty = d; app.go("setup"); });
            SwingUtilities.invokeAndWait(() -> find(app.frame().getContentPane(), JButton.class, "LET'S PLAY").doClick());
            Thread.sleep(300);
            long t0 = System.currentTimeMillis();
            while (System.currentTimeMillis() - t0 < 240000) {
                GameController c = app.gameController(); if (c == null) break; Game g = c.game();
                if (g.phase == Game.Phase.OVER) break;
                // a dialog open?
                final int[] kind = {0};
                SwingUtilities.invokeAndWait(() -> {
                    Container cp = View.Modal.shownCard(app.frame());
                    if (cp != null) {
                        List<JButton> opts = new ArrayList<>(); collect(cp, opts);
                        JButton confirm = find(cp, JButton.class, "CONFIRM"), cont = find(cp, JButton.class, "CONTINUE"), ok = find(cp, JButton.class, "OK"),
                            roll = find(cp, JButton.class, "ROLL DICE"), choose = find(cp, JButton.class, "CHOOSE THE PIECE");
                        if (confirm != null) { opts.get(r.nextInt(4)).doClick(); confirm.doClick(); kind[0] = 1; }
                        else if (cont != null) cont.doClick();
                        else if (roll != null) roll.doClick();
                        else if (choose != null) choose.doClick();
                        else if (ok != null) { ok.doClick(); kind[0] = 2; }
                        else { JButton any = find(cp, JButton.class, null); if (any != null) any.doClick(); }
                        return;
                    }
                    if (g.phase == Game.Phase.ROLL) c.rollClicked();
                    else if (g.phase == Game.Phase.NO_MOVE) c.passClicked();
                    else if (g.phase == Game.Phase.MOVE) { List<Integer> ks = new ArrayList<>(g.moves.keySet()); if (!ks.isEmpty()) c.pieceClicked(g.current(), ks.get(r.nextInt(ks.size()))); }
                    else if (g.phase == Game.Phase.CHOOSE) c.pieceClicked(g.chooserPlayer, g.chooserPieces.get(0));
                });
                if (kind[0] == 1) qs++; if (kind[0] == 2) ss++;
                Thread.sleep(2);
            }
            Thread.sleep(800);
            final String[] scr = {""};
            SwingUtilities.invokeAndWait(() -> scr[0] = find(app.frame().getContentPane(), JButton.class, "PLAY AGAIN") != null ? "results" : "?");
            System.out.println(d.label + ": reached " + scr[0] + " (questions answered so far " + qs + ", surprise boxes " + ss + ")");
        }
        HistoryRepository.LoadResult h = app.history().load();
        System.out.println("history rows: " + h.records.size() + ", invalid: " + h.invalidRows);
        System.exit(0);
    }
    static void collect(Container c, List<JButton> out) { for (Component x : c.getComponents()) { if (x.getClass().getName().contains("Option")) out.add((JButton) x); if (x instanceof Container) collect((Container) x, out); } }
}
