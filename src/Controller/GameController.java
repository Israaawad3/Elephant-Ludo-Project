package Controller;

import Model.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * Turn flow of one game: rolling, moving, captures, questions, surprises, extra rolls and the end of the game.
 * Long actions (animations, dialogs) run on a single background thread so the window stays responsive.
 */
public class GameController {
    /** set to true by automated tests: no animation delays */
    public static volatile boolean FAST = false;

    private final Game game; private final GameUI ui; private final QuestionBank bank;
    /** Observer pattern – Concrete Observer that saves the game to the history CSV when GAME_OVER is sent */
    private final HistorySaver saver;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "game-flow"); t.setDaemon(true); return t; });
    volatile CompletableFuture<Integer> chooser;
    /** forced outcomes for tests */
    public Surprise forceSurprise;

    /** The result of a finished game: the ranking, the history record and whether saving it failed. */
    public static class GameResult {
        public final List<Player> ranked; public final HistoryRecord record; public final boolean real; public final String saveError;
        GameResult(List<Player> r, HistoryRecord h, boolean real, String err) { ranked = r; record = h; this.real = real; saveError = err; }
    }

    /**
     * @param game the game to run
     * @param ui the view used for questions, surprises and choices
     * @param bank the question bank
     * @param history the game history, where the result is saved
     * @param onFinish called with the result when the game ends (after it was saved)
     */
    public GameController(Game game, GameUI ui, QuestionBank bank, HistoryRepository history, Consumer<GameResult> onFinish) {
        this.game = game; this.ui = ui; this.bank = bank;
        this.saver = new HistorySaver(ui, history, onFinish);
        game.addObserver(saver);                                                      // Observer pattern: register the history saver
    }
    /** @return the game run by this controller */
    public Game game() { return game; }
    /** Stops the game-flow thread (when the game is left or closed). */
    public void shutdown() { worker.shutdownNow(); }
    /** If the first player is a bot, submits the first roll to the game-flow thread. Call after the game screen is shown. */
    public void checkInitialBot() { if (game.phase == Game.Phase.ROLL && game.current().isBot) worker.submit(() -> safe(() -> { botWait(600); roll(null); })); }

    /* ---------- actions from the view (event thread) ---------- */
    /** The player pressed Roll: the dice are rolled on the game-flow thread. */
    public void rollClicked() { if (game.phase == Game.Phase.ROLL) { game.phase = Game.Phase.BUSY; worker.submit(() -> safe(() -> roll(null))); } }
    /** The player confirmed that no move is possible: the turn continues on the game-flow thread. */
    public void passClicked() { if (game.phase == Game.Phase.NO_MOVE) { game.phase = Game.Phase.BUSY; worker.submit(() -> safe(this::afterMove)); } }
    /**
     * The player clicked a piece: either the opponent's piece chosen for the "move an opponent back"
     * surprise, or one of the current player's movable pieces.
     * @param owner the player who owns the clicked piece
     * @param k the index of the piece (0–3)
     */
    public void pieceClicked(Player owner, int k) {
        if (game.phase == Game.Phase.CHOOSE && chooser != null && owner == game.chooserPlayer && game.chooserPieces.contains(k)) {
            CompletableFuture<Integer> c = chooser; chooser = null; game.phase = Game.Phase.BUSY; game.fire(); c.complete(k); return;
        }
        if (game.phase != Game.Phase.MOVE || owner != game.current() || !game.moves.containsKey(k)) return;
        game.phase = Game.Phase.BUSY;
        worker.submit(() -> safe(() -> move(k)));
    }
    private void safe(Runnable r) { try { r.run(); } catch (Throwable t) { t.printStackTrace(); } }

    /* ---------- turn flow (game thread; also called directly by tests) ---------- */
    /**
     * Rolls the dice of the level (or the UltraBoost die after that surprise), applies the rule of 6
     * (FR-DIC-03, FR-DIC-04) and finds the legal moves. Runs on the game-flow thread; also called by tests.
     * @param forced fixed dice values {regular, multiplier} for tests, or null for random dice
     */
    public void roll(int[] forced) {
        Game g = game;
        boolean ultra = g.extraUltra; g.extraUltra = false; g.endTurn = false;
        g.roll = forced != null && forced.length > 0 && forced[0] > 0 ? forced[0] : 1 + g.random.nextInt(6);
        String kind = ultra ? "UltraBoost" : g.difficulty.multiplierDie;
        g.multiplierName = kind;
        if (kind != null) {
            int faces = kind.equals("Boost") ? 3 : 6;
            g.boost = forced != null && forced.length > 1 && forced[1] > 0 ? forced[1] : 1 + g.random.nextInt(faces);
            g.steps = g.roll * (g.boost - 1);                                              // steps = regular × (N − 1)
        } else { g.boost = null; g.steps = g.roll; }
        g.rolled = true; g.ultraRoll = ultra;
        g.notifyObservers(GameEvent.Type.DICE_ROLLED);
        Player cur = g.current();
        if (!ultra && g.roll == 6) {
            g.sixes++;
            if (g.sixes == 3) { g.phase = Game.Phase.BUSY; g.say(cur.name + " rolled a third 6 in a row – the roll is cancelled and the turn passes."); advance(); return; }  // FR-DIC-04
        }
        List<Move> mv = g.legalMoves(); g.moves = new LinkedHashMap<>(); for (Move m : mv) g.moves.put(m.piece, m);
        String rolled = cur.name + " rolled " + g.roll + (kind != null ? " and " + kind + " " + g.boost + " (steps: " + g.steps + ")" : "") + (ultra ? " – extra UltraBoost roll" : "") + ".";
        if (mv.isEmpty()) {
            boolean onBoard = false; for (int x : cur.pieces) if (x >= 0 && x < g.finish()) onBoard = true;
            g.phase = Game.Phase.NO_MOVE;
            g.say(rolled + " " + (g.roll == 6 ? "No legal move, but a 6 still gives another roll." : onBoard ? "No legal move." : "A 6 is needed to leave the castle."));
            if (cur.isBot) { g.phase = Game.Phase.BUSY; g.fire(); worker.submit(() -> safe(() -> { botWait(400); afterMove(); })); }
            return;
        }
        boolean partial = mv.stream().anyMatch(m -> m.partial);
        g.phase = Game.Phase.MOVE;
        g.say(rolled + " " + (partial ? "A Double Block is in the way: the piece will stop in front of it." : cur.isBot ? "Bot is choosing a piece…" : "Select a pulsing piece to move it."));
        if (cur.isBot) { g.phase = Game.Phase.BUSY; g.fire(); worker.submit(() -> safe(() -> { botWait(500); move(botPickMove()); })); }
    }

    /**
     * Moves a piece by the current roll, then applies captures and the square's effect.
     * @param k the index of the piece (0–3); ignored if it has no legal move
     */
    public void move(int k) {
        Game g = game; Player p = g.current(); Move m = g.moves.get(k);
        if (m == null) { g.phase = Game.Phase.MOVE; return; }
        g.phase = Game.Phase.BUSY; g.moves = new LinkedHashMap<>();
        if (m.enter) { p.pieces[k] = 0; g.say(p.name + " brought a piece out of the castle."); sleep(250); }
        else {
            for (int i = p.pieces[k] + 1; i <= m.target; i++) { p.pieces[k] = i; g.notifyObservers(GameEvent.Type.PIECE_MOVED); sleep(70); }
            g.say(p.name + " moved piece " + (k + 1) + " " + (m.partial ? "up to the Double Block" : "by " + m.steps + " steps") + ".");
            land(p, k, 0);
        }
        afterMove();
    }

    void capture(Player p, int k) {
        Player q = game.capture(p, k);
        if (q != null) { p.capturesMade++; game.say(game.message() + " Capture! " + q.name + "'s piece returns to its castle."); }
    }

    void land(Player p, int k, int depth) {
        Game g = game; int pos = p.pieces[k];
        if (pos < 0) return;
        if (pos == g.finish()) { g.say(g.message() + " The piece reached the finish!"); return; }
        capture(p, k);
        Cell c = g.board.cell(g.keyOf(p, pos));
        if (c == null || c.special == Cell.Special.NONE || c.special == Cell.Special.SAFE || depth > 5) return;
        if (c.special == Cell.Special.QUESTION) {
            Difficulty lvl = c.questionLevel; int steps = lvl.questionSteps;
            Question q = bank.pick(lvl, g.usedQuestions.get(lvl), g.random);
            boolean ok;
            if (q == null) {
                ok = true;
            } else if (p.isBot) {
                g.say(g.message() + " " + p.name + " is thinking…"); sleep(900);
                ok = g.random.nextBoolean(); p.questionsAsked++; if (ok) p.questionsCorrect++;
            } else {
                ok = ui.askQuestion(q); p.questionsAsked++; if (ok) p.questionsCorrect++;
            }
            g.say(p.name + " answered " + (ok ? "correctly" : "wrongly") + " (" + (ok ? "+" : "−") + steps + ")" + (p.isBot ? " (bot)." : "."));
            if (moveBy(p, k, ok ? steps : -steps)) land(p, k, depth + 1);
        }
        if (c.special == Cell.Special.SURPRISE) surprise(p, k, depth);
    }

    boolean moveBy(Player p, int k, int delta) {
        Game g = game; int start = p.pieces[k];
        if (delta > 0 && start + delta > g.finish()) { g.say(g.message() + " The piece cannot move past the finish, so it stays."); return false; }
        int dir = Integer.signum(delta);
        for (int s = 0; s < Math.abs(delta); s++) {
            int next = p.pieces[k] + dir;
            if (next < 0) break;                                                            // never behind its own start square (FR-MOV-11)
            if (g.opponentBlock(g.keyOf(p, next), p.animal)) { g.say(g.message() + " A Double Block stops the piece."); break; }
            p.pieces[k] = next; g.notifyObservers(GameEvent.Type.PIECE_MOVED); sleep(130);
        }
        return p.pieces[k] != start;
    }

    private void surprise(Player p, int k, int depth) {
        Surprise s = forceSurprise != null ? forceSurprise : Surprise.draw(game.random); forceSurprise = null;
        SurpriseHandler.forType(s, game, ui, this, depth).handle(p, k);
    }

    /**
     * Ends a move: records finished players, ends the game when one player is left, and gives an extra
     * roll (UltraBoost surprise, a 6, or a 6 owed from before an UltraBoost roll) or passes the turn.
     */
    public void afterMove() {
        Game g = game; Player p = g.current();
        if (g.finishedAll(p) && !g.ranking.contains(p)) { g.ranking.add(p); g.appendMessage(" " + p.name + " finished in place " + g.ranking.size() + "!"); }
        List<Player> left = new ArrayList<>(); for (Player q : g.players) if (!g.ranking.contains(q)) left.add(q);
        if (left.size() <= 1) { if (left.size() == 1) g.ranking.add(left.get(0)); finish(true); return; }
        if (g.ranking.contains(p) || g.endTurn) { advance(); return; }
        if (g.extraUltra) {
            if (g.roll != null && g.roll == 6) g.pendingSixRolls++;                     // keep the roll earned by this 6 for after the UltraBoost roll
            g.phase = Game.Phase.ROLL; g.rolled = false; g.say(g.message() + " " + p.name + " rolls again with the UltraBoost die!");
            if (p.isBot) { g.phase = Game.Phase.BUSY; g.fire(); worker.submit(() -> safe(() -> { botWait(400); roll(null); })); }
            return;
        }
        if (g.roll != null && g.roll == 6) {
            g.phase = Game.Phase.ROLL; g.rolled = false; g.say(g.message() + " " + p.name + " rolled a 6 – roll again!");
            if (p.isBot) { g.phase = Game.Phase.BUSY; g.fire(); worker.submit(() -> safe(() -> { botWait(400); roll(null); })); }
            return;
        }
        if (g.pendingSixRolls > 0) {
            g.pendingSixRolls--; g.phase = Game.Phase.ROLL; g.rolled = false; g.say(g.message() + " " + p.name + " still has the extra roll from the 6 – roll again!");
            if (p.isBot) { g.phase = Game.Phase.BUSY; g.fire(); worker.submit(() -> safe(() -> { botWait(400); roll(null); })); }
            return;
        }
        advance();
    }

    private void advance() {
        Game g = game; int guard = 0;
        do {
            g.turn = (g.turn + 1) % g.players.size(); Player p = g.current();
            if (g.ranking.contains(p)) continue;
            if (p.skipNextTurn) { p.skipNextTurn = false; g.appendMessage(" " + p.name + " loses this turn."); continue; }   // FR-DIC-06
            break;
        } while (++guard < 10);
        g.sixes = 0; g.pendingSixRolls = 0; g.extraUltra = false; g.endTurn = false; g.rolled = false; g.roll = null; g.boost = null; g.steps = null; g.multiplierName = null;
        g.moves = new LinkedHashMap<>(); g.phase = Game.Phase.ROLL;
        g.notifyObservers(GameEvent.Type.TURN_CHANGED);
        g.say(g.message() + " Now it is " + g.current().name + "'s turn.");
        if (g.current().isBot) { g.phase = Game.Phase.BUSY; g.fire(); worker.submit(() -> safe(() -> { botWait(600); roll(null); })); }
    }

    /**
     * Ends the game and sends {@link GameEvent.Type#GAME_OVER} once. The observers react: the
     * {@link HistorySaver} appends the result to the history CSV and opens the results screen,
     * the board and the side panel show the final state. Calling it again does nothing.
     * @param real false only for a game ended without a real winner
     */
    public void finish(boolean real) {
        Game g = game; if (g.phase == Game.Phase.OVER) return;
        g.phase = Game.Phase.OVER; saver.real = real;
        g.notifyObservers(GameEvent.Type.GAME_OVER);
    }

    /** Dispatches to the right picking strategy based on the bot's AI level (0=Easy, 1=Medium, 2=Hard). */
    private int botPickMove() {
        switch (game.current().botLevel) {
            case 0:  return botPickMoveEasy();
            case 2:  return botPickMoveHard();
            default: return botPickMoveMedium();
        }
    }

    /** Easy bot: picks a random legal move – no strategy. */
    private int botPickMoveEasy() {
        List<Integer> keys = new ArrayList<>(game.moves.keySet());
        return keys.get(game.random.nextInt(keys.size()));
    }

    /** Medium bot: scoring – capture (+500) > safe square (+300) > escape castle (+200) > furthest advance. */
    private int botPickMoveMedium() {
        Game g = game; Player p = g.current(); int best = -1; int bestScore = Integer.MIN_VALUE;
        for (Map.Entry<Integer, Move> e : g.moves.entrySet()) {
            Move m = e.getValue(); int score = m.target;
            if (m.enter) score += 200;
            String key = g.keyOf(p, m.target);
            if (key != null) {
                if (g.isSafe(key)) { score += 300; }
                else {
                    java.util.List<int[]> at = g.piecesAt(key);
                    long opps = at.stream().filter(o -> g.players.get(o[0]) != p).count();
                    if (opps == 1) score += 500;
                }
            }
            if (score > bestScore) { bestScore = score; best = e.getKey(); }
        }
        return best >= 0 ? best : g.moves.keySet().iterator().next();
    }

    /**
     * Hard bot: finish rush (+1000) > capture (+800) > create Double Block (+400) > safe (+350) >
     * home-stretch bonus (up to +100) > furthest advance; penalises exposed squares (up to −600).
     */
    private int botPickMoveHard() {
        Game g = game; Player p = g.current(); int best = -1; int bestScore = Integer.MIN_VALUE;
        for (Map.Entry<Integer, Move> e : g.moves.entrySet()) {
            Move m = e.getValue(); int score = m.target;
            if (m.target == g.finish()) { score += 1000; }
            else if (m.enter) { score += 250; }
            if (g.inHome(m.target) && m.target < g.finish()) score += (m.target - (g.finish() - 6)) * 20;
            String key = g.keyOf(p, m.target);
            if (key != null) {
                java.util.List<int[]> at = g.piecesAt(key);
                long opps = at.stream().filter(o -> g.players.get(o[0]) != p).count();
                long own  = at.stream().filter(o -> g.players.get(o[0]) == p).count();
                if (opps == 1) score += 800;
                else if (own == 1 && opps == 0 && !g.isSafe(key)) score += 400;
                else if (g.isSafe(key)) score += 350;
                else score -= botDanger(g, p, key);
            }
            if (score > bestScore) { bestScore = score; best = e.getKey(); }
        }
        return best >= 0 ? best : g.moves.keySet().iterator().next();
    }

    /**
     * Estimates the total danger of leaving a piece on {@code targetKey}: counts how many opponent
     * pieces can reach that square in one turn (up to the board's maximum step count), capped at 600.
     */
    private int botDanger(Game g, Player p, String targetKey) {
        int maxReach = g.difficulty.multiplierDie == null ? 6
                : g.difficulty.multiplierDie.equals("Boost") ? 12 : 30;
        int danger = 0;
        for (int qi = 0; qi < g.players.size(); qi++) {
            Player q = g.players.get(qi);
            if (q == p || g.ranking.contains(q)) continue;
            java.util.List<String> qRoute = g.board.route(q.animal);
            int tIdx = qRoute.indexOf(targetKey);
            if (tIdx < 0) continue;
            for (int pos : q.pieces) {
                if (pos < 0 || pos >= g.finish()) continue;
                int dist = tIdx - pos;
                if (dist > 0 && dist <= maxReach) danger += 180;
            }
        }
        return Math.min(danger, 600);
    }

    /**
     * @param ms a duration in milliseconds
     * @return the duration as HH:MM:SS, the format of the history CSV
     */
    public static String formatDuration(long ms) { long t = ms / 1000; return String.format("%02d:%02d:%02d", t / 3600, t % 3600 / 60, t % 60); }
    /**
     * The pause before a bot's next step. While the pause menu is open ({@code Game.pausedAt != 0})
     * it keeps waiting, so a bot never rolls or moves behind the "Paused" card.
     * @param ms the normal delay in milliseconds (skipped in tests, the pause is not)
     */
    private void botWait(long ms) {
        sleep(ms);
        while (game.pausedAt != 0 && !Thread.currentThread().isInterrupted()) {
            try { Thread.sleep(50); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }
    private static void sleep(long ms) { if (FAST) return; try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
}
