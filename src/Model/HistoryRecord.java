package Model;

/** One finished game: one row of the history CSV file (see {@link HistoryRepository}). */
public class HistoryRecord {
    /** Unique number of the game, starting at 1. */
    public final int gameId;
    /** Difficulty the game was played on. */
    public final Difficulty difficulty;
    /** When the game ended, as {@code dd/MM/yyyy;HH:mm:ss}. */
    public final String timestamp;
    /** Length of the game, as {@code HH:MM:SS}. */
    public final String duration;
    /** Four player names in finishing order; unused places are empty. */
    public final String[] places;

    /**
     * @param gameId     unique number of the game
     * @param d          difficulty of the game
     * @param timestamp  when the game ended, as {@code dd/MM/yyyy;HH:mm:ss}
     * @param places     four player names in finishing order, unused places empty
     * @param duration   length of the game, as {@code HH:MM:SS}
     */
    public HistoryRecord(int gameId, Difficulty d, String timestamp, String[] places, String duration) {
        this.gameId = gameId;
        this.difficulty = d;
        this.timestamp = timestamp;
        this.places = places;
        this.duration = duration;
    }

    /** @return how many players took part in the game */
    public int playerCount() {
        int n = 0;
        for (String s : places) {
            if (s != null && !s.isBlank()) n++;
        }
        return n;
    }
}
