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
    public String displayName() { return displayName; }
    public String colorName() { return colorName; }
    public String symbolName() { return symbolName; }
    /** "Cat – red (crown)" */
    public String label() { return displayName + " – " + colorName + " (" + symbolName + ")"; }

    /** Clockwise castle order starting top-left: bird (green), rabbit (yellow), frog (blue), cat (red). */
    public static final Animal[] BOARD_ORDER = {BIRD, RABBIT, FROG, CAT};
    public int boardIndex() { for (int i = 0; i < 4; i++) if (BOARD_ORDER[i] == this) return i; return 0; }
}
