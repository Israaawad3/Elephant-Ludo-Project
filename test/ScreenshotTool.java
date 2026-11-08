import Controller.*;
import Model.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;

/**
 * UI check: opens every screen and the main dialogs at several window sizes and saves a PNG of each,
 * so layout problems (cut-off text, overlapping parts, scrolling) can be reviewed without clicking through the game.
 *
 * <p>Run from a build folder that has its own copy of {@code data/} (the results screen appends one game to the history):
 * {@code java -cp bin;test-bin ScreenshotTool <output folder>}</p>
 */
public class ScreenshotTool {
    /** Window sizes to check: the SRS minimum (1280×720), the window's minimum size and a common laptop size. */
    static final int[][] SIZES = {{1280, 720}, {1100, 700}, {1440, 900}};

    static File out;
    static AppController app;

    public static void main(String[] args) throws Exception {
        out = new File(args.length > 0 ? args[0] : "screenshots");
        out.mkdirs();
        GameController.FAST = true;
        app = AppController.get();
        app.start();
        Thread.sleep(1500);

        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        System.out.println("Usable screen area (Java pixels): " + screen.width + "x" + screen.height);
        for (int[] size : SIZES) {
            onEdt(() -> {
                JFrame f = app.frame();
                f.setExtendedState(JFrame.NORMAL);
                f.setMinimumSize(new Dimension(Math.min(size[0], 800), Math.min(size[1], 600)));
                f.setBounds(screen.x, screen.y, size[0], size[1]);
            });
            Thread.sleep(400);
            // name the files after the size the window really got (a small screen can make it smaller than requested)
            final String[] tagHolder = new String[1];
            onEdt(() -> tagHolder[0] = app.frame().getWidth() + "x" + app.frame().getHeight());
            String tag = tagHolder[0];
            System.out.println("Requested " + size[0] + "x" + size[1] + ", window is " + tag);
            screen("home", tag);
            screen("setup", tag);
            screen("rules", tag);
            screen("history", tag);
            screen("login", tag);
            onEdt(() -> app.adminLoggedIn());
            capture("questions", tag);
            onEdt(() -> app.editQuestion(null));
            capture("qform", tag);
            for (Difficulty d : Difficulty.values()) game(d, tag);
            dialogs(tag);
            results(tag);
            onEdt(() -> app.setup().difficulty = Difficulty.EASY);
            screen("setup", tag + "-easy");   // names filled in, Easy note shown
        }
        System.out.println("Screenshots saved to " + out.getAbsolutePath());
        System.exit(0);
    }

    /** Opens a screen by name and saves it. */
    static void screen(String name, String tag) throws Exception {
        onEdt(() -> app.go(name));
        capture(name, tag);
    }

    /** The game shown in the last game screenshot (dialogs and the results screen use it). */
    static GameController ctl;

    /**
     * Starts a 4-player game of the given level and saves the board screen. The game uses a fixed random seed,
     * so the board (special squares, first player) is the same in every run and screenshots can be compared.
     */
    static void game(Difficulty d, String tag) throws Exception {
        onEdt(() -> {
            AppController.Setup s = app.setup();
            s.count = 4;
            s.difficulty = d;
            String[] names = {"Samah", "Habib", "Israa", "Samar"};
            Animal[] animals = {Animal.CAT, Animal.BIRD, Animal.RABBIT, Animal.FROG};
            List<Player> players = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                s.names[i] = names[i];
                players.add(new Player(names[i], animals[i]));
            }
            if (ctl != null) ctl.shutdown();
            Game g = new Game(d, players, new Random(2026));
            ctl = new GameController(g, app.dialogs(), app.bank(), app.history(),
                r -> SwingUtilities.invokeLater(() -> app.frame().showScreen(new View.ResultsPanel(app, r), "Game over")));
            app.frame().showScreen(new View.GamePanel(app, ctl), "Game board");
        });
        capture("game-" + d.csv, tag);
    }

    /** Opens the question, surprise and confirm cards over a running game and saves each. */
    static void dialogs(String tag) throws Exception {
        Question q = app.bank().all().get(0);
        dialog(() -> app.dialogs().askQuestion(q), "dialog-question", tag);
        dialog(() -> app.dialogs().showSurprise("Lose next turn", "Samah will skip the next turn."), "dialog-surprise", tag);
        dialog(() -> app.dialogs().confirm("Leave the game?", "Unfinished games are not saved.", "Stay", "Leave", true), "dialog-confirm", tag);
    }

    /** Ends the running game properly (all but one player finished) and saves the game-over screen. */
    static void results(String tag) throws Exception {
        GameController c = ctl;
        Game g = c.game();
        for (int i = 0; i < g.players.size() - 1; i++) {
            Player p = g.players.get(i);
            Arrays.fill(p.pieces, g.finish());
            g.ranking.add(p);
        }
        c.finish(true);
        Thread.sleep(800);
        capture("results", tag);
    }

    /** Shows a blocking dialog from a helper thread, saves it, then closes it with its first button. */
    static void dialog(Runnable open, String name, String tag) throws Exception {
        Thread t = new Thread(open, "dialog-opener");
        t.setDaemon(true);
        t.start();
        Thread.sleep(700);
        capture(name, tag);
        click(null);                          // the first enabled button (for a question: answer A)
        if (click("CONFIRM")) {               // a question: show the feedback, save it, then continue
            capture(name + "-answered", tag);
            click("CONTINUE");
        }
        t.join(3000);
    }

    /** Clicks the first enabled button of the open card whose text contains {@code text} (any button if null). */
    static boolean click(String text) throws Exception {
        final boolean[] clicked = {false};
        onEdt(() -> {
            Container card = View.Modal.shownCard(app.frame());
            if (card == null) return;
            List<AbstractButton> buttons = new ArrayList<>();
            collectButtons(card, buttons);
            for (AbstractButton b : buttons) {
                if (b.isEnabled() && (text == null || b.getText().toUpperCase().contains(text))) { b.doClick(); clicked[0] = true; return; }
            }
        });
        Thread.sleep(300);
        return clicked[0];
    }

    static void collectButtons(Container c, List<AbstractButton> out) {
        for (Component x : c.getComponents()) {
            if (x instanceof AbstractButton && x.isShowing()) out.add((AbstractButton) x);
            if (x instanceof Container) collectButtons((Container) x, out);
        }
    }

    /** Waits for the window to settle and writes it to {@code <name>-<size>.png}. */
    static void capture(String name, String tag) throws Exception {
        Thread.sleep(500);
        onEdt(() -> {
            JRootPane root = app.frame().getRootPane();
            root.validate();
            BufferedImage img = new BufferedImage(root.getWidth(), root.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            root.paint(g);
            g.dispose();
            try {
                ImageIO.write(img, "png", new File(out, name + "-" + tag + ".png"));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    static void onEdt(Runnable r) throws Exception { SwingUtilities.invokeAndWait(r); }
}
