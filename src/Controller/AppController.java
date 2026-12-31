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
    /** the saved unfinished game (bonus: save and resume), in the same Access database as the questions */
    private final SavedGameStore saves;
    private final Setup setup = new Setup();
    private MainFrame frame;
    private GameController gameCtl; private GameController.GameResult lastResult;
    private boolean adminLogged; private String screen = "home", rulesBack = "home", histFilter = "All", histNameFilter = "", qSearch = "", qLevel = "All levels";
    private Integer editingId;

    private AppController() {
        java.nio.file.Path data = DataPaths.dataDir();
        bank = new QuestionBank(data.resolve("questions.accdb"));
        saves = new SavedGameStore(data.resolve("questions.accdb"));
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
    /**
     * Personal records of a finished game (bonus), found by comparing it with the earlier games in the history file.
     * @param game the finished game, as saved to the history
     * @return the records, most special first; empty if there are none or the history file cannot be read
     */
    public List<PersonalRecords.Record> personalRecords(HistoryRecord game) {
        HistoryRepository.LoadResult loaded = history.load();
        return loaded.readError != null ? List.of() : PersonalRecords.forGame(loaded.records, game);
    }
    /** @return the administrator account */
    public AdminAccount admin() { return admin; }
    /** The recording of the last started game (bonus: game replay), or null before the first game. */
    private GameRecording recording;
    /** @return the recording of the last started game, or null */
    public GameRecording recording() { return recording; }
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
    private static final Map<String, String> CRUMBS = Map.ofEntries(Map.entry("home", "Main menu"), Map.entry("setup", "New game"), Map.entry("game", "Game board"), Map.entry("results", "Game over"), Map.entry("replay", "Game over › Replay"),
        Map.entry("history", "Game history"), Map.entry("stats", "Statistics"), Map.entry("practice", "Practice questions"), Map.entry("rules", "Game rules"),
        Map.entry("login", "Question management › Administrator login"), Map.entry("questions", "Question management › Question bank"), Map.entry("qform", "Question management › Add / edit question"));

    /**
     * Shows a screen. Leaving the question management screens ends the administrator session (FR-AUT-05),
     * and the management screens show the login screen unless the administrator is logged in (FR-MNU-02).
     * @param s the screen: home, setup, game, results, replay, history, stats, practice, rules, login, questions or qform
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
            case "replay": v = new ReplayPanel(this, recording); break;   // bonus: game replay
            case "history": v = new HistoryPanel(this); break;
            case "stats": v = new StatsPanel(this); break;
            case "practice": v = new PracticePanel(this); break;   // bonus: practice mode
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
        recording = new GameRecording(game);   // bonus: game replay
        if (gameCtl != null) gameCtl.shutdown();
        gameCtl = new GameController(game, frame.dialogs(), bank, history, r -> SwingUtilities.invokeLater(() -> { lastResult = r; go("results"); }));
        go("game");
        gameCtl.checkInitialBot();  // auto-start if the first player is a bot
    }
    /* ---------- save and resume (bonus) ---------- */
    /** @return the saved unfinished game, or null if there is none */
    public SavedGameStore.Saved savedGame() { return saves.load(); }

    /**
     * Saves the running game in the database and returns to the main menu, where it can be continued later.
     * The game is not written to the history (it is not finished).
     * @return null if the game was saved, otherwise the reason it could not be saved
     */
    public String saveAndLeave() {
        if (gameCtl == null) return "No game is running.";
        Game.Phase phase = gameCtl.savablePhase();
        if (phase == null) return "The game can be saved when it waits for a roll or a move – try again in a moment.";
        try {
            saves.save(GameSnapshot.write(gameCtl.game(), phase));
        } catch (Exception e) {
            return "The game could not be saved: " + e.getMessage() + " (is the database open in Access?)";
        }
        leaveGame();
        frame.toast("Game saved – continue it from the main menu", false);
        return null;
    }

    /**
     * Continues the saved game: reads it, removes it from the database (so it cannot be continued twice) and opens
     * the game screen in the phase it was saved in. A saved game that cannot be read is removed with a message.
     */
    public void continueSaved() {
        SavedGameStore.Saved s = saves.load();
        if (s == null) { frame.toast("There is no saved game", true); go("home"); return; }
        GameSnapshot.Restored r;
        try {
            r = GameSnapshot.read(s.snapshot);
        } catch (RuntimeException e) {
            try { saves.delete(); } catch (Exception ignored) { }
            dialogs().info("Saved game removed", "The saved game could not be read and was removed: " + String.valueOf(e.getMessage()).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"));
            go("home");
            return;
        }
        try {
            saves.delete();
        } catch (Exception e) {
            dialogs().info("Cannot continue", "The saved game could not be removed from the database, so it is not continued (it would be saved to the history twice). Close the database in Access and try again.");
            return;
        }
        if (gameCtl != null) gameCtl.shutdown();
        recording = new GameRecording(r.game);   // bonus: game replay
        ContinuedSetup.fill(r.game, setup);   // Play again: the same players as in the continued game
        gameCtl = new GameController(r.game, frame.dialogs(), bank, history, res -> SwingUtilities.invokeLater(() -> { lastResult = res; go("results"); }));
        go("game");
        gameCtl.resume(r.phase);
        frame.toast("Saved game continued", false);
    }

    /** Stops the running game without saving it and returns to the main menu. */
    public void leaveGame() { if (gameCtl != null) gameCtl.shutdown(); gameCtl = null; go("home"); }
    /** @return the controller of the running game, or null if no game is running */
    public GameController gameController() { return gameCtl; }

    /** Asks for confirmation and closes the application; warns that an unfinished game is not saved (FR-MNU-03). */
    public void exitRequested() {
        boolean inGame = screen.equals("game") && gameCtl != null && gameCtl.game().phase != Game.Phase.OVER;
        if (dialogs().confirm("Exit Ludo?", inGame ? "The current game is not finished and will not be saved (use Save & leave in the pause menu to keep it)." : "Your game history and questions are saved in the data folder.", "Cancel", "Exit", true)) {
            frame.dispose(); System.exit(0);
        }
    }
}
