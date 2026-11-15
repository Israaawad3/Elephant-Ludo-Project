package Controller;

import Model.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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

    private final Game game; private final GameUI ui; private final QuestionBank bank; private final HistoryRepository history;
    private final Consumer<GameResult> onFinish;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "game-flow"); t.setDaemon(true); return t; });
    private volatile CompletableFuture<Integer> chooser;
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
     * @param onFinish called with the result when the game ends
     */
    public GameController(Game game, GameUI ui, QuestionBank bank, HistoryRepository history, Consumer<GameResult> onFinish) {
        this.game = game; this.ui = ui; this.bank = bank; this.history = history; this.onFinish = onFinish;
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
            for (int i = p.pieces[k] + 1; i <= m.target; i++) { p.pieces[k] = i; g.fire(); sleep(70); }
            g.say(p.name + " moved piece " + (k + 1) + " " + (m.partial ? "up to the Double Block" : "by " + m.steps + " steps") + ".");
            land(p, k, 0);
        }
        afterMove();
    }

    private void capture(Player p, int k) {
        Player q = game.capture(p, k);
        if (q != null) game.say(game.message() + " Capture! " + q.name + "'s piece returns to its castle.");
    }

    private void land(Player p, int k, int depth) {
        Game g = game; int pos = p.pieces[k];
        if (pos < 0) return;
        if (pos == g.finish()) { g.say(g.message() + " The piece reached the finish!"); return; }
        capture(p, k);
        Cell c = g.board.cell(g.keyOf(p, pos));
        if (c == null || c.special == Cell.Special.NONE || c.special == Cell.Special.SAFE || depth > 5) return;
        if (c.special == Cell.Special.QUESTION) {
            Difficulty lvl = c.questionLevel; int steps = lvl.questionSteps;
            Question q = bank.pick(lvl, g.usedQuestions.get(lvl), g.random);
            // Bots answer randomly (50/50); humans see the question dialog
            boolean ok = q == null || (p.isBot ? g.random.nextBoolean() : ui.askQuestion(q));
            g.say(p.name + " answered " + (ok ? "correctly" : "wrongly") + " (" + (ok ? "+" : "−") + steps + ")" + (p.isBot ? " (bot)." : "."));
            if (moveBy(p, k, ok ? steps : -steps)) land(p, k, depth + 1);
        }
        if (c.special == Cell.Special.SURPRISE) surprise(p, k, depth);
    }

    private boolean moveBy(Player p, int k, int delta) {
        Game g = game; int start = p.pieces[k];
        if (delta > 0 && start + delta > g.finish()) { g.say(g.message() + " The piece cannot move past the finish, so it stays."); return false; }
        int dir = Integer.signum(delta);
        for (int s = 0; s < Math.abs(delta); s++) {
            int next = p.pieces[k] + dir;
            if (next < 0) break;                                                            // never behind its own start square (FR-MOV-11)
            if (g.opponentBlock(g.keyOf(p, next), p.animal)) { g.say(g.message() + " A Double Block stops the piece."); break; }
            p.pieces[k] = next; g.fire(); sleep(130);
        }
        return p.pieces[k] != start;
    }

    private void surprise(Player p, int k, int depth) {
        Game g = game;
        Surprise s = forceSurprise != null ? forceSurprise : Surprise.draw(g.random); forceSurprise = null;
        String text = s.text(p.name);
        // Skip the surprise modal when a bot lands on the square; the event is still logged below
        if (!p.isBot) ui.showSurprise(s.title, text);
        g.say("Surprise – " + s.title + ": " + text);
        switch (s) {
            case FINISH: p.pieces[k] = g.finish(); g.fire(); break;
            case CASTLE: p.pieces[k] = -1; g.fire(); break;
            case BACK3: if (moveBy(p, k, -3)) land(p, k, depth + 1); break;
            case LOSE: p.skipNextTurn = true; g.endTurn = true; g.fire(); break;
            case ULTRA: g.extraUltra = true; break;
            case OPPONENT: {
                // FR-SUR-03/04: offer only opponents with a piece that can really move back (Game.piecesMovableBack);
                // pieces on the home path, on their start square or right behind a Double Block are not offered.
                List<Player> opps = new ArrayList<>();
                for (Player q : g.players) if (q != p && !g.piecesMovableBack(q).isEmpty()) opps.add(q);
                if (opps.isEmpty()) { g.say(g.message() + " No opponent has a piece that can move back, so the outcome is cancelled."); return; }
                // Bots pick a random opponent and piece; humans use the UI
                Player opp = p.isBot ? opps.get(g.random.nextInt(opps.size())) : ui.chooseOpponent(opps);
                int d = p.isBot ? (1 + g.random.nextInt(6)) : ui.rollForOpponent(opp);
                int back = (d + 1) / 2;                                                          // half, rounded up
                List<Integer> ks = g.piecesMovableBack(opp);
                int kk = ks.get(0);
                Integer direct = ks.size() > 1 ? (p.isBot ? ks.get(0) : ui.choosePieceDirectly(opp, ks)) : null;
                if (direct != null) kk = direct;
                else if (ks.size() > 1) {
                    CompletableFuture<Integer> f = new CompletableFuture<>();
                    g.chooserPlayer = opp; g.chooserPieces = ks; chooser = f; g.phase = Game.Phase.CHOOSE;
                    g.say("Choose one of " + opp.name + "'s pieces (pulsing) to move back " + back + " step" + (back > 1 ? "s" : "") + ".");
                    try { kk = f.get(); } catch (Exception e) { kk = ks.get(0); }
                    g.chooserPlayer = null; g.chooserPieces = new ArrayList<>();
                }
                g.say(opp.name + "'s piece moves back " + back + " step" + (back > 1 ? "s" : "") + ".");
                if (moveBy(opp, kk, -back)) capture(opp, kk);                                   // capture only if the piece moved
                break;
            }
        }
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
            g.phase = Game.Phase.ROLL; g.rolled = false; g.say(g.message() + " Roll again with the UltraBoost die!");
            if (p.isBot) { g.phase = Game.Phase.BUSY; g.fire(); worker.submit(() -> safe(() -> { botWait(400); roll(null); })); }
            return;
        }
        if (g.roll != null && g.roll == 6) {
            g.phase = Game.Phase.ROLL; g.rolled = false; g.say(g.message() + " You rolled a 6: roll again!");
            if (p.isBot) { g.phase = Game.Phase.BUSY; g.fire(); worker.submit(() -> safe(() -> { botWait(400); roll(null); })); }
            return;
        }
        if (g.pendingSixRolls > 0) {
            g.pendingSixRolls--; g.phase = Game.Phase.ROLL; g.rolled = false; g.say(g.message() + " You still have the extra roll from your 6: roll again!");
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
        g.say(g.message() + " Now it is " + g.current().name + "'s turn.");
        if (g.current().isBot) { g.phase = Game.Phase.BUSY; g.fire(); worker.submit(() -> safe(() -> { botWait(600); roll(null); })); }
    }

    /** Ends the game, ranks the players, appends the result to the history CSV and shows the results screen. */
    public void finish(boolean real) {
        Game g = game; if (g.phase == Game.Phase.OVER) return;
        g.phase = Game.Phase.OVER;
        List<Player> rest = new ArrayList<>(); for (Player p : g.players) if (!g.ranking.contains(p)) rest.add(p);
        rest.sort((a, b) -> g.progress(b) - g.progress(a));
        List<Player> ranked = new ArrayList<>(g.ranking); ranked.addAll(rest);
        String[] places = {"", "", "", ""}; for (int i = 0; i < ranked.size(); i++) places[i] = ranked.get(i).name;
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy;HH:mm:ss"));
        String err = null; HistoryRecord rec = null;
        while (true) {
            try { rec = new HistoryRecord(history.nextGameId(), g.difficulty, ts, places, formatDuration(g.elapsedMillis())); history.append(rec); err = null; break; }
            catch (Exception e) { err = e.getMessage(); if (!ui.saveFailed(err)) break; }
        }
        if (rec == null) rec = new HistoryRecord(0, g.difficulty, ts, places, formatDuration(g.elapsedMillis()));
        onFinish.accept(new GameResult(ranked, rec, real, err));
    }

    /** Picks the best move for a bot: the legal move that advances a piece furthest along the route. */
    private int botPickMove() {
        return game.moves.entrySet().stream()
            .max(Comparator.comparingInt(e -> e.getValue().target))
            .map(Map.Entry::getKey)
            .orElse(game.moves.keySet().iterator().next());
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
