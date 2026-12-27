package Model;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * JUnit 4 unit tests of the statistics screen's calculations in {@link HistoryStats} (bonus). Test IDs HS-01 … HS-27.
 * Developer: Israa Awad. One assert per test (TA feedback).
 * The games are built in memory, so no file is read or written.
 */
public class HistoryStatsTest {
    private List<HistoryRecord> games;
    private HistoryStats all;

    /** @return a finished game with the given level, length and places (first = winner) */
    private static HistoryRecord game(int id, Difficulty d, String duration, String... places) {
        String[] four = {"", "", "", ""};
        System.arraycopy(places, 0, four, 0, places.length);
        return new HistoryRecord(id, d, "20/12/2026;10:00:00", four, duration);
    }

    /**
     * Fixture – four games, oldest first:
     * 1 easy 00:10:00 Mor, Noy · 2 hard 01:00:00 Noy, Mor, Safa · 3 easy 00:20:00 Mor, Safa · 4 medium 00:30:00 mor, Noy, Safa, Dan.
     */
    @Before
    public void setUp() {
        games = Arrays.asList(
            game(1, Difficulty.EASY, "00:10:00", "Mor", "Noy"),
            game(2, Difficulty.HARD, "01:00:00", "Noy", "Mor", "Safa"),
            game(3, Difficulty.EASY, "00:20:00", "Mor", "Safa"),
            game(4, Difficulty.MEDIUM, "00:30:00", "mor", "Noy", "Safa", "Dan"));
        all = HistoryStats.of(games, null);
    }

    /* ---------- the whole history ---------- */

    /** HS-01: every game is counted when no level is chosen. */
    @Test
    public void countsAllGames() { assertEquals(4, all.games()); }

    /** HS-02: games per level – two Easy games. */
    @Test
    public void countsEasyGames() { assertEquals(2, all.gamesOn(Difficulty.EASY)); }

    /** HS-03: games per level – one Hard game. */
    @Test
    public void countsHardGames() { assertEquals(1, all.gamesOn(Difficulty.HARD)); }

    /** HS-04: average length: (600 + 3600 + 1200 + 1800) / 4 = 1800 seconds. */
    @Test
    public void averageLengthInSeconds() { assertEquals(1800, all.averageSeconds()); }

    /** HS-05: the average length is shown in the history format HH:MM:SS. */
    @Test
    public void averageLengthAsText() { assertEquals("00:30:00", all.averageDuration()); }

    /** HS-06: the longest game is game 2 (one hour). */
    @Test
    public void longestGame() { assertEquals(2, all.longest().gameId); }

    /** HS-07: the shortest game is game 1 (ten minutes). */
    @Test
    public void shortestGame() { assertEquals(1, all.shortest().gameId); }

    /* ---------- players ---------- */

    /** HS-08: "Mor" and "mor" are the same player, so there are four players, not five. */
    @Test
    public void namesAreComparedIgnoringCase() { assertEquals(4, all.players().size()); }

    /** HS-09: the leaderboard starts with the player with the most wins (Mor, 3 wins). */
    @Test
    public void mostWinsLeadsTheBoard() { assertEquals("mor", all.players().get(0).name); }

    /** HS-10: the name is shown as written in the newest game ("mor" in game 4). */
    @Test
    public void newestSpellingOfTheNameIsShown() { assertEquals("mor", all.player("MOR").name); }

    /** HS-11: Mor played all four games. */
    @Test
    public void gamesOfAPlayer() { assertEquals(4, all.player("Mor").games()); }

    /** HS-12: Mor won three of them. */
    @Test
    public void winsOfAPlayer() { assertEquals(3, all.player("Mor").wins()); }

    /** HS-13: win rate 3 of 4 = 75 %. */
    @Test
    public void winRateOfAPlayer() { assertEquals(75, all.player("Mor").winRatePercent()); }

    /** HS-14: Noy's places 2, 1, 2 → average place 5 / 3. */
    @Test
    public void averagePlaceOfAPlayer() { assertEquals(5.0 / 3, all.player("Noy").averagePlace(), 1e-9); }

    /** HS-15: the hardest level Mor won on is Medium (wins on Easy, Easy, Medium). */
    @Test
    public void hardestWinOfAPlayer() { assertEquals(Difficulty.MEDIUM, all.player("Mor").hardestWin()); }

    /** HS-16: Mor's fastest win is game 1, 600 seconds. */
    @Test
    public void fastestWinOfAPlayer() { assertEquals(600, all.player("Mor").fastestWinSeconds()); }

    /** HS-17: a player who never won has no hardest win. */
    @Test
    public void playerWithoutWinsHasNoHardestWin() { assertNull(all.player("Safa").hardestWin()); }

    /** HS-18: a player who never won has win rate 0. */
    @Test
    public void playerWithoutWinsHasWinRateZero() { assertEquals(0, all.player("Dan").winRatePercent()); }

    /** HS-19: Safa and Dan both have no win; Safa (average place 8 / 3) is ranked above Dan (place 4), so Dan is last. */
    @Test
    public void tieIsBrokenByAveragePlace() { assertEquals("Dan", all.players().get(3).name); }

    /** HS-20: a name that is in no game gives null. */
    @Test
    public void unknownPlayerIsNull() { assertNull(all.player("Nobody")); }

    /* ---------- one level, and no games ---------- */

    /** HS-21: the Easy filter counts only the two Easy games. */
    @Test
    public void levelFilterCountsOnlyThatLevel() { assertEquals(2, HistoryStats.of(games, Difficulty.EASY).games()); }

    /** HS-22: with the Hard filter Mor has one game and no win. */
    @Test
    public void levelFilterAppliesToPlayers() { assertEquals(0, HistoryStats.of(games, Difficulty.HARD).player("Mor").wins()); }

    /** HS-23: no games – the average length is 0, not a division by zero. */
    @Test
    public void noGamesAverageIsZero() { assertEquals(0, HistoryStats.of(Collections.emptyList(), null).averageSeconds()); }

    /** HS-24: no games – there is no longest game. */
    @Test
    public void noGamesNoLongestGame() { assertNull(HistoryStats.of(Collections.emptyList(), null).longest()); }

    /* ---------- the duration format ---------- */

    /** HS-25: "01:02:03" is 3723 seconds. */
    @Test
    public void durationToSeconds() { assertEquals(3723, HistoryStats.seconds("01:02:03")); }

    /** HS-26: 3723 seconds are written as "01:02:03". */
    @Test
    public void secondsToDuration() { assertEquals("01:02:03", HistoryStats.format(3723)); }

    /** HS-27: a length that is not HH:MM:SS is refused. */
    @Test(expected = IllegalArgumentException.class)
    public void badDurationIsRefused() { HistoryStats.seconds("12:30"); }
}
