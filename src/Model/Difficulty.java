package Model;

import java.util.function.Supplier;

/** Difficulty levels and their board / dice configuration (SRS 3.2.3, project description). */
public enum Difficulty {
    EASY("Easy", "easy", 'E', 15, 0, 4, 0, 0, null, 0, 1, EasyBoardCreator::new),
    MEDIUM("Medium", "medium", 'M', 17, 1, 8, 2, 2, "Boost", 3, 2, MediumBoardCreator::new),
    HARD("Hard", "hard", 'H', 19, 2, 12, 3, 3, "UltraBoost", 6, 3, HardBoardCreator::new);

    public final String label, csv; public final char letter;
    /** grid size, offset of the inner 15x15 board, safe squares, questions per question level, surprise squares */
    public final int gridSize, offset, safeSquares, questionsPerLevel, surpriseSquares;
    /** name of the multiplier die (null on Easy) and its number of faces */
    public final String multiplierDie; public final int multiplierFaces;
    /** steps forward / back for a question of this level */
    public final int questionSteps;
    /** makes the Factory Method creator of this level's board */
    private final Supplier<BoardCreator> creator;

    Difficulty(String label, String csv, char letter, int g, int o, int safe, int q, int s, String die, int faces, int qSteps,
               Supplier<BoardCreator> creator) {
        this.label = label; this.csv = csv; this.letter = letter; this.gridSize = g; this.offset = o; this.safeSquares = safe;
        this.questionsPerLevel = q; this.surpriseSquares = s; this.multiplierDie = die; this.multiplierFaces = faces; this.questionSteps = qSteps;
        this.creator = creator;
    }

    /**
     * Factory Method pattern: the creator that builds this level's board, so that no code has to choose the
     * board with a switch on the level.
     * @return a new {@link EasyBoardCreator}, {@link MediumBoardCreator} or {@link HardBoardCreator}
     */
    public BoardCreator boardCreator() { return creator.get(); }
    /**
     * @param s a level name as stored in the history CSV: easy, medium or hard (any case)
     * @return the matching level
     * @throws IllegalArgumentException if the name is not a level
     */
    public static Difficulty fromCsv(String s) {
        for (Difficulty d : values()) if (d.csv.equalsIgnoreCase(s.trim())) return d;
        throw new IllegalArgumentException("Unknown difficulty: " + s);
    }
    /** @return a one-line description of the level's board, dice and special squares, for the setup screen */
    public String info() {
        switch (this) {
            case EASY: return "Basic 52-square board · regular die · 4 safe, 4 arrow, 4 start squares";
            case MEDIUM: return "Adds a 64-square outer track · regular + Boost die · 8 safe, 8 arrow, 6 question, 2 surprise";
            default: return "Adds 64- and 72-square outer tracks · regular + UltraBoost die · 12 safe, 12 arrow, 9 question, 3 surprise";
        }
    }
    /** @return a short description of the tracks of this level */
    public String trackInfo() {
        switch (this) {
            case EASY: return "52-square track";
            case MEDIUM: return "52-square track + 64-square outer track";
            default: return "52-square track + 64- and 72-square outer tracks";
        }
    }
}
