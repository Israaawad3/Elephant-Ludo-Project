package Model;

/** A legal move of one piece for the current roll. */
public class Move {
    public final int piece; public final boolean enter; public final int steps, target; public final boolean partial;
    public Move(int piece, boolean enter, int steps, int target, boolean partial) {
        this.piece = piece; this.enter = enter; this.steps = steps; this.target = target; this.partial = partial;
    }
}
