package Model;

/** A legal move of one piece for the current roll. */
public class Move {
    public final int piece; public final boolean enter; public final int steps, target; public final boolean partial;
    /**
     * @param piece index of the piece (0–3)
     * @param enter true if the piece leaves the castle to its start square
     * @param steps the number of steps of the roll
     * @param target the route position where the piece will stop
     * @param partial true if a Double Block stops the piece before {@code target} would be reached
     */
    public Move(int piece, boolean enter, int steps, int target, boolean partial) {
        this.piece = piece; this.enter = enter; this.steps = steps; this.target = target; this.partial = partial;
    }
}
