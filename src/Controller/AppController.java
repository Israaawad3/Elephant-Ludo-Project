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
    public static synchronized AppController get() { if (instance == null) instance = new AppController(); return instance; }

    private final QuestionBank bank; private final HistoryRepository history; private final AdminAccount admin;
    private final Setup setup = new Setup();
    private MainFrame frame;
    private GameController gameCtl; private GameController.GameResult lastResult;
    private boolean adminLogged; private String screen = "home", rulesBack = "home", histFilter = "All", qSearch = "", qLevel = "All levels";
    private Integer editingId;

    private AppController() {
        java.nio.file.Path data = DataPaths.dataDir();
        bank = new QuestionBank(data.resolve("questions.dat"));
        history = new HistoryRepository(data.resolve(DataPaths.HISTORY_FILE));
        admin = new AdminAccount(data.resolve("admin.dat"));
    }

    /** Setup screen state and its validation (FR-SET-01…05). */
    public static class Setup {
        public int count = 4; public Difficulty difficulty = Difficulty.MEDIUM;
        public final String[] names = {"", "", "", ""};
        public final Animal[] animals = {Animal.CAT, Animal.BIRD, Animal.RABBIT, Animal.FROG};
        public final boolean[] touched = new boolean[4];
        public String nameError(int i) {
            String n = names[i], t = n.trim();
            if (t.isEmpty()) return "Enter a name (1–15 characters).";
            if (n.length() > 15) return "Maximum 15 characters.";
            if (n.contains(",")) return "Commas are not allowed.";
            for (int j = 0; j < i; j++) if (names[j].trim().equalsIgnoreCase(t)) return "This name is already used.";
            return "";
        }
        public boolean valid() {
            Set<Animal> set = new HashSet<>();
            for (int i = 0; i < count; i++) { if (!nameError(i).isEmpty()) return false; set.add(animals[i]); }
            return set.size() == count;
        }
    }

    public void start() { SwingUtilities.invokeLater(() -> { frame = new MainFrame(this); go("home"); frame.setVisible(true); }); }

    /* ---------- accessors used by the view ---------- */
    public MainFrame frame() { return frame; }
    public GameDialogs dialogs() { return frame.dialogs(); }
    public QuestionBank bank() { return bank; }
    public HistoryRepository history() { return history; }
    public AdminAccount admin() { return admin; }
    public Setup setup() { return setup; }
    public String historyFilter() { return histFilter; }
    public void setHistoryFilter(String f) { histFilter = f; }
    public String qSearch() { return qSearch; } public String qLevel() { return qLevel; }
    public void setQFilter(String s, String l) { qSearch = s; qLevel = l; }

    /* ---------- navigation ---------- */
    private static final Map<String, String> CRUMBS = Map.of("home", "Main menu", "setup", "New game", "game", "Game board", "results", "Game over", "history", "Game history",
        "rules", "Game rules", "login", "Question management › Administrator login", "questions", "Question management › Question bank", "qform", "Question management › Add / edit question");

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
    public void showRules(String back) { rulesBack = back; go("rules"); }
    public void rulesBack() { go(rulesBack); }
    public void adminLoggedIn() { adminLogged = true; screen = "questions"; go("questions"); frame.toast("Logged in as administrator", false); }
    public void editQuestion(Integer id) { editingId = id; go("qform"); }

    /* ---------- game ---------- */
    public void startGame() {
        List<Player> ps = new ArrayList<>();
        for (int i = 0; i < setup.count; i++) ps.add(new Player(setup.names[i].trim(), setup.animals[i]));
        Game game = new Game(setup.difficulty, ps, new Random());
        if (gameCtl != null) gameCtl.shutdown();
        gameCtl = new GameController(game, frame.dialogs(), bank, history, r -> SwingUtilities.invokeLater(() -> { lastResult = r; go("results"); }));
        go("game");
    }
    public void leaveGame() { if (gameCtl != null) gameCtl.shutdown(); gameCtl = null; go("home"); }
    public GameController gameController() { return gameCtl; }

    public void exitRequested() {
        boolean inGame = screen.equals("game") && gameCtl != null && gameCtl.game().phase != Game.Phase.OVER;
        if (dialogs().confirm("Exit Ludo?", inGame ? "The current game is not finished and will not be saved." : "Your game history and questions are saved in the data folder.", "Cancel", "Exit", true)) {
            frame.dispose(); System.exit(0);
        }
    }
}
