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
 * saving, creating a missing file). Test IDs HT-01 … HT-12. Developer: Israa Awad.
 * Every test uses its own temporary folder, so the real history file is never touched.
 */
public class HistoryRepositoryTest {
    private static final String GOOD_ROW = "7,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04";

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

    /** @return a finished 2-player game with the given ID and places */
    private static HistoryRecord game(int id, String... places) {
        return new HistoryRecord(id, Difficulty.EASY, "03/11/2026;13:25:13", places, "00:00:13");
    }

    /** HT-01: loading when there is no file reports "missing" and no games – it is not an error (FR-HIS-02). */
    @Test
    public void missingFileIsReported() {
        HistoryRepository.LoadResult r = repo.load();
        assertTrue(r.missing);
        assertTrue(r.records.isEmpty());
        assertNull(r.readError);
    }

    /** HT-02: every column of a valid row is read. */
    @Test
    public void validRowIsRead() throws IOException {
        writeRows(GOOD_ROW);
        HistoryRepository.LoadResult r = repo.load();
        assertEquals(1, r.records.size());
        HistoryRecord h = r.records.get(0);
        assertEquals(7, h.gameId);
        assertEquals(Difficulty.HARD, h.difficulty);
        assertEquals("19/10/2026;12:01:00", h.timestamp);
        assertArrayEquals(new String[]{"Mor", "Noy", "Safa", "Muhammed"}, h.places);
        assertEquals("01:05:04", h.duration);
    }

    /** HT-03: a game of two players has empty 3rd and 4th places and is valid. */
    @Test
    public void twoPlayerRowIsValid() throws IOException {
        writeRows("2,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13");
        HistoryRepository.LoadResult r = repo.load();
        assertEquals(0, r.invalidRows);
        assertThat(r.records.get(0).playerCount(), is(2));
    }

    /** HT-04: a row with a date that does not exist (31 February) is skipped and counted. */
    @Test
    public void impossibleDateIsInvalid() throws IOException {
        writeRows("1,hard,31/02/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04");
        HistoryRepository.LoadResult r = repo.load();
        assertTrue(r.records.isEmpty());
        assertEquals(1, r.invalidRows);
    }

    /** HT-05: a row with a gap between the places (1st, 2nd and 4th, but no 3rd) is skipped and counted. */
    @Test
    public void gapBetweenPlacesIsInvalid() throws IOException {
        writeRows("1,hard,19/10/2026;12:01:00,Mor,Noy,,Muhammed,01:05:04");
        HistoryRepository.LoadResult r = repo.load();
        assertTrue(r.records.isEmpty());
        assertEquals(1, r.invalidRows);
    }

    /** HT-06: blank lines are ignored and are not counted as invalid rows. */
    @Test
    public void blankLinesAreIgnored() throws IOException {
        writeRows(GOOD_ROW, "", "   ", GOOD_ROW);
        HistoryRepository.LoadResult r = repo.load();
        assertEquals(2, r.records.size());
        assertEquals(0, r.invalidRows);
    }

    /** HT-07: the first game gets ID 1 when there is no file yet. */
    @Test
    public void firstGameIdIsOne() throws IOException {
        assertEquals(1, repo.nextGameId());
    }

    /** HT-08: no ID is given when the file cannot be read (here: not UTF-8), so an old ID is never used again. */
    @Test(expected = IOException.class)
    public void unreadableFileGivesNoId() throws IOException {
        Files.write(file, new byte[]{'a', '\n', (byte) 0xE9});
        repo.nextGameId();
    }

    /** HT-09: saving two games in a new file writes the header once and then one row for each game. */
    @Test
    public void headerIsWrittenOnce() throws IOException {
        repo.append(game(1, "P1", "P0", "", ""));
        repo.append(game(2, "P1", "P0", "", ""));
        assertEquals(List.of(HistoryRepository.HEADER,
                "1,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13",
                "2,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13"), Files.readAllLines(file));
    }

    /** HT-10: a comma in a name is saved as a space, so it cannot break the row. */
    @Test
    public void commaInNameCannotBreakTheRow() throws IOException {
        repo.append(game(1, "A,B", "Noy", "", ""));
        HistoryRepository.LoadResult r = repo.load();
        assertEquals(0, r.invalidRows);
        assertEquals("A B", r.records.get(0).places[0]);
    }

    /** HT-11: a game that does not have exactly four places is refused. */
    @Test(expected = IllegalArgumentException.class)
    public void recordWithoutFourPlacesIsRefused() throws IOException {
        repo.append(game(1, "Mor", "Noy"));
    }

    /** HT-12: creating the file at program start never changes a file that already exists (NFR-12). */
    @Test
    public void existingFileIsNeverChanged() throws IOException {
        writeRows(GOOD_ROW);
        byte[] before = Files.readAllBytes(file);
        assertFalse(repo.createIfMissing());
        assertArrayEquals(before, Files.readAllBytes(file));
    }
}
