package Model;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * JUnit 4 unit tests of the game history file in {@link HistoryRepository} (reading, invalid rows, game IDs,
 * saving, creating a missing file). Test IDs HT-01 … HT-25. Developer: Israa Awad.
 * One assert per test (TA feedback): a failing assert stops the test and the asserts after it would never run,
 * so a case with several expected values has one test for each value.
 * Every test uses its own temporary folder, so the real history file is never touched.
 */
public class HistoryRepositoryTest {
    private static final String GOOD_ROW = "7,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04";
    private static final String TWO_PLAYER_ROW = "2,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13";
    private static final String IMPOSSIBLE_DATE_ROW = "1,hard,31/02/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04";
    private static final String GAP_BETWEEN_PLACES_ROW = "1,hard,19/10/2026;12:01:00,Mor,Noy,,Muhammed,01:05:04";

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Path file;
    private HistoryRepository repo;

    /** Fixture: a repository whose file does not exist yet. */
    @Before
    public void setUp() {
        file = tmp.getRoot().toPath().resolve("history.csv");
        repo = new HistoryRepository(file);
    }

    /** Writes the history file: the template header and then the given rows. */
    private void writeRows(String... rows) throws IOException {
        Files.write(file, (HistoryRepository.HEADER + "\r\n" + String.join("\r\n", rows) + "\r\n").getBytes(StandardCharsets.UTF_8));
    }

    /** Writes the history file with the given rows and loads it. */
    private HistoryRepository.LoadResult load(String... rows) throws IOException {
        writeRows(rows);
        return repo.load();
    }

    /** @return the game read from a file with the one valid row {@link #GOOD_ROW} */
    private HistoryRecord loadGoodRow() throws IOException {
        return load(GOOD_ROW).records.get(0);
    }

    /** @return a finished 2-player game with the given ID and places */
    private static HistoryRecord game(int id, String... places) {
        return new HistoryRecord(id, Difficulty.EASY, "03/11/2026;13:25:13", places, "00:00:13");
    }

    /* ---------- no history file (FR-HIS-02): reported as missing, no games, not an error ---------- */

    /** HT-01: loading when there is no file reports the file as missing. */
    @Test
    public void missingFileIsReportedAsMissing() {
        assertTrue(repo.load().missing);
    }

    /** HT-02: loading when there is no file gives no games. */
    @Test
    public void missingFileGivesNoGames() {
        assertTrue(repo.load().records.isEmpty());
    }

    /** HT-03: a missing file is not a read error (FR-HIS-02: "No games played yet", not an error). */
    @Test
    public void missingFileIsNotAReadError() {
        assertNull(repo.load().readError);
    }

    /* ---------- one valid row: every column is read ---------- */

    /** HT-04: a file with one valid row gives exactly one game. */
    @Test
    public void validRowGivesOneGame() throws IOException {
        assertEquals(1, load(GOOD_ROW).records.size());
    }

    /** HT-05: the game ID of a valid row is read. */
    @Test
    public void validRowGameIdIsRead() throws IOException {
        assertEquals(7, loadGoodRow().gameId);
    }

    /** HT-06: the difficulty of a valid row is read. */
    @Test
    public void validRowDifficultyIsRead() throws IOException {
        assertEquals(Difficulty.HARD, loadGoodRow().difficulty);
    }

    /** HT-07: the date and time of a valid row are read. */
    @Test
    public void validRowTimestampIsRead() throws IOException {
        assertEquals("19/10/2026;12:01:00", loadGoodRow().timestamp);
    }

    /** HT-08: the four places of a valid row are read, in order. */
    @Test
    public void validRowPlacesAreRead() throws IOException {
        assertArrayEquals(new String[]{"Mor", "Noy", "Safa", "Muhammed"}, loadGoodRow().places);
    }

    /** HT-09: the duration of a valid row is read. */
    @Test
    public void validRowDurationIsRead() throws IOException {
        assertEquals("01:05:04", loadGoodRow().duration);
    }

    /* ---------- a game of two players: empty 3rd and 4th places ---------- */

    /** HT-10: a game of two players (empty 3rd and 4th places) is not an invalid row. */
    @Test
    public void twoPlayerRowIsNotInvalid() throws IOException {
        assertEquals(0, load(TWO_PLAYER_ROW).invalidRows);
    }

    /** HT-11: a game of two players is read as a game with 2 players. */
    @Test
    public void twoPlayerRowHasTwoPlayers() throws IOException {
        assertThat(load(TWO_PLAYER_ROW).records.get(0).playerCount(), is(2));
    }

    /* ---------- invalid rows are skipped and counted ---------- */

    /** HT-12: a row with a date that does not exist (31 February) is not loaded. */
    @Test
    public void impossibleDateRowIsNotLoaded() throws IOException {
        assertTrue(load(IMPOSSIBLE_DATE_ROW).records.isEmpty());
    }

    /** HT-13: a row with a date that does not exist (31 February) is counted as invalid. */
    @Test
    public void impossibleDateRowIsCounted() throws IOException {
        assertEquals(1, load(IMPOSSIBLE_DATE_ROW).invalidRows);
    }

    /** HT-14: a row with a gap between the places (1st, 2nd and 4th, but no 3rd) is not loaded. */
    @Test
    public void gapBetweenPlacesRowIsNotLoaded() throws IOException {
        assertTrue(load(GAP_BETWEEN_PLACES_ROW).records.isEmpty());
    }

    /** HT-15: a row with a gap between the places (1st, 2nd and 4th, but no 3rd) is counted as invalid. */
    @Test
    public void gapBetweenPlacesRowIsCounted() throws IOException {
        assertEquals(1, load(GAP_BETWEEN_PLACES_ROW).invalidRows);
    }

    /* ---------- blank lines ---------- */

    /** HT-16: blank lines between two valid rows do not hide the games: both are loaded. */
    @Test
    public void blankLinesDoNotHideGames() throws IOException {
        assertEquals(2, load(GOOD_ROW, "", "   ", GOOD_ROW).records.size());
    }

    /** HT-17: blank lines are not counted as invalid rows. */
    @Test
    public void blankLinesAreNotCountedAsInvalid() throws IOException {
        assertEquals(0, load(GOOD_ROW, "", "   ", GOOD_ROW).invalidRows);
    }

    /* ---------- game IDs and saving ---------- */

    /** HT-18: the first game gets ID 1 when there is no file yet. */
    @Test
    public void firstGameIdIsOne() throws IOException {
        assertEquals(1, repo.nextGameId());
    }

    /** HT-19: no ID is given when the file cannot be read (here: not UTF-8), so an old ID is never used again. */
    @Test(expected = IOException.class)
    public void unreadableFileGivesNoId() throws IOException {
        Files.write(file, new byte[]{'a', '\n', (byte) 0xE9});
        repo.nextGameId();
    }

    /** HT-20: saving two games in a new file writes the header once and then one row for each game. */
    @Test
    public void headerIsWrittenOnce() throws IOException {
        repo.append(game(1, "P1", "P0", "", ""));
        repo.append(game(2, "P1", "P0", "", ""));
        assertEquals(List.of(HistoryRepository.HEADER,
                "1,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13",
                "2,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13"), Files.readAllLines(file));
    }

    /** Saves a game whose 1st place is "A,B" (a comma in the name) and loads the file again. */
    private HistoryRepository.LoadResult saveAndLoadNameWithComma() throws IOException {
        repo.append(game(1, "A,B", "Noy", "", ""));
        return repo.load();
    }

    /** HT-21: a game with a comma in a name is saved as a valid row (the comma cannot break the row). */
    @Test
    public void commaInNameKeepsTheRowValid() throws IOException {
        assertEquals(0, saveAndLoadNameWithComma().invalidRows);
    }

    /** HT-22: a comma in a name is saved as a space. */
    @Test
    public void commaInNameIsSavedAsSpace() throws IOException {
        assertEquals("A B", saveAndLoadNameWithComma().records.get(0).places[0]);
    }

    /** HT-23: a game that does not have exactly four places is refused. */
    @Test(expected = IllegalArgumentException.class)
    public void recordWithoutFourPlacesIsRefused() throws IOException {
        repo.append(game(1, "Mor", "Noy"));
    }

    /* ---------- creating a missing file at program start (NFR-12) ---------- */

    /** HT-24: when the file already exists, creating it at program start does nothing and returns false. */
    @Test
    public void existingFileIsNotCreatedAgain() throws IOException {
        writeRows(GOOD_ROW);
        assertFalse(repo.createIfMissing());
    }

    /** HT-25: creating the file at program start never changes a file that already exists (NFR-12). */
    @Test
    public void existingFileIsNeverChanged() throws IOException {
        writeRows(GOOD_ROW);
        byte[] before = Files.readAllBytes(file);
        repo.createIfMissing();
        assertArrayEquals(before, Files.readAllBytes(file));
    }
}
