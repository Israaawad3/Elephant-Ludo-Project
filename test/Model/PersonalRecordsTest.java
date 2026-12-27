package Model;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

/**
 * JUnit 4 unit tests of the personal records on the game-over screen, {@link PersonalRecords} (bonus).
 * Test IDs PR-01 … PR-22. Developer: Israa Awad. One assert per test (TA feedback).
 * The games are built in memory, so no file is read or written.
 */
public class PersonalRecordsTest {

    /** @return a finished game with the given level, length and places (first = winner) */
    private static HistoryRecord game(int id, Difficulty d, String duration, String... places) {
        String[] four = {"", "", "", ""};
        System.arraycopy(places, 0, four, 0, places.length);
        return new HistoryRecord(id, d, "20/12/2026;10:00:00", four, duration);
    }

    /** @return the kinds of the records of {@code game} after the games {@code before} */
    private static List<PersonalRecords.Kind> kinds(List<HistoryRecord> before, HistoryRecord game) {
        List<PersonalRecords.Kind> k = new ArrayList<>();
        for (PersonalRecords.Record r : PersonalRecords.forGame(before, game)) k.add(r.kind);
        return k;
    }

    /** @return the record of the given kind, or null */
    private static PersonalRecords.Record find(List<HistoryRecord> before, HistoryRecord game, PersonalRecords.Kind kind) {
        for (PersonalRecords.Record r : PersonalRecords.forGame(before, game)) if (r.kind == kind) return r;
        return null;
    }

    private static final List<HistoryRecord> NONE = Collections.emptyList();
    /** Mor has already won on Easy (10 minutes) and lost on Easy to Noy. */
    private static final List<HistoryRecord> MOR_WON_EASY = Arrays.asList(
        game(1, Difficulty.EASY, "00:10:00", "Mor", "Noy"),
        game(2, Difficulty.EASY, "00:15:00", "Noy", "Mor"));

    /* ---------- first win ---------- */

    /** PR-01: the winner of the very first game gets "first win". */
    @Test
    public void firstGameEverIsAFirstWin() {
        assertEquals(PersonalRecords.Kind.FIRST_WIN, kinds(NONE, game(1, Difficulty.EASY, "00:10:00", "Mor", "Noy")).get(0));
    }

    /** PR-02: a winner who never played before is told it is the first game and the first win. */
    @Test
    public void newWinnerTextSaysFirstGameAndFirstWin() {
        assertEquals("First game and first win for Mor!", find(NONE, game(1, Difficulty.EASY, "00:10:00", "Mor", "Noy"), PersonalRecords.Kind.FIRST_WIN).text);
    }

    /** PR-03: a winner who lost before is told it is the first win ever. */
    @Test
    public void earlierLoserTextSaysFirstWinEver() {
        assertEquals("First win ever for Noy!", find(Arrays.asList(game(1, Difficulty.EASY, "00:10:00", "Mor", "Noy")),
            game(2, Difficulty.EASY, "00:10:00", "Noy", "Mor"), PersonalRecords.Kind.FIRST_WIN).text);
    }

    /** PR-04: a player with an earlier win gets no "first win". */
    @Test
    public void secondWinIsNotAFirstWin() {
        assertFalse(kinds(MOR_WON_EASY, game(3, Difficulty.EASY, "00:20:00", "Mor", "Noy")).contains(PersonalRecords.Kind.FIRST_WIN));
    }

    /** PR-05: names are compared ignoring case: "MOR" has already won as "Mor". */
    @Test
    public void namesAreComparedIgnoringCase() {
        assertFalse(kinds(MOR_WON_EASY, game(3, Difficulty.EASY, "00:20:00", "MOR", "Noy")).contains(PersonalRecords.Kind.FIRST_WIN));
    }

    /* ---------- first win on a level ---------- */

    /** PR-06: Mor won on Easy before, so a win on Hard is the first win on Hard. */
    @Test
    public void firstWinOnANewLevel() {
        assertTrue(kinds(MOR_WON_EASY, game(3, Difficulty.HARD, "01:00:00", "Mor", "Noy")).contains(PersonalRecords.Kind.FIRST_WIN_ON_LEVEL));
    }

    /** PR-07: the text names the level. */
    @Test
    public void firstWinOnLevelTextNamesTheLevel() {
        assertEquals("Mor's first win on Hard!", find(MOR_WON_EASY, game(3, Difficulty.HARD, "01:00:00", "Mor", "Noy"), PersonalRecords.Kind.FIRST_WIN_ON_LEVEL).text);
    }

    /* ---------- fastest win and fastest game ---------- */

    /** PR-08: faster than Mor's earlier Easy win (10 min) – a new personal record. */
    @Test
    public void fasterWinIsAPersonalRecord() {
        assertTrue(kinds(MOR_WON_EASY, game(3, Difficulty.EASY, "00:08:00", "Mor", "Noy")).contains(PersonalRecords.Kind.FASTEST_WIN));
    }

    /** PR-09: the personal record text shows the new time. */
    @Test
    public void personalRecordTextShowsTheTime() {
        assertEquals("New personal record: Mor's fastest Easy win (00:08:00)!",
            find(MOR_WON_EASY, game(3, Difficulty.EASY, "00:08:00", "Mor", "Noy"), PersonalRecords.Kind.FASTEST_WIN).text);
    }

    /** PR-10: exactly as long as the earlier best is not a new record (it must be faster). */
    @Test
    public void equalTimeIsNoPersonalRecord() {
        assertFalse(kinds(MOR_WON_EASY, game(3, Difficulty.EASY, "00:10:00", "Mor", "Noy")).contains(PersonalRecords.Kind.FASTEST_WIN));
    }

    /** PR-11: shorter than every earlier Easy game – the fastest Easy game ever. */
    @Test
    public void shortestGameOnALevelIsALevelRecord() {
        assertTrue(kinds(MOR_WON_EASY, game(3, Difficulty.EASY, "00:08:00", "Noy", "Mor")).contains(PersonalRecords.Kind.LEVEL_RECORD));
    }

    /** PR-12: the first game on a level is not a level record (there is nothing to beat). */
    @Test
    public void firstGameOnALevelIsNoLevelRecord() {
        assertFalse(kinds(MOR_WON_EASY, game(3, Difficulty.HARD, "00:01:00", "Mor", "Noy")).contains(PersonalRecords.Kind.LEVEL_RECORD));
    }

    /* ---------- streaks and milestones ---------- */

    /** PR-13: Mor won the two earlier games and this one – three in a row. */
    @Test
    public void threeWinsInARowIsAStreak() {
        List<HistoryRecord> before = Arrays.asList(game(1, Difficulty.EASY, "00:10:00", "Mor", "Noy"), game(2, Difficulty.EASY, "00:10:00", "Mor", "Safa"));
        assertTrue(kinds(before, game(3, Difficulty.EASY, "00:20:00", "Mor", "Noy")).contains(PersonalRecords.Kind.WIN_STREAK));
    }

    /** PR-14: games without the winner do not break the streak (Noy and Safa played game 2 without Mor). */
    @Test
    public void gamesWithoutTheWinnerDoNotBreakTheStreak() {
        List<HistoryRecord> before = Arrays.asList(game(1, Difficulty.EASY, "00:10:00", "Mor", "Noy"), game(2, Difficulty.EASY, "00:10:00", "Noy", "Safa"),
            game(3, Difficulty.EASY, "00:10:00", "Mor", "Safa"));
        assertEquals("Mor has won 3 games in a row!", find(before, game(4, Difficulty.EASY, "00:20:00", "Mor", "Noy"), PersonalRecords.Kind.WIN_STREAK).text);
    }

    /** PR-15: a lost game breaks the streak (Mor lost game 2), so two wins in a row are not celebrated. */
    @Test
    public void aLossBreaksTheStreak() {
        assertFalse(kinds(MOR_WON_EASY, game(3, Difficulty.EASY, "00:20:00", "Mor", "Noy")).contains(PersonalRecords.Kind.WIN_STREAK));
    }

    /** PR-16: the 5th win is a milestone. */
    @Test
    public void fifthWinIsAMilestone() {
        List<HistoryRecord> before = new ArrayList<>();
        for (int i = 1; i <= 4; i++) before.add(game(i, Difficulty.EASY, "00:10:00", "Mor", "Noy"));
        assertEquals("Mor's 5th win!", find(before, game(5, Difficulty.EASY, "00:20:00", "Mor", "Noy"), PersonalRecords.Kind.WIN_MILESTONE).text);
    }

    /** PR-17: 100 is a milestone (every 50th win). */
    @Test
    public void hundredthWinIsAMilestone() { assertTrue(PersonalRecords.isMilestone(100)); }

    /** PR-18: 6 is not a milestone. */
    @Test
    public void sixthWinIsNoMilestone() { assertFalse(PersonalRecords.isMilestone(6)); }

    /** PR-19: ordinals – 11th, 12th and 13th end with "th", not "st", "nd", "rd". */
    @Test
    public void ordinalOfEleven() { assertEquals("11th", PersonalRecords.ordinal(11)); }

    /* ---------- first games ---------- */

    /** PR-20: the players who play for the first time are named together, without the winner. */
    @Test
    public void newcomersAreNamedTogether() {
        assertEquals("Safa and Dan", find(MOR_WON_EASY, game(3, Difficulty.EASY, "00:20:00", "Noy", "Safa", "Mor", "Dan"), PersonalRecords.Kind.FIRST_GAME).player);
    }

    /* ---------- the game itself in the history ---------- */

    /** PR-21: when the history already contains the game (same ID), the game is not compared with itself. */
    @Test
    public void gameInTheHistoryIsNotComparedWithItself() {
        HistoryRecord g = game(1, Difficulty.EASY, "00:10:00", "Mor", "Noy");
        assertEquals(PersonalRecords.Kind.FIRST_WIN, kinds(Arrays.asList(g), g).get(0));
    }

    /** PR-22: the records are in the order of their kinds, the most special first (first win before first game). */
    @Test
    public void recordsAreInKindOrder() {
        List<PersonalRecords.Kind> k = kinds(NONE, game(1, Difficulty.EASY, "00:10:00", "Mor", "Noy"));
        assertEquals(Arrays.asList(PersonalRecords.Kind.FIRST_WIN, PersonalRecords.Kind.FIRST_GAME), k);
    }
}
