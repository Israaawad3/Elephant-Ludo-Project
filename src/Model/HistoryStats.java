package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Statistics of the saved games (bonus: statistics screen). Everything is computed from the rows of the
 * history CSV ({@link HistoryRepository#load()}), so the course template is never changed and nothing
 * else is stored. Pure Java, no Swing (MVC – Model).
 * <p>
 * A player is recognised by the name only, ignoring case (the setup screen does not allow two players with
 * the same name in one game, also ignoring case). The name is shown as it was written in the newest game.
 */
public final class HistoryStats {
    /** The statistics of one player. */
    public static final class PlayerStats {
        /** The name as written in the newest game of this player. */
        public final String name;
        int games, wins, placeSum;
        long winSeconds;
        Difficulty hardestWin;
        int fastestWinSeconds = -1;

        PlayerStats(String name) { this.name = name; }

        /** @return how many saved games this player took part in */
        public int games() { return games; }
        /** @return how many games this player won (1st place) */
        public int wins() { return wins; }
        /** @return the wins in percent of the games played, rounded to a whole number (0 when no games) */
        public int winRatePercent() { return games == 0 ? 0 : (int) Math.round(100.0 * wins / games); }
        /** @return the average finishing place (1.0 = always first), or 0 when no games */
        public double averagePlace() { return games == 0 ? 0 : (double) placeSum / games; }
        /** @return the hardest level this player has won on, or null if the player never won */
        public Difficulty hardestWin() { return hardestWin; }
        /** @return the length of this player's fastest win in seconds, or -1 if the player never won */
        public int fastestWinSeconds() { return fastestWinSeconds; }
    }

    private final int games;
    private final Map<Difficulty, Integer> perLevel = new EnumMap<>(Difficulty.class);
    private final long totalSeconds;
    private final HistoryRecord longest, shortest;
    private final List<PlayerStats> players;

    private HistoryStats(int games, long totalSeconds, HistoryRecord longest, HistoryRecord shortest, List<PlayerStats> players) {
        this.games = games; this.totalSeconds = totalSeconds; this.longest = longest; this.shortest = shortest; this.players = players;
    }

    /**
     * Computes the statistics of the games of one level, or of all games.
     *
     * @param records the valid rows of the history file, in file order (oldest first)
     * @param level   only the games of this level, or null for all games
     * @return the statistics; with no matching games all counts are 0 and the lists are empty
     */
    public static HistoryStats of(List<HistoryRecord> records, Difficulty level) {
        Map<String, PlayerStats> byName = new LinkedHashMap<>();
        Map<Difficulty, Integer> perLevel = new EnumMap<>(Difficulty.class);
        int games = 0; long total = 0; HistoryRecord longest = null, shortest = null;
        for (HistoryRecord r : records) {
            if (level != null && r.difficulty != level) continue;
            games++;
            perLevel.merge(r.difficulty, 1, Integer::sum);
            int sec = seconds(r.duration);
            total += sec;
            if (longest == null || sec > seconds(longest.duration)) longest = r;
            if (shortest == null || sec < seconds(shortest.duration)) shortest = r;
            for (int place = 0; place < r.places.length; place++) {
                String name = r.places[place];
                if (name == null || name.isBlank()) continue;
                String key = key(name);
                PlayerStats old = byName.remove(key);                      // re-insert: the newest spelling of the name wins
                PlayerStats p = new PlayerStats(name.trim());
                if (old != null) copy(old, p);
                byName.put(key, p);
                p.games++;
                p.placeSum += place + 1;
                if (place == 0) {
                    p.wins++;
                    if (p.hardestWin == null || r.difficulty.ordinal() > p.hardestWin.ordinal()) p.hardestWin = r.difficulty;
                    if (p.fastestWinSeconds < 0 || sec < p.fastestWinSeconds) p.fastestWinSeconds = sec;
                }
            }
        }
        List<PlayerStats> list = new ArrayList<>(byName.values());
        list.sort(LEADERBOARD);
        HistoryStats s = new HistoryStats(games, total, longest, shortest, Collections.unmodifiableList(list));
        s.perLevel.putAll(perLevel);
        return s;
    }

    /** Leaderboard order: most wins, then the best win rate, then the best (lowest) average place, then the name. */
    public static final Comparator<PlayerStats> LEADERBOARD = Comparator
        .comparingInt(PlayerStats::wins).reversed()
        .thenComparing(Comparator.comparingInt(PlayerStats::winRatePercent).reversed())
        .thenComparingDouble(PlayerStats::averagePlace)
        .thenComparing(p -> p.name.toLowerCase(Locale.ROOT));

    private static void copy(PlayerStats from, PlayerStats to) {
        to.games = from.games; to.wins = from.wins; to.placeSum = from.placeSum;
        to.hardestWin = from.hardestWin; to.fastestWinSeconds = from.fastestWinSeconds;
    }

    /** @return the name in the form used to compare players: trimmed, lower case */
    static String key(String name) { return name.trim().toLowerCase(Locale.ROOT); }

    /**
     * @param duration a game length as {@code HH:MM:SS} (as in the history file)
     * @return the length in seconds
     * @throws IllegalArgumentException if the text is not {@code HH:MM:SS}
     */
    public static int seconds(String duration) {
        String[] f = duration.trim().split(":");
        if (f.length != 3) throw new IllegalArgumentException("Not HH:MM:SS: " + duration);
        return Integer.parseInt(f[0]) * 3600 + Integer.parseInt(f[1]) * 60 + Integer.parseInt(f[2]);
    }

    /**
     * @param seconds a length in seconds (not negative)
     * @return the length as {@code HH:MM:SS}, the format of the history file
     */
    public static String format(long seconds) {
        return String.format("%02d:%02d:%02d", seconds / 3600, seconds % 3600 / 60, seconds % 60);
    }

    /** @return the number of games counted */
    public int games() { return games; }
    /**
     * @param level a difficulty level
     * @return the number of counted games played on that level
     */
    public int gamesOn(Difficulty level) { return perLevel.getOrDefault(level, 0); }
    /** @return the average game length in whole seconds (rounded), 0 when there are no games */
    public long averageSeconds() { return games == 0 ? 0 : Math.round((double) totalSeconds / games); }
    /** @return the average game length as {@code HH:MM:SS} */
    public String averageDuration() { return format(averageSeconds()); }
    /** @return the longest game (the first one if several are equally long), or null when there are no games */
    public HistoryRecord longest() { return longest; }
    /** @return the shortest game (the first one if several are equally short), or null when there are no games */
    public HistoryRecord shortest() { return shortest; }
    /** @return every player, in leaderboard order ({@link #LEADERBOARD}); unmodifiable */
    public List<PlayerStats> players() { return players; }
    /**
     * @param name a player name (any case)
     * @return that player's statistics, or null if the name is in no counted game
     */
    public PlayerStats player(String name) {
        String k = key(name);
        for (PlayerStats p : players) if (key(p.name).equals(k)) return p;
        return null;
    }
}
