package Model;

/** A player with four pieces. Piece position: -1 = castle, 0 = start square, last index = finish. */
public class Player {
    public final String name;
    public final Animal animal;
    public final int[] pieces = {-1, -1, -1, -1};
    public boolean skipNextTurn;

    /**
     * Creates a player with all four pieces in the castle.
     * @param name the name entered on the setup screen
     * @param animal the chosen animal (and color)
     */
    public Player(String name, Animal animal) { this.name = name; this.animal = animal; }
    @Override public String toString() { return name; }
}
