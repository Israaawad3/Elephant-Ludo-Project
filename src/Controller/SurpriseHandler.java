package Controller;

import Model.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Template Method pattern: defines the fixed skeleton of a surprise-square execution.
 *
 * <p>Every surprise shares two steps that never vary: showing the announcement dialog
 * (skipped for bots) and logging the message. The specific board effect is deferred
 * to concrete subclasses via {@link #applyEffect}.
 *
 * <pre>
 *   handle(p, k)          ← final template method
 *     show dialog          ← shared, skipped for bots
 *     log message          ← shared for all surprises
 *     applyEffect(p, k)   ← abstract: one concrete subclass per Surprise type
 * </pre>
 *
 * Use {@link #forType} to get the right handler for a {@link Surprise} outcome.
 */
abstract class SurpriseHandler {

    protected final Surprise type;
    protected final Game game;
    protected final GameUI ui;

    protected SurpriseHandler(Surprise type, Game game, GameUI ui) {
        this.type = type; this.game = game; this.ui = ui;
    }

    /**
     * Template method: announce the surprise (shared for all types), then apply the
     * specific effect. The dialog is skipped when a bot lands on the square.
     * @param p the player whose piece landed on the surprise square
     * @param k the piece index (0–3)
     */
    public final void handle(Player p, int k) {
        String text = type.text(p.name);
        if (!p.isBot) ui.showSurprise(type.title, text);     // bots skip the dialog
        game.say("Surprise – " + type.title + ": " + text);
        game.notifyObservers(GameEvent.Type.SURPRISE);          // sound in the view
        applyEffect(p, k);
    }

    /** The concrete board effect for this surprise type (one override per Surprise constant). */
    protected abstract void applyEffect(Player p, int k);

    /**
     * Returns the right handler for a surprise outcome (FR-SUR-01).
     * @param s   the drawn Surprise constant
     * @param game current game state
     * @param ui  the view interface (dialogs, choices)
     * @param ctrl the game controller (needed by handlers that move pieces or await input)
     * @param depth the landing-chain depth (passed through to any recursive land() call)
     */
    static SurpriseHandler forType(Surprise s, Game game, GameUI ui, GameController ctrl, int depth) {
        switch (s) {
            case FINISH:   return new FinishHandler(game, ui);
            case CASTLE:   return new CastleHandler(game, ui);
            case BACK3:    return new Back3Handler(game, ui, ctrl, depth);
            case LOSE:     return new LoseHandler(game, ui);
            case ULTRA:    return new UltraHandler(game, ui);
            case OPPONENT: return new OpponentHandler(game, ui, ctrl);
            default: throw new IllegalStateException("Unknown Surprise type: " + s);
        }
    }

    // ── Concrete handlers ────────────────────────────────────────────────────

    /** Moves the piece directly to the finish, bypassing blocks and the exact-finish rule. */
    private static class FinishHandler extends SurpriseHandler {
        FinishHandler(Game g, GameUI ui) { super(Surprise.FINISH, g, ui); }
        @Override protected void applyEffect(Player p, int k) { p.pieces[k] = game.finish(); game.fire(); game.notifyObservers(GameEvent.Type.PIECE_FINISHED, game.keyOf(p, p.pieces[k])); }
    }

    /** Returns the piece to its castle. */
    private static class CastleHandler extends SurpriseHandler {
        CastleHandler(Game g, GameUI ui) { super(Surprise.CASTLE, g, ui); }
        @Override protected void applyEffect(Player p, int k) { p.pieces[k] = -1; game.fire(); }
    }

    /** Moves the piece back 3 steps (stops at the start square), then re-triggers any special square. */
    private static class Back3Handler extends SurpriseHandler {
        private final GameController ctrl; private final int depth;
        Back3Handler(Game g, GameUI ui, GameController ctrl, int depth) {
            super(Surprise.BACK3, g, ui); this.ctrl = ctrl; this.depth = depth;
        }
        @Override protected void applyEffect(Player p, int k) {
            if (ctrl.moveBy(p, k, -3)) ctrl.land(p, k, depth + 1);
        }
    }

    /** Marks the player to skip their next turn. */
    private static class LoseHandler extends SurpriseHandler {
        LoseHandler(Game g, GameUI ui) { super(Surprise.LOSE, g, ui); }
        @Override protected void applyEffect(Player p, int k) { p.skipNextTurn = true; game.endTurn = true; game.fire(); }
    }

    /** Grants an immediate extra roll with the regular + UltraBoost dice. */
    private static class UltraHandler extends SurpriseHandler {
        UltraHandler(Game g, GameUI ui) { super(Surprise.ULTRA, g, ui); }
        @Override protected void applyEffect(Player p, int k) { game.extraUltra = true; }
    }

    /**
     * Move-an-opponent-back handler (FR-SUR-03, FR-SUR-04).
     * Bots choose the opponent and the piece with their {@link BotStrategy}; humans use the UI dialogs.
     */
    private static class OpponentHandler extends SurpriseHandler {
        private final GameController ctrl;
        OpponentHandler(Game g, GameUI ui, GameController ctrl) { super(Surprise.OPPONENT, g, ui); this.ctrl = ctrl; }
        @Override protected void applyEffect(Player p, int k) {
            List<Player> opps = new ArrayList<>();
            for (Player q : game.players) if (q != p && !game.piecesMovableBack(q).isEmpty()) opps.add(q);
            if (opps.isEmpty()) {
                game.say(game.message() + " No opponent has a piece that can move back, so the outcome is cancelled.");
                return;
            }
            BotStrategy bot = p.isBot ? BotStrategy.forLevel(p.botLevel) : null;
            Player opp = bot != null ? bot.pickOpponent(game, p, opps) : ui.chooseOpponent(opps);
            int d = p.isBot ? (1 + game.random.nextInt(6)) : ui.rollForOpponent(opp);
            int back = (d + 1) / 2;                                                     // half, rounded up
            List<Integer> ks = game.piecesMovableBack(opp);
            int kk = ks.get(0);
            // (Integer) cast: without it Java unboxes the null "click on the board" answer of the window and crashes
            Integer direct = ks.size() > 1 ? (bot != null ? (Integer) bot.pickPieceToPushBack(game, p, opp, ks, back) : ui.choosePieceDirectly(opp, ks)) : null;
            if (direct != null) {
                kk = direct;
            } else if (ks.size() > 1) {
                TurnState.ChooseState choose = new TurnState.ChooseState();            // State pattern: wait for the click
                game.chooserPlayer = opp; game.chooserPieces = ks; ctrl.setState(choose);
                game.say("Choose one of " + opp.name + "'s pieces (pulsing) to move back " + back + " step" + (back > 1 ? "s" : "") + ".");
                try { kk = choose.choice.get(); } catch (Exception e) { kk = ks.get(0); }
                game.chooserPlayer = null; game.chooserPieces = new ArrayList<>();
            }
            game.say(opp.name + "'s piece moves back " + back + " step" + (back > 1 ? "s" : "") + ".");
            if (ctrl.moveBy(opp, kk, -back)) ctrl.capture(opp, kk);                    // capture only if the piece moved
        }
    }
}
