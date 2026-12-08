package Controller;

import Model.*;
import View.*;
import javax.swing.*;
import java.util.*;

/**
 * Singleton application controller: owns the models (question bank, history, admin account),
 * the setup state and the navigation between screens (MVC – Controller).
 */
public final class AppController {
    private static AppController instance;
    /** @return the single application controller, created on first use (Singleton) */
    public static synchronized AppController get() { if (instance == null) instance = new AppController(); return instance; }

    private final QuestionBank bank; private final HistoryRepository history; private final AdminAccount admin;
    private final Setup setup = new Setup();
    private MainFrame frame;
    private GameController gameCtl; private GameController.GameResult lastResult;
    private boolean adminLogged; private String screen = "home", rulesBack = "home", histFilter = "All", histNameFilter = "", qSearch = "", qLevel = "All levels";
    private Integer editingId;

    private AppController() {
        java.nio.file.Path data = DataPaths.dataDir();
        bank = new QuestionBank(data.resolve("questions.accdb"));
        history = new HistoryRepository(data.resolve(DataPaths.HISTORY_FILE));
        try {
            history.createIfMissing();   // NFR-12: recreate a missing history file with the template header
        } catch (java.io.IOException e) {
            // not fatal (NFR-10): the History screen reports the missing file and saving a game tries again
        }
        admin = new AdminAccount(data.resolve("admin.dat"));
    }

    /** Setup screen state: the choices and rules from {@link GameSetup}, plus which name fields the user has edited. */
    public static class Setup extends GameSetup {
        public final boolean[] touched = new boolean[MAX_PLAYERS];
    }

    /** Opens the main window on the Swing event thread and shows the main menu. */
    public void start() { SwingUtilities.invokeLater(() -> { frame = new MainFrame(this); go("home"); frame.setVisible(true); }); }

    /* ---------- accessors used by the view ---------- */
    /** @return the main window */
    public MainFrame frame() { return frame; }
    /** @return the dialogs of the main window (they also implement {@link GameUI}) */
    public GameDialogs dialogs() { return frame.dialogs(); }
    /** @return the question bank */
    public QuestionBank bank() { return bank; }
    /** @return the game history (CSV file) */
    public HistoryRepository history() { return history; }
    /** @return the administrator account */
    public AdminAccount admin() { return admin; }
    /** @return the choices of the setup screen */
    public Setup setup() { return setup; }
    /** @return the difficulty filter last chosen on the history screen */
    public String historyFilter() { return histFilter; }
    /** @param f the difficulty filter chosen on the history screen */
    public void setHistoryFilter(String f) { histFilter = f; }
    public String historyNameFilter() { return histNameFilter; }
    public void setHistoryNameFilter(String f) { histNameFilter = f; }
    /** @return the search text last used on the question bank screen */
    public String qSearch() { return qSearch; }
    /** @return the level filter last used on the question bank screen */
    public String qLevel() { return qLevel; }
    /**
     * Remembers the filters of the question bank screen.
     * @param s the search text
     * @param l the level filter
     */
    public void setQFilter(String s, String l) { qSearch = s; qLevel = l; }

    /* ---------- navigation ---------- */
    private static final Map<String, String> CRUMBS = Map.of("home", "Main menu", "setup", "New game", "game", "Game board", "results", "Game over", "history", "Game history",
        "rules", "Game rules", "login", "Question management › Administrator login", "questions", "Question management › Question bank", "qform", "Question management › Add / edit question");

    /**
     * Shows a screen. Leaving the question management screens ends the administrator session (FR-AUT-05),
     * and the management screens show the login screen unless the administrator is logged in (FR-MNU-02).
     * @param s the screen: home, setup, game, results, history, rules, login, questions or qform
     */
    public void go(String s) {
        boolean inAdmin = s.equals("questions") || s.equals("qform");
        boolean wasAdmin = adminLogged && (screen.equals("questions") || screen.equals("qform"));
        if (adminLogged && !inAdmin) adminLogged = false;                    // FR-AUT-05: leaving the management screens ends the session
        if (inAdmin && !adminLogged) s = "login";
        screen = s;
        JComponent v;
        switch (s) {
            case "setup": v = new SetupPanel(this); break;
            case "game": v = new GamePanel(this, gameCtl); break;
            case "results": v = new ResultsPanel(this, lastResult); break;
            case "history": v = new HistoryPanel(this); break;
            case "rules": v = new RulesPanel(this); break;
            case "login": v = new LoginPanel(this); break;
            case "questions": v = new QuestionsPanel(this); break;
            case "qform": v = new QuestionFormPanel(this, editingId); break;
            default: v = new HomePanel(this);
        }
        frame.showScreen(v, CRUMBS.getOrDefault(s, ""));
        if (wasAdmin && !adminLogged) frame.toast("Administrator session ended", false);
    }
    /**
     * Shows the game rules.
     * @param back the screen to return to when the rules are closed
     */
    public void showRules(String back) { rulesBack = back; go("rules"); }
    /** Leaves the rules screen and returns to the screen it was opened from. */
    public void rulesBack() { go(rulesBack); }
    /** Starts the administrator session after a successful login and opens the question bank. */
    public void adminLoggedIn() { adminLogged = true; screen = "questions"; go("questions"); frame.toast("Logged in as administrator", false); }
    /**
     * Opens the add / edit question form.
     * @param id the id of the question to edit, or null to add a new question
     */
    public void editQuestion(Integer id) { editingId = id; go("qform"); }

    /* ---------- game ---------- */
    /** Starts a new game with the setup choices and opens the game screen. */
    public void startGame() {
        Game game = new Game(setup.difficulty, setup.players(), new Random());
        game.turnSeconds = setup.turnSeconds; game.questionSeconds = setup.questionSeconds;   // optional timers (bonus)
        if (gameCtl != null) gameCtl.shutdown();
        gameCtl = new GameController(game, frame.dialogs(), bank, history, r -> SwingUtilities.invokeLater(() -> { lastResult = r; go("results"); }));
        go("game");
        gameCtl.checkInitialBot();  // auto-start if the first player is a bot
    }
    /** Stops the running game without saving it and returns to the main menu. */
    public void leaveGame() { if (gameCtl != null) gameCtl.shutdown(); gameCtl = null; go("home"); }
    /** @return the controller of the running game, or null if no game is running */
    public GameController gameController() { return gameCtl; }

    /** Asks for confirmation and closes the application; warns that an unfinished game is not saved (FR-MNU-03). */
    public void exitRequested() {
        boolean inGame = screen.equals("game") && gameCtl != null && gameCtl.game().phase != Game.Phase.OVER;
        if (dialogs().confirm("Exit Ludo?", inGame ? "The current game is not finished and will not be saved." : "Your game history and questions are saved in the data folder.", "Cancel", "Exit", true)) {
            frame.dispose(); System.exit(0);
        }
    }
}
