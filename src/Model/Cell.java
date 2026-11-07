package Model;

/** One square of the board. */
public class Cell {
    public enum Kind { TRACK, HOME }
    public enum Special { NONE, SAFE, QUESTION, SURPRISE }

    public final int row, col;
    public Kind kind = Kind.TRACK;
    public Animal homeOwner;          // owner of a home-path square
    public Animal startOwner;         // start square (#) of this animal
    public Animal arrowOwner;         // arrow square of this animal
    public char arrowDir;             // → ↓ ← ↑
    public Special special = Special.NONE;
    public Difficulty questionLevel;  // level of a question square

    public Cell(int row, int col) { this.row = row; this.col = col; }
    public String key() { return Board.key(row, col); }
}
