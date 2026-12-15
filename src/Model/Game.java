package Model;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The state of one game and the pure board rules (legal moves, captures, Double Blocks).
 * The turn flow (rolling, moving, questions, surprises) is driven by Controller.GameController.
 * <p>
 * Observer pattern – Subject: {@link GameObserver}s register with {@link #addObserver} and are told
 * about every change with a {@link GameEvent}. The game does not know who its observers are
 * (the board, the side panel, the history saver …), so the Model never depends on the View.
 */
public class Game {
    /**
     * What the game is waiting for: a roll, a piece to move, a pass when no move exists,
     * a choice of an opponent's piece, the game flow to finish an action, or nothing (game over).
     */
    public enum Phase { ROLL, MOVE, NO_MOVE, CHOOSE, BUSY, OVER }

    public final Difficulty difficulty;
    public final Board board;
    public final List<Player> players;
    public final List<Player> ranking = new ArrayList<>();
    public final Random random;
    private final List<String> log = new ArrayList<>();
    /** Observer pattern – the registered observers. Thread-safe: observers are added on the Swing thread
     *  and notified from the game-flow thread; an observer may also unregister while it is being notified. */
    private final List<GameObserver> observers = new CopyOnWriteArrayList<>();
    public final Map<Difficulty, Set<Integer>> usedQuestions = new EnumMap<>(Difficulty.class);

    public int turn;
    public Phase phase = Phase.ROLL;
    public Integer roll, boost, steps;          // null = no roll shown
    public String multiplierName;               // die shown next to the regular die
    public boolean rolled, ultraRoll, extraUltra, endTurn;
    public int sixes;
    /** Extra rolls earned by a 6 that are still owed because an extra UltraBoost roll came first (staff answer: the UltraBoost roll is separate). */
    public int pendingSixRolls;
    public Map<Integer, Move> moves = new LinkedHashMap<>();
    /** opponent pieces that may be chosen during the "move an opponent" surprise */
    public Player chooserPlayer; public List<Integer> chooserPieces = new ArrayList<>();
    public long startMillis;
    /** Optional timers (bonus): seconds a human player has for a turn and for a question; 0 = no limit. */
    public int turnSeconds, questionSeconds;
    /** Seconds left in the current turn of a human player, or −1 when the turn timer is not counting (shown by the view). */
    public volatile int turnSecondsLeft = -1;
    /** when the pause menu was opened, 0 when running; volatile because the bot thread reads it */
    public volatile long pausedAt;
    private String msg = "", lastLogged = null;

    /**
     * Starts a new game: builds the board of the level, orders the players clockwise by castle and
     * chooses the first player at random (FR-SET-06).
     * @param d the difficulty level
     * @param chosen the players (2–4)
     * @param random the random generator for the board and the dice
     */
    public Game(Difficulty d, List<Player> chosen, Random random) {
        this.difficulty = d; this.random = random;
        this.board = d.boardCreator().create(random);                     // Factory Method: the level's creator builds its board
        List<Player> ps = new ArrayList<>(chosen);
        ps.sort(Comparator.comparingInt(p -> p.animal.boardIndex()));      // FR-SET-06: clockwise by castle
        this.players = Collections.unmodifiableList(ps);
        this.turn = random.nextInt(ps.size());                              // FR-SET-06: random first player
        for (Difficulty l : Difficulty.values()) usedQuestions.put(l, new HashSet<>());
        this.startMillis = System.currentTimeMillis();
        say(current().name + " was chosen at random to start. Press \"Roll dice\".");
    }

    /* ---------- Observer pattern – Subject ---------- */
    /**
     * Observer pattern – Subject: registers an observer that is told about every change of the game.
     * Adding the same observer twice has no effect.
     * @param o the observer (the board, the side panel, the history saver …)
     */
    public void addObserver(GameObserver o) { if (o != null && !observers.contains(o)) observers.add(o); }
    /**
     * Observer pattern – Subject: unregisters an observer. Every observer must do this when it is no
     * longer needed (for example when the game screen is left), otherwise the game keeps it alive.
     * @param o an observer added with {@link #addObserver}
     */
    public void removeObserver(GameObserver o) { observers.remove(o); }
    /**
     * Observer pattern – Subject: sends an event to all registered observers, in the order they registered.
     * Observers are called on the thread that changed the game (usually the game-flow thread).
     * @param type what changed
     */
    public void notifyObservers(GameEvent.Type type) { notifyObservers(type, null); }
    /**
     * Observer pattern – Subject: sends an event about one square (for example a capture) to all observers.
     * @param type what happened
     * @param key the square it happened on, or null
     */
    public void notifyObservers(GameEvent.Type type, String key) {
        GameEvent e = new GameEvent(type, this, key);
        for (GameObserver o : observers) o.update(e);
    }
    /** @return the number of registered observers (used by the tests to check that observers unregister) */
    public int observerCount() { return observers.size(); }
    /** Shortcut for {@code notifyObservers(GameEvent.Type.STATE_CHANGED)}: something in the game changed. */
    public void fire() { notifyObservers(GameEvent.Type.STATE_CHANGED); }

    /* ---------- messages and move log ---------- */
    /** @return the current status message shown above the board */
    public String message() { return msg; }
    /** Sets the status message; every new message is added to the move log (newest first). Sends {@link GameEvent.Type#MESSAGE}. */
    public void say(String text) {
        msg = text;
        if (!text.equals(lastLogged)) { log.add(0, text); lastLogged = text; }
        notifyObservers(GameEvent.Type.MESSAGE);
    }
    /** Adds text to the current message without a new log entry (it is logged with the next message). */
    public void appendMessage(String text) { msg = msg + text; }
    /** @return the move log, newest message first (read-only) */
    public List<String> log() { return Collections.unmodifiableList(log); }
    /**
     * Puts back the move log and the status message of a saved game (used only by {@link GameSnapshot}).
     * @param oldestFirst the logged messages, oldest first
     * @param message the status message shown when the game was saved
     */
    void restoreLog(List<String> oldestFirst, String message) {
        log.clear();
        for (String s : oldestFirst) log.add(0, s);
        lastLogged = log.isEmpty() ? null : log.get(0);
        msg = message;
    }

    /* ---------- queries ---------- */
    /** @return the player whose turn it is */
    public Player current() { return players.get(turn); }
    /** @return the route position of the finish (see {@link Board#finishIndex()}) */
    public int finish() { return board.finishIndex(); }
    /**
     * @param pos a route position
     * @return true if the position is on the home path (the last 5 squares) or the finish
     */
    public boolean inHome(int pos) { return pos >= finish() - 5; }            // 5 home-path squares + finish
    /**
     * @param p a player
     * @param pos a route position of that player's pieces
     * @return the key of the square at that position, or null for the castle (pos &lt; 0)
     */
    public String keyOf(Player p, int pos) { return pos < 0 ? null : board.route(p.animal).get(pos); }
    /**
     * @param p a player
     * @return how many of the player's pieces reached the finish
     */
    public int finishedCount(Player p) { int n = 0; for (int x : p.pieces) if (x == finish()) n++; return n; }
    /**
     * @param p a player
     * @return true if all four of the player's pieces reached the finish
     */
    public boolean finishedAll(Player p) { return finishedCount(p) == 4; }
    /** @return the game time in milliseconds, without the time the game was paused */
    public long elapsedMillis() { return (pausedAt != 0 ? pausedAt : System.currentTimeMillis()) - startMillis; }

    /** All pieces on a square (not castle). Each entry: {playerIndex, piece}. */
    public List<int[]> piecesAt(String key) {
        List<int[]> res = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) { Player p = players.get(i);
            for (int k = 0; k < 4; k++) if (p.pieces[k] >= 0 && key.equals(keyOf(p, p.pieces[k]))) res.add(new int[]{i, k}); }
        return res;
    }
    /** Safe squares: star, start, home path, surprise and the finish (question squares are not safe). */
    public boolean isSafe(String key) {
        if (Board.isFinishKey(key)) return true;
        Cell c = board.cell(key);
        return c.kind == Cell.Kind.HOME || c.startOwner != null || c.special == Cell.Special.SAFE || c.special == Cell.Special.SURPRISE;
    }
    /** True if an opponent of {@code a} has a Double Block (2+ pieces) on the square. */
    public boolean opponentBlock(String key, Animal a) {
        if (key == null || Board.isFinishKey(key)) return false;
        Map<Animal, Integer> n = new EnumMap<>(Animal.class);
        for (int[] o : piecesAt(key)) n.merge(players.get(o[0]).animal, 1, Integer::sum);
        for (Map.Entry<Animal, Integer> e : n.entrySet()) if (e.getKey() != a && e.getValue() >= 2) return true;
        return false;
    }

    /** Legal moves for the current roll (FR-MOV-01…10). A piece blocked by a Double Block may move only if no other piece can make the full move. */
    public List<Move> legalMoves() {
        Player p = current(); List<Move> full = new ArrayList<>(), part = new ArrayList<>();
        for (int k = 0; k < 4; k++) {
            int pos = p.pieces[k];
            if (pos == finish()) continue;
            if (pos < 0) { if (roll == 6 && !opponentBlock(keyOf(p, 0), p.animal)) full.add(new Move(k, true, 0, 0, false)); continue; }
            int s = inHome(pos) ? roll : steps;                                  // home path: regular die only
            if (s <= 0) continue;
            int target = pos + s; if (target > finish()) continue;                // exact finish
            int stop = target;
            for (int i = pos + 1; i <= target; i++) if (opponentBlock(keyOf(p, i), p.animal)) { stop = i - 1; break; }
            if (stop == target) full.add(new Move(k, false, s, target, false));
            else if (stop > pos) part.add(new Move(k, false, s, stop, true));
        }
        return full.isEmpty() ? part : full;
    }

    /**
     * Pieces of {@code q} that the "move an opponent back" surprise may choose (FR-SUR-03, FR-SUR-04).
     * A piece qualifies only if it can really move at least one step back: it is on the shared track
     * (not in the castle, not on its start square, not on the home path or the finish) and the square
     * behind it is not blocked by another player's Double Block.
     * @param q the opponent whose pieces are checked
     * @return indexes (0–3) of the pieces that can move back; empty if none can
     */
    public List<Integer> piecesMovableBack(Player q) {
        List<Integer> res = new ArrayList<>();
        for (int k = 0; k < 4; k++) {
            int pos = q.pieces[k];
            if (pos < 1 || inHome(pos)) continue;                                 // castle, start square, home path, finish
            if (opponentBlock(keyOf(q, pos - 1), q.animal)) continue;            // a Double Block right behind it
            res.add(k);
        }
        return res;
    }

    /** Capture: a piece landing on an unsafe square with exactly one opponent piece sends it to its castle. Returns the captured owner or null. */
    public Player capture(Player p, int k) {
        String key = keyOf(p, p.pieces[k]);
        if (key == null || isSafe(key)) return null;
        List<int[]> opp = new ArrayList<>();
        for (int[] o : piecesAt(key)) if (players.get(o[0]) != p) opp.add(o);
        if (opp.size() == 1) { Player q = players.get(opp.get(0)[0]); q.pieces[opp.get(0)[1]] = -1; return q; }
        return null;
    }

    /** Score used to rank players who did not finish (sum of their positions). */
    public int progress(Player p) { int s = 0; for (int x : p.pieces) s += Math.max(0, x); return s; }
    /**
     * The final ranking: the players in finishing order, then the others by their progress.
     * @return all players, first place first
     */
    public List<Player> finalRanking() {
        List<Player> rest = new ArrayList<>(); for (Player p : players) if (!ranking.contains(p)) rest.add(p);
        rest.sort((a, b) -> progress(b) - progress(a));
        List<Player> ranked = new ArrayList<>(ranking); ranked.addAll(rest);
        return ranked;
    }
}
