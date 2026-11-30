package Model;

/**
 * Observer pattern – the notification the Subject ({@link Game}) sends to its {@link GameObserver}s.
 * The type tells an observer what changed, so each observer can react only to the events it cares about.
 */
public final class GameEvent {
    /** What changed in the game. */
    public enum Type {
        /** The dice were rolled (regular die and, on Medium/Hard, the multiplier die). */
        DICE_ROLLED,
        /** A piece moved one square (sent for every step of the animation). */
        PIECE_MOVED,
        /** A new status message was shown (it is also added to the move log). */
        MESSAGE,
        /** The turn passed to the next player. */
        TURN_CHANGED,
        /** Any other change, for example the phase (waiting for a roll, a move or a choice). */
        STATE_CHANGED,
        /** The game ended: the final ranking is known ({@link Game#finalRanking()}). Sent once. */
        GAME_OVER
    }

    /** What changed. */
    public final Type type;
    /** The game that changed (the Subject). */
    public final Game game;

    /**
     * @param type what changed
     * @param game the game that changed
     */
    public GameEvent(Type type, Game game) { this.type = type; this.game = game; }

    @Override public String toString() { return "GameEvent[" + type + "]"; }
}
