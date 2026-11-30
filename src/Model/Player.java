package Model;

/** A player with four pieces. Piece position: -1 = castle, 0 = start square, last index = finish. */
public class Player {
    public final String name;
    public final Animal animal;
    public final int[] pieces = {-1, -1, -1, -1};
    public boolean skipNextTurn;
    /** true if this player is controlled by the computer */
    public final boolean isBot;
    /** AI difficulty for bot players: 0 = Easy (random), 1 = Medium (capture/safety), 2 = Hard (strategic). Unused for human players. */
    public final int botLevel;
    /** per-game stats tracked by GameController */
    public int questionsAsked, questionsCorrect, capturesMade;

    /**
     * Creates a player with all four pieces in the castle.
     * @param name the name entered on the setup screen
     * @param animal the chosen animal (and color)
     * @param isBot true if the player is computer-controlled
     * @param botLevel AI difficulty: 0 Easy, 1 Medium, 2 Hard
     */
    public Player(String name, Animal animal, boolean isBot, int botLevel) { this.name = name; this.animal = animal; this.isBot = isBot; this.botLevel = botLevel; }
    /** Creates a bot with medium AI (level 1). */
    public Player(String name, Animal animal, boolean isBot) { this(name, animal, isBot, 1); }
    /** Creates a human player. */
    public Player(String name, Animal animal) { this(name, animal, false, 0); }
    @Override public String toString() { return name; }
}
