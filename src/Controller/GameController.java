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
    /** State pattern: the current phase of the turn (see {@link TurnState}). Written by both threads. */
    private volatile TurnState state = new TurnState.RollState(600);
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
        if (game.turnSeconds > 0) {
            ticker = Executors.newSingleThreadScheduledExecutor(r -> { Thread t = new Thread(r, "turn-timer"); t.setDaemon(true); return t; });
            ticker.scheduleAtFixedRate(() -> safe(this::tick), TICK_MS, TICK_MS, TimeUnit.MILLISECONDS);
        } else ticker = null;
    }
    /** @return the game run by this controller */
    public Game game() { return game; }
    /** Stops the game-flow thread (when the game is left or closed). */
    public void shutdown() { worker.shutdownNow(); if (ticker != null) ticker.shutdownNow(); }
    /** If the first player is a bot, it rolls by itself (the entry action of the Roll state). Call after the game screen is shown. */
    public void checkInitialBot() { if (state instanceof TurnState.RollState) setState(state); }   // runs the entry action again: a bot rolls by itself

    /* ---------- State pattern: the context side ---------- */
    /**
     * Makes {@code s} the current state, copies its name to {@code Game.phase} for the View, and runs its entry action.
     * @param s the new state
     */
    void setState(TurnState s) {
        state = s; game.phase = s.phase();
        if (s != TurnState.BUSY && s != TurnState.OVER) stable = s;                    // save and resume: the last state that waited for an input
        counting = humanWaits(s);                                                       // the turn timer restarts in every state that waits for a human
        if (counting) turnLeftMs = game.turnSeconds * 1000L;
        game.turnSecondsLeft = counting ? game.turnSeconds : -1;
        s.enter(this);
    }

    /* ---------- optional turn timer (bonus) ---------- */
    private final ScheduledExecutorService ticker;
    private volatile boolean counting;
    private volatile long turnLeftMs;
    private static final long TICK_MS = 250;

    /** @return true if {@code s} waits for an input of a human player and the turn timer is on */
    private boolean humanWaits(TurnState s) {
        if (game.turnSeconds <= 0 || game.current().isBot) return false;
        return s instanceof TurnState.RollState || s instanceof TurnState.MoveState || s instanceof TurnState.NoMoveState || s instanceof TurnState.ChooseState;
    }
    /** Counts the turn down; it stands still while the game is paused. When the time is up the game plays for the player. */
    private void tick() {
        if (!counting || game.pausedAt != 0 || game.phase == Game.Phase.OVER) return;
        turnLeftMs -= TICK_MS;
        game.turnSecondsLeft = (int) Math.max(0, (turnLeftMs + 999) / 1000);
        if (turnLeftMs > 0) return;
        counting = false;
        timeUp();
    }
    /**
     * The player's time is up: the game gives the same input a click would give, so the State pattern decides what
     * happens – Roll rolls, OK – continue passes, a move uses the piece the Medium bot would choose, and the
     * "move an opponent back" choice takes the first offered piece.
     */
    private synchronized void timeUp() {
        TurnState s = state; Player p = game.current();
        if (s instanceof TurnState.RollState) { game.say(p.name + "'s time is up – the game rolls for " + p.name + "."); rollClicked(); }
        else if (s instanceof TurnState.NoMoveState) { game.say(p.name + "'s time is up – the turn continues."); passClicked(); }
        else if (s instanceof TurnState.MoveState && !game.moves.isEmpty()) { game.say(p.name + "'s time is up – the game moves a piece for " + p.name + "."); pieceClicked(p, BotStrategy.MEDIUM.pickMove(game)); }
        else if (s instanceof TurnState.ChooseState && game.chooserPlayer != null && !game.chooserPieces.isEmpty()) { game.say(p.name + "'s time is up – the first offered piece is chosen."); pieceClicked(game.chooserPlayer, game.chooserPieces.get(0)); }
    }
    /** @return the current state */
    TurnState state() { return state; }
    /** Runs {@code r} later on the game-flow thread. */
    void runLater(Runnable r) { if (!worker.isShutdown()) { try { worker.submit(() -> step(r)); } catch (RejectedExecutionException ignored) { } } }   // the game was left meanwhile
    /**
     * A bot's next step, used by the entry actions of {@link TurnState}: input is blocked (BUSY), the view is
     * refreshed, and after the bot's pause {@code r} runs on the game-flow thread.
     * @param ms the bot's pause in milliseconds
     * @param r what the bot does (roll, move or continue)
     */
    void botStep(long ms, Runnable r) { setState(TurnState.BUSY); game.fire(); runLater(() -> { botWaiting = true; try { botWait(ms); } finally { botWaiting = false; } r.run(); }); }

    /* ---------- save and resume (bonus) ---------- */
    /** The last state that waited for an input (Roll, Move or No-move), and whether a bot is still waiting before it acts. */
    private volatile TurnState stable = state;
    private volatile boolean botWaiting;

    /**
     * Whether the game can be saved now, and in which phase it would continue. A game can be saved while it waits
     * for a roll, a move or "OK – continue" – of a human, or of a bot that has not acted yet (for example while the
     * pause menu holds the bot). It cannot be saved in the middle of a move, a question or a surprise.
     * @return ROLL, MOVE or NO_MOVE, or null if the game cannot be saved at this moment
     */
    public Game.Phase savablePhase() {
        TurnState s = state;
        if (s == TurnState.BUSY && botWaiting) s = stable;
        if (s instanceof TurnState.RollState || s instanceof TurnState.MoveState || s instanceof TurnState.NoMoveState) return s.phase();
        return null;
    }

    /**
     * Continues a saved game in the phase it was saved in (State pattern): the Roll state waits for a roll, the Move
     * state offers the legal moves of the saved dice again, the No-move state waits for "OK – continue". A bot whose
     * turn it is plays on by itself (the states' entry actions). Call after the game screen is shown.
     * @param phase the phase stored in the snapshot
     */
    public void resume(Game.Phase phase) {
        if (phase == Game.Phase.MOVE) {
            game.moves = new LinkedHashMap<>(); for (Move m : game.legalMoves()) game.moves.put(m.piece, m);
            setState(game.moves.isEmpty() ? new TurnState.NoMoveState() : new TurnState.MoveState());
        } else if (phase == Game.Phase.NO_MOVE) setState(new TurnState.NoMoveState());
        else setState(new TurnState.RollState(600));
        game.fire();
    }

    /* ---------- actions from the view (event thread): what they do depends on the state ----------
     * Synchronized with the turn timer: a click in the same instant as "time is up" can never roll or move twice. */
    /** The player pressed Roll: the dice are rolled on the game-flow thread (only in the Roll state). */
    public synchronized void rollClicked() { state.roll(this); }
    /** The player confirmed that no move is possible: the turn continues on the game-flow thread (only in the No-move state). */
    public synchronized void passClicked() { state.pass(this); }
    /**
     * The player clicked a piece: either the opponent's piece chosen for the "move an opponent back"
     * surprise, or one of the current player's movable pieces.
     * @param owner the player who owns the clicked piece
     * @param k the index of the piece (0–3)
     */
    public synchronized void pieceClicked(Player owner, int k) { state.pieceClicked(this, owner, k); }
    /** One step of the turn flow. An unexpected error must never leave the game stuck in BUSY: the turn passes to the next player. */
    private void step(Runnable r) {
        try { r.run(); }
        catch (GameLeft left) { /* the game was left in the middle of this step: nothing more happens */ }
        catch (Throwable t) {
            t.printStackTrace();
            if (!worker.isShutdown() && (state == TurnState.BUSY || state instanceof TurnState.ChooseState)) safe(this::recover);
        }
    }
    private void recover() {
        setState(TurnState.BUSY); game.chooserPlayer = null; game.chooserPieces = new ArrayList<>();
        game.say("Something went wrong in this turn, so it ends here.");
        advance();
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
            if (g.sixes == 3) { pausePoint(); setState(TurnState.BUSY); g.say(cur.name + " rolled a third 6 in a row – the roll is cancelled and the turn passes."); advance(); return; }  // FR-DIC-04
        }
        List<Move> mv = g.legalMoves(); g.moves = new LinkedHashMap<>(); for (Move m : mv) g.moves.put(m.piece, m);
        String rolled = cur.name + " rolled " + g.roll + (kind != null ? " and " + kind + " " + g.boost + " (steps: " + g.steps + ")" : "") + (ultra ? " – extra UltraBoost roll" : "") + ".";
        if (mv.isEmpty()) {
            boolean onBoard = false; for (int x : cur.pieces) if (x >= 0 && x < g.finish()) onBoard = true;
            setState(new TurnState.NoMoveState());
            g.say(rolled + " " + (g.roll == 6 ? "No legal move, but a 6 still gives another roll." : onBoard ? "No legal move." : "A 6 is needed to leave the castle."));
            return;
        }
        boolean partial = mv.stream().anyMatch(m -> m.partial);
        setState(new TurnState.MoveState());
        g.say(rolled + " " + (partial ? "A Double Block is in the way: the piece will stop in front of it." : cur.isBot ? "Bot is choosing a piece…" : "Select a pulsing piece to move it (or press its number)."));
    }

    /**
     * Moves a piece by the current roll, then applies captures and the square's effect.
     * @param k the index of the piece (0–3); ignored if it has no legal move
     */
    public void move(int k) {
        Game g = game; Player p = g.current(); Move m = g.moves.get(k);
        if (m == null) { setState(new TurnState.MoveState()); return; }
        setState(TurnState.BUSY); g.moves = new LinkedHashMap<>();
        if (m.enter) { p.pieces[k] = 0; g.say(p.name + " brought a piece out of the castle."); pace(250); }
        else {
            long stepMs = Math.max(60, Math.min(180, 1800 / Math.max(1, m.target - p.pieces[k])));   // a visible hop per square; a long move still takes under 2 s
            for (int i = p.pieces[k] + 1; i <= m.target; i++) { p.pieces[k] = i; g.notifyObservers(GameEvent.Type.PIECE_MOVED); pace(stepMs); }
            g.say(p.name + " moved piece " + (k + 1) + " " + (m.partial ? "up to the Double Block" : "by " + m.steps + " steps") + ".");
            land(p, k, 0);
        }
        afterMove();
    }

    void capture(Player p, int k) {
        Player q = game.capture(p, k);
        if (q != null) {
            p.capturesMade++; game.say(game.message() + " Capture! " + q.name + "'s piece returns to its castle.");
            game.notifyObservers(GameEvent.Type.CAPTURE, game.keyOf(p, p.pieces[k]));   // sound and flash in the view
        }
    }

    void land(Player p, int k, int depth) {
        Game g = game; int pos = p.pieces[k];
        if (pos < 0) return;
        if (pos == g.finish()) { g.say(g.message() + " The piece reached the finish!"); g.notifyObservers(GameEvent.Type.PIECE_FINISHED, g.keyOf(p, pos)); return; }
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
                g.say(g.message() + " " + p.name + " is thinking…"); pace(900);
                ok = g.random.nextBoolean(); p.questionsAsked++; if (ok) p.questionsCorrect++;
            } else {
                pausePoint(); ok = ui.askQuestion(q, g.questionSeconds); p.questionsAsked++; if (ok) p.questionsCorrect++;
                if (!worker.isShutdown()) bank.recordAnswer(q, ok);   // question statistics (bonus): human answers only, never a left game
            }
            g.notifyObservers(ok ? GameEvent.Type.ANSWER_RIGHT : GameEvent.Type.ANSWER_WRONG);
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
            p.pieces[k] = next; g.notifyObservers(GameEvent.Type.PIECE_MOVED); pace(130);
        }
        return p.pieces[k] != start;
    }

    private void surprise(Player p, int k, int depth) {
        pausePoint();
        Surprise s = forceSurprise != null ? forceSurprise : Surprise.draw(game.random); forceSurprise = null;
        SurpriseHandler.forType(s, game, ui, this, depth).handle(p, k);
    }

    /**
     * Ends a move: records finished players, ends the game when one player is left, and gives an extra
     * roll (UltraBoost surprise, a 6, or a 6 owed from before an UltraBoost roll) or passes the turn.
     */
    public void afterMove() {
        pausePoint();                                                                // the turn never passes behind the pause menu
        Game g = game; Player p = g.current();
        if (g.finishedAll(p) && !g.ranking.contains(p)) { g.ranking.add(p); g.appendMessage(" " + p.name + " finished in place " + g.ranking.size() + "!"); }
        List<Player> left = new ArrayList<>(); for (Player q : g.players) if (!g.ranking.contains(q)) left.add(q);
        if (left.size() <= 1) { if (left.size() == 1) g.ranking.add(left.get(0)); finish(true); return; }
        if (g.ranking.contains(p) || g.endTurn) { advance(); return; }
        if (g.extraUltra) {
            if (g.roll != null && g.roll == 6) g.pendingSixRolls++;                     // keep the roll earned by this 6 for after the UltraBoost roll
            g.rolled = false; setState(new TurnState.RollState(400)); g.say(g.message() + " " + p.name + " rolls again with the UltraBoost die!");    // a bot rolls by itself
            return;
        }
        if (g.roll != null && g.roll == 6) {
            g.rolled = false; setState(new TurnState.RollState(400)); g.say(g.message() + " " + p.name + " rolled a 6 – roll again!");    // a bot rolls by itself
            return;
        }
        if (g.pendingSixRolls > 0) {
            g.pendingSixRolls--; g.rolled = false; setState(new TurnState.RollState(400)); g.say(g.message() + " " + p.name + " still has the extra roll from the 6 – roll again!");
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
        setState(new TurnState.RollState(600));                                      // a bot rolls by itself
    }

    /**
     * Ends the game and sends {@link GameEvent.Type#GAME_OVER} once. The observers react: the
     * {@link HistorySaver} appends the result to the history CSV and opens the results screen,
     * the board and the side panel show the final state. Calling it again does nothing.
     * @param real false only for a game ended without a real winner
     */
    public void finish(boolean real) {
        if (state == TurnState.OVER) return;                                         // State pattern: a game ends only once
        Game g = game; saver.real = real; setState(TurnState.OVER);                 // every input is ignored from now on
        g.notifyObservers(GameEvent.Type.GAME_OVER);
    }

    /** Strategy pattern: the bot's level decides how it picks a piece (see {@link BotStrategy}). */
    int botPickMove() { return BotStrategy.forLevel(game.current().botLevel).pickMove(game); }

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
        while (game.pausedAt != 0 && !worker.isShutdown()) { pausePoint(); sleep(Math.max(ms, AFTER_RESUME_MS)); }
        pausePoint();
    }
    /** After Resume a bot waits this long before it acts, so the players see the dice and whose turn it is. */
    private static final long AFTER_RESUME_MS = 1000;
    /** Thrown on the game-flow thread when the game was left in the middle of a step, so that the step stops at once. */
    private static final class GameLeft extends RuntimeException { GameLeft() { super(null, null, false, false); } }
    /** Holds the game flow while the pause menu is open: a piece stops where it is and goes on after Resume. */
    private void pausePoint() {
        while (game.pausedAt != 0 && !worker.isShutdown()) {
            try { Thread.sleep(20); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
        }
        if (worker.isShutdown()) throw new GameLeft();
    }
    /** The time of one animation step; it also holds while the game is paused. */
    private void pace(long ms) { sleep(ms); pausePoint(); }
    private static void sleep(long ms) { if (FAST) return; try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
}
