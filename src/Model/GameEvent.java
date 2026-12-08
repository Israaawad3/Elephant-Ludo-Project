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
        GAME_OVER,
        /** A piece was captured and sent back to its castle ({@link GameEvent#key} = the square). */
        CAPTURE,
        /** A piece reached the finish ({@link GameEvent#key} = the finish). */
        PIECE_FINISHED,
        /** A question was answered correctly. */
        ANSWER_RIGHT,
        /** A question was answered wrongly. */
        ANSWER_WRONG,
        /** A surprise square was triggered. */
        SURPRISE
    }

    /** What changed. */
    public final Type type;
    /** The game that changed (the Subject). */
    public final Game game;
    /** The square the event happened on (for CAPTURE and PIECE_FINISHED), or null. */
    public final String key;

    /**
     * @param type what changed
     * @param game the game that changed
     */
    public GameEvent(Type type, Game game) { this(type, game, null); }

    /**
     * @param type what changed
     * @param game the game that changed
     * @param key the square it happened on, or null
     */
    public GameEvent(Type type, Game game, String key) { this.type = type; this.game = game; this.key = key; }

    @Override public String toString() { return "GameEvent[" + type + (key == null ? "" : " " + key) + "]"; }
}
