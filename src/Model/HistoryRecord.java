package Model;

/** One row of the history CSV file (template columns). */
public class HistoryRecord {
    public final int gameId; public final Difficulty difficulty; public final String timestamp, duration;
    public final String[] places;   // up to 4 names, finishing order ("" if unused)
    public HistoryRecord(int gameId, Difficulty d, String timestamp, String[] places, String duration) {
        this.gameId = gameId; this.difficulty = d; this.timestamp = timestamp; this.places = places; this.duration = duration;
    }
    public int playerCount() { int n = 0; for (String s : places) if (s != null && !s.isBlank()) n++; return n; }
}
