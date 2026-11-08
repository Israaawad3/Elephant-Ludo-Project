package Model;

/** The four player characters. Each animal has its own color and castle on the board. */
public enum Animal {
    CAT("Cat", "red", "crown"),
    BIRD("Bird", "green", "star"),
    RABBIT("Rabbit", "yellow", "crescent"),
    FROG("Frog", "blue", "clover");

    private final String displayName, colorName, symbolName;

    Animal(String displayName, String colorName, String symbolName) {
        this.displayName = displayName; this.colorName = colorName; this.symbolName = symbolName;
    }
    /** @return the animal's name shown to players, for example "Cat" */
    public String displayName() { return displayName; }
    /** @return the player color of this animal: red, green, yellow or blue */
    public String colorName() { return colorName; }
    /** @return the name of the symbol drawn next to the color, so color is never the only cue */
    public String symbolName() { return symbolName; }
    /** "Cat – red (crown)" */
    public String label() { return displayName + " – " + colorName + " (" + symbolName + ")"; }

    /** Clockwise castle order starting top-left: bird (green), rabbit (yellow), frog (blue), cat (red). */
    public static final Animal[] BOARD_ORDER = {BIRD, RABBIT, FROG, CAT};
    /** @return the castle position of this animal on the board, 0–3 clockwise from the top-left (see {@link #BOARD_ORDER}) */
    public int boardIndex() { for (int i = 0; i < 4; i++) if (BOARD_ORDER[i] == this) return i; return 0; }
}
