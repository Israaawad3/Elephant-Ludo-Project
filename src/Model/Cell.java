package Model;

/** One square of the board. */
public class Cell {
    /** Where a square is: on a shared track, or on a player's private home path. */
    public enum Kind { TRACK, HOME }
    /** The special effect of a shared-track square, placed at random at the start of each game. */
    public enum Special { NONE, SAFE, QUESTION, SURPRISE }

    public final int row, col;
    public Kind kind = Kind.TRACK;
    public Animal homeOwner;          // owner of a home-path square
    public Animal startOwner;         // start square (#) of this animal
    public Animal arrowOwner;         // arrow square of this animal
    public char arrowDir;             // → ↓ ← ↑
    public Special special = Special.NONE;
    public Difficulty questionLevel;  // level of a question square

    /**
     * Creates an ordinary square.
     * @param row grid row
     * @param col grid column
     */
    public Cell(int row, int col) { this.row = row; this.col = col; }
    /** @return the key of this square (see {@link Board#key}) */
    public String key() { return Board.key(row, col); }
}
