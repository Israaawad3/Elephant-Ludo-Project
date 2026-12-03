package Controller;

import Model.*;
import java.util.concurrent.CompletableFuture;

/**
 * State pattern (iteration 2, Samah): the phase of the current turn.
 *
 * <p>What the game does when the player presses <i>Roll</i>, presses <i>OK – continue</i> or clicks a piece
 * depends on the phase of the turn. Before this pattern, every action of {@link GameController} started with
 * {@code if (game.phase == ...)} checks. Now each phase is one class:
 *
 * <pre>
 *   GameController (Context)  ── holds ──▶  TurnState (State)
 *     rollClicked()   → state.roll(ctl)            RollState     – waiting for Roll
 *     passClicked()   → state.pass(ctl)            MoveState     – waiting for a piece of the current player
 *     pieceClicked()  → state.pieceClicked(...)    NoMoveState   – no legal move, waiting for "OK – continue"
 *     setState(s)     → s.enter(ctl)               ChooseState   – waiting for an opponent's piece (surprise)
 *                                                  BUSY          – the game-flow thread is working, input ignored
 *                                                  OVER          – the game has ended, input ignored
 * </pre>
 *
 * <ul>
 *   <li>An action that is not allowed in a phase is simply not overridden (the default does nothing), so a
 *       double click or a click at the wrong moment can never start a second roll or move.</li>
 *   <li>{@link #enter} is the entry action of a phase, run by {@link GameController#setState}. A bot plays
 *       through it: {@code RollState}, {@code MoveState} and {@code NoMoveState} start the bot's next step there,
 *       so the bot code exists once per state instead of after every change of phase.</li>
 *   <li>{@link #phase()} is the name of the state the View reads ({@code Game.phase}), so the View and the
 *       Model do not depend on these Controller classes (MVC is kept).</li>
 * </ul>
 */
abstract class TurnState {

    /** @return the phase shown by the View for this state (copied to {@code Game.phase}) */
    abstract Game.Phase phase();

    /** Entry action, called by {@link GameController#setState} right after the state becomes active. */
    void enter(GameController ctl) { }

    /** The player pressed Roll. Ignored unless overridden. */
    void roll(GameController ctl) { }

    /** The player confirmed that no move is possible. Ignored unless overridden. */
    void pass(GameController ctl) { }

    /**
     * The player clicked a piece. Ignored unless overridden.
     * @param owner the player who owns the clicked piece
     * @param k the index of the piece (0–3)
     */
    void pieceClicked(GameController ctl, Player owner, int k) { }

    @Override public String toString() { return phase().name(); }

    // ── Concrete states ─────────────────────────────────────────────────────

    /** The game-flow thread is working (animation, dialog, dice): every action of the player is ignored. */
    static final TurnState BUSY = new TurnState() { Game.Phase phase() { return Game.Phase.BUSY; } };

    /**
     * The game has ended: every action is ignored (set by GameController.afterMove after finish()).
     * {@link GameController#finish} also checks this phase, so a game can never end (and be saved) twice.
     */
    static final TurnState OVER = new TurnState() { Game.Phase phase() { return Game.Phase.OVER; } };

    /** Waiting for the current player to roll (start of a turn or an extra roll). */
    static final class RollState extends TurnState {
        /** how long a bot "thinks" before it rolls by itself, in milliseconds */
        private final long botDelay;
        /** @param botDelay the pause before a bot rolls by itself (600 at the start of a turn, 400 for an extra roll) */
        RollState(long botDelay) { this.botDelay = botDelay; }
        Game.Phase phase() { return Game.Phase.ROLL; }
        /** Entry action: a bot rolls by itself after its pause. */
        @Override void enter(GameController ctl) {
            if (ctl.game().current().isBot) ctl.botStep(botDelay, () -> ctl.roll(null));
        }
        @Override void roll(GameController ctl) {
            ctl.setState(BUSY);
            ctl.runLater(() -> ctl.roll(null));
        }
    }

    /** The dice were rolled and at least one piece can move: waiting for a click on a pulsing piece. */
    static final class MoveState extends TurnState {
        Game.Phase phase() { return Game.Phase.MOVE; }
        /** Entry action: a bot picks its move (with its level's {@link BotStrategy}). */
        @Override void enter(GameController ctl) {
            Game g = ctl.game();
            if (g.current().isBot && !g.moves.isEmpty()) ctl.botStep(500, () -> ctl.move(ctl.botPickMove()));
        }
        @Override void pieceClicked(GameController ctl, Player owner, int k) {
            Game g = ctl.game();
            if (owner != g.current() || !g.moves.containsKey(k)) return;          // not a movable piece of this player
            ctl.setState(BUSY);
            ctl.runLater(() -> ctl.move(k));
        }
    }

    /** The dice were rolled but nothing can move: waiting for "OK – continue". */
    static final class NoMoveState extends TurnState {
        Game.Phase phase() { return Game.Phase.NO_MOVE; }
        /** Entry action: a bot does not wait for "OK – continue", it continues by itself. */
        @Override void enter(GameController ctl) {
            if (ctl.game().current().isBot) ctl.botStep(400, ctl::afterMove);
        }
        @Override void pass(GameController ctl) {
            ctl.setState(BUSY);
            ctl.runLater(ctl::afterMove);
        }
    }

    /**
     * "Move an opponent back" surprise (FR-SUR-04): the game-flow thread waits on {@link #choice} until the player
     * clicks one of the pulsing pieces of the chosen opponent ({@code Game.chooserPlayer / chooserPieces}).
     */
    static final class ChooseState extends TurnState {
        final CompletableFuture<Integer> choice = new CompletableFuture<>();
        Game.Phase phase() { return Game.Phase.CHOOSE; }
        @Override void pieceClicked(GameController ctl, Player owner, int k) {
            Game g = ctl.game();
            if (owner != g.chooserPlayer || !g.chooserPieces.contains(k)) return;
            ctl.setState(BUSY); g.fire();
            choice.complete(k);
        }
    }
}
