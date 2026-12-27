package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Personal records of a finished game (bonus, shown on the game-over screen): a first win, a first win on a
 * level, a win streak, a milestone win, a player's fastest win on a level, the fastest game ever on a level and
 * the players who played their first game. They are found by comparing the new game with the games before it
 * in the history file, so nothing is stored besides the course CSV. Pure Java, no Swing (MVC – Model).
 * Players are recognised by name, ignoring case, as in {@link HistoryStats}.
 */
public final class PersonalRecords {
    private PersonalRecords() {}

    /** The win counts that are celebrated (also every further 50th win). */
    private static final int[] MILESTONES = {5, 10, 25};
    /** The shortest win streak that is celebrated. */
    public static final int MIN_STREAK = 3;

    /** What kind of record. The list from {@link #forGame} is in this order, the most special first. */
    public enum Kind {
        /** The winner's first win ever. */
        FIRST_WIN,
        /** The winner's first win on this level (after wins on other levels). */
        FIRST_WIN_ON_LEVEL,
        /** The winner won {@link #MIN_STREAK} or more of their games in a row. */
        WIN_STREAK,
        /** The winner's 5th, 10th, 25th, 50th, 100th… win. */
        WIN_MILESTONE,
        /** The winner's fastest win on this level (after earlier wins on it). */
        FASTEST_WIN,
        /** The shortest game ever played on this level (after earlier games on it). */
        LEVEL_RECORD,
        /** One or more players played their first game. */
        FIRST_GAME
    }

    /** One record: its kind, who it belongs to and the sentence shown to the players. */
    public static final class Record {
        /** What kind of record. */
        public final Kind kind;
        /** The player (or players, "Noy and Safa") it belongs to; empty for {@link Kind#LEVEL_RECORD}. */
        public final String player;
        /** The sentence shown on the game-over screen. */
        public final String text;

        Record(Kind kind, String player, String text) { this.kind = kind; this.player = player; this.text = text; }

        @Override public String toString() { return kind + ": " + text; }
    }

    /**
     * Finds the personal records of a finished game.
     *
     * @param history the valid rows of the history file, oldest first; it may already contain the game itself
     *                (same game ID), and then only the rows before it are compared
     * @param game    the finished game (its first place is the winner)
     * @return the records, most special first ({@link Kind} order); empty if there is nothing to celebrate
     */
    public static List<Record> forGame(List<HistoryRecord> history, HistoryRecord game) {
        List<HistoryRecord> before = new ArrayList<>();
        for (HistoryRecord r : history) {
            if (game.gameId > 0 && r.gameId == game.gameId) break;    // the game itself: only earlier rows count
            before.add(r);
        }
        List<Record> out = new ArrayList<>();
        String winner = game.places[0] == null ? "" : game.places[0].trim();
        if (winner.isEmpty()) return out;
        String w = HistoryStats.key(winner);
        int sec = HistoryStats.seconds(game.duration);
        String level = game.difficulty.label;

        int winsBefore = 0, levelWinsBefore = 0, fastestLevelWin = -1, fastestLevelGame = -1;
        boolean winnerPlayedBefore = false;
        for (HistoryRecord r : before) {
            int s = HistoryStats.seconds(r.duration);
            if (r.difficulty == game.difficulty && (fastestLevelGame < 0 || s < fastestLevelGame)) fastestLevelGame = s;
            if (played(r, w)) winnerPlayedBefore = true;
            if (!won(r, w)) continue;
            winsBefore++;
            if (r.difficulty == game.difficulty) {
                levelWinsBefore++;
                if (fastestLevelWin < 0 || s < fastestLevelWin) fastestLevelWin = s;
            }
        }
        int wins = winsBefore + 1;

        if (winsBefore == 0) {
            out.add(new Record(Kind.FIRST_WIN, winner, winnerPlayedBefore ? "First win ever for " + winner + "!" : "First game and first win for " + winner + "!"));
        } else if (levelWinsBefore == 0) {
            out.add(new Record(Kind.FIRST_WIN_ON_LEVEL, winner, winner + "'s first win on " + level + "!"));
        }
        int streak = 1;
        for (int i = before.size() - 1; i >= 0; i--) {                 // the winner's own games, newest first
            HistoryRecord r = before.get(i);
            if (!played(r, w)) continue;
            if (!won(r, w)) break;
            streak++;
        }
        if (streak >= MIN_STREAK) out.add(new Record(Kind.WIN_STREAK, winner, winner + " has won " + streak + " games in a row!"));
        if (winsBefore > 0 && isMilestone(wins)) out.add(new Record(Kind.WIN_MILESTONE, winner, winner + "'s " + ordinal(wins) + " win!"));
        if (levelWinsBefore > 0 && sec < fastestLevelWin) {
            out.add(new Record(Kind.FASTEST_WIN, winner, "New personal record: " + winner + "'s fastest " + level + " win (" + HistoryStats.format(sec) + ")!"));
        }
        if (fastestLevelGame >= 0 && sec < fastestLevelGame) {
            out.add(new Record(Kind.LEVEL_RECORD, "", "Fastest " + level + " game ever: " + HistoryStats.format(sec) + "!"));
        }
        List<String> newcomers = new ArrayList<>();
        for (int i = 1; i < game.places.length; i++) {                  // the winner's first game is already in FIRST_WIN
            String name = game.places[i];
            if (name == null || name.isBlank()) continue;
            String k = HistoryStats.key(name);
            boolean seen = false;
            for (HistoryRecord r : before) if (played(r, k)) { seen = true; break; }
            if (!seen) newcomers.add(name.trim());
        }
        if (!newcomers.isEmpty()) {
            String names = joinNames(newcomers);
            out.add(new Record(Kind.FIRST_GAME, names, "First game for " + names + " – welcome!"));
        }
        return Collections.unmodifiableList(out);
    }

    /** @return true if the player (name key) took part in the game */
    private static boolean played(HistoryRecord r, String key) {
        for (String p : r.places) if (p != null && !p.isBlank() && HistoryStats.key(p).equals(key)) return true;
        return false;
    }

    /** @return true if the player (name key) won the game */
    private static boolean won(HistoryRecord r, String key) {
        return r.places[0] != null && HistoryStats.key(r.places[0]).equals(key);
    }

    /**
     * @param wins a number of wins
     * @return true for 5, 10, 25 and every multiple of 50
     */
    static boolean isMilestone(int wins) {
        for (int m : MILESTONES) if (wins == m) return true;
        return wins > 0 && wins % 50 == 0;
    }

    /**
     * @param n a positive number
     * @return the number as an English ordinal: 1st, 2nd, 3rd, 4th, 11th, 21st…
     */
    static String ordinal(int n) {
        int last2 = n % 100, last = n % 10;
        String suffix = last2 >= 11 && last2 <= 13 ? "th" : last == 1 ? "st" : last == 2 ? "nd" : last == 3 ? "rd" : "th";
        return n + suffix;
    }

    /** @return "A", "A and B" or "A, B and C" */
    private static String joinNames(List<String> names) {
        if (names.size() == 1) return names.get(0);
        return String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.get(names.size() - 1);
    }
}
