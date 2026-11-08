import Model.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;

/**
 * Automated checks of the setup rules and the history CSV (no window).
 * All files are created in a temporary folder; the real data folder is never touched.
 */
public class SetupHistoryTest {
    static final String GOOD_ROW = "7,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04";
    static int pass = 0, fail = 0, fileNumber = 0;
    static Path tmp;

    static void check(boolean ok, String message) {
        if (ok) pass++; else fail++;
        System.out.println((ok ? "PASS " : "FAIL ") + message);
    }

    static GameSetup validSetup() {
        GameSetup s = new GameSetup();
        s.count = 2;
        s.names[0] = "Ana";
        s.names[1] = "Ben";
        return s;
    }

    static Path newFile() {
        return tmp.resolve("history" + (++fileNumber) + ".csv");
    }

    static HistoryRepository repoWith(String... rows) throws IOException {
        Path file = newFile();
        Files.write(file, (HistoryRepository.HEADER + "\r\n" + String.join("\r\n", rows) + "\r\n").getBytes(StandardCharsets.UTF_8));
        return new HistoryRepository(file);
    }

    static HistoryRepository unreadableRepo() throws IOException {
        Path file = newFile();
        byte[] start = (HistoryRepository.HEADER + "\r\n" + GOOD_ROW + "\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] bytes = java.util.Arrays.copyOf(start, start.length + 1);
        bytes[start.length] = (byte) 0xE9;   // not valid UTF-8 on its own
        Files.write(file, bytes);
        return new HistoryRepository(file);
    }

    static HistoryRecord record(int id) {
        return new HistoryRecord(id, Difficulty.EASY, "03/11/2026;13:25:13", new String[]{"P1", "P0", "", ""}, "00:00:13");
    }

    static void checkRejected(String row, String message) throws IOException {
        HistoryRepository.LoadResult r = repoWith(GOOD_ROW, row).load();
        check(r.records.size() == 1 && r.invalidRows == 1, "invalid row skipped and counted: " + message);
    }

    static void setupRules() {
        check(validSetup().valid(), "setup: two different names are valid");

        GameSetup s = validSetup();
        s.names[0] = "   ";
        check(!s.nameError(0).isEmpty() && !s.valid(), "setup: blank name is rejected");

        s = validSetup();
        s.names[0] = "A".repeat(15);
        check(s.nameError(0).isEmpty(), "setup: 15 characters are accepted");
        s.names[0] = "A".repeat(16);
        check(!s.nameError(0).isEmpty() && !s.valid(), "setup: 16 characters are rejected");

        s = validSetup();
        s.names[0] = "A,B";
        check(s.nameError(0).equals("Commas are not allowed.") && !s.valid(), "setup: comma is rejected");

        s = validSetup();
        s.names[1] = " ana ";
        check(s.nameError(0).isEmpty() && !s.nameError(1).isEmpty() && !s.valid(), "setup: duplicate ignoring case and spaces is reported on the later player");

        s = validSetup();
        s.names[1] = null;
        check(!s.nameError(1).isEmpty() && !s.valid(), "setup: missing name is rejected without a crash");

        s = validSetup();
        s.animals[1] = s.animals[0];
        check(!s.valid(), "setup: two players cannot share an animal");

        s = validSetup();
        s.animals[1] = null;
        check(!s.valid(), "setup: every player needs an animal");

        s = validSetup();
        s.names[2] = s.names[0];
        s.animals[3] = s.animals[0];
        check(s.valid(), "setup: unused player slots are ignored");

        for (int count : new int[]{1, 5}) {
            s = validSetup();
            s.count = count;
            check(!s.valid(), "setup: " + count + " players are rejected");
        }

        s = validSetup();
        s.difficulty = null;
        check(!s.valid(), "setup: a difficulty is required");

        s = validSetup();
        s.names[0] = "  Ana ";
        List<Player> players = s.players();
        check(players.size() == 2 && players.get(0).name.equals("Ana") && players.get(1).animal == s.animals[1], "setup: players are created with trimmed names");

        boolean refused = false;
        try {
            new GameSetup().players();
        } catch (IllegalStateException e) {
            refused = true;
        }
        check(refused, "setup: players cannot be created from an invalid setup");
    }

    static void reading() throws IOException {
        HistoryRepository.LoadResult r = new HistoryRepository(newFile()).load();
        check(r.missing && r.readError == null && r.records.isEmpty(), "load: missing file is reported as missing");

        r = repoWith(GOOD_ROW).load();
        HistoryRecord h = r.records.get(0);
        check(r.records.size() == 1 && r.invalidRows == 0 && !r.missing, "load: valid row is read");
        check(h.gameId == 7 && h.difficulty == Difficulty.HARD && h.timestamp.equals("19/10/2026;12:01:00") && h.places[3].equals("Muhammed") && h.duration.equals("01:05:04") && h.playerCount() == 4, "load: every column is read");

        r = repoWith("1,hard,19/10/2026; 12:01:00 ,Mor,Noy,Safa,Muhammed,01:05:04").load();
        check(r.invalidRows == 0 && r.records.get(0).timestamp.equals("19/10/2026;12:01:00"), "load: template spacing in the timestamp is accepted");

        r = repoWith("2,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13").load();
        check(r.invalidRows == 0 && r.records.get(0).playerCount() == 2, "load: empty places for a 2-player game are accepted");

        r = repoWith(GOOD_ROW, "", "   ", GOOD_ROW).load();
        check(r.records.size() == 2 && r.invalidRows == 0, "load: blank lines are ignored");

        Path empty = newFile();
        Files.createFile(empty);
        r = new HistoryRepository(empty).load();
        check(r.records.isEmpty() && r.invalidRows == 0 && r.readError == null && !r.missing, "load: empty file has no records");

        checkRejected("1,hard,19/10/2026;12:01:00,Mor,Noy,Safa,01:05:04", "too few columns");
        checkRejected("1,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,Extra,01:05:04", "too many columns");
        checkRejected("x,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04", "ID is not a number");
        checkRejected("0,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04", "ID is not positive");
        checkRejected("1,brutal,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04", "unknown difficulty");
        checkRejected("1,hard,2026-10-19;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04", "wrong date format");
        checkRejected("1,hard,31/02/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04", "date does not exist");
        checkRejected("1,hard,19/10/2026;25:01:00,Mor,Noy,Safa,Muhammed,01:05:04", "time does not exist");
        checkRejected("1,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,1:05", "wrong duration format");
        checkRejected("1,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,00:75:00", "duration minutes over 59");
        checkRejected("1,hard,19/10/2026;12:01:00,,Noy,Safa,Muhammed,01:05:04", "no winner");
        checkRejected("1,hard,19/10/2026;12:01:00,Mor,,Safa,,01:05:04", "gap between places");
        checkRejected("1,hard,19/10/2026;12:01:00,Mor,,,,01:05:04", "only one player");

        r = unreadableRepo().load();
        check(r.readError != null && !r.missing && r.records.isEmpty(), "load: unreadable file is an error, not a missing file");
    }

    static void gameIds() throws IOException {
        check(new HistoryRepository(newFile()).nextGameId() == 1, "next ID: 1 when there is no file");
        check(repoWith("3,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13", GOOD_ROW, "5,easy,03/11/2026;13:25:13,P1,P0,,,00:00:13").nextGameId() == 8, "next ID: one more than the highest, wherever it is");

        boolean refused = false;
        try {
            unreadableRepo().nextGameId();
        } catch (IOException e) {
            refused = true;
        }
        check(refused, "next ID: refused when the file cannot be read, so no ID is reused");
    }

    static void writing() throws IOException {
        Path file = tmp.resolve("new-folder").resolve("history.csv");
        HistoryRepository repo = new HistoryRepository(file);
        repo.append(record(1));
        repo.append(record(2));
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        String row = "easy,03/11/2026;13:25:13,P1,P0,,,00:00:13\r\n";
        check(text.equals(HistoryRepository.HEADER + "\r\n1," + row + "2," + row), "append: creates folder and header once, with CRLF line ends");
        check(repo.load().records.size() == 2 && repo.load().invalidRows == 0, "append: written rows can be read back");

        Path empty = newFile();
        Files.createFile(empty);
        new HistoryRepository(empty).append(record(1));
        check(Files.readAllLines(empty).get(0).equals(HistoryRepository.HEADER), "append: empty file gets the header");

        Path noNewline = newFile();
        Files.write(noNewline, (HistoryRepository.HEADER + "\r\n" + GOOD_ROW).getBytes(StandardCharsets.UTF_8));
        HistoryRepository cut = new HistoryRepository(noNewline);
        cut.append(record(8));
        check(cut.load().records.size() == 2 && cut.load().invalidRows == 0, "append: starts a new line if the file does not end with one");

        repo = new HistoryRepository(newFile());
        repo.append(new HistoryRecord(1, Difficulty.EASY, "03/11/2026;13:25:13", new String[]{"A,B", "C\nD", null, ""}, "00:00:13"));
        HistoryRepository.LoadResult r = repo.load();
        check(r.invalidRows == 0 && r.records.get(0).places[0].equals("A B") && r.records.get(0).places[1].equals("C D"), "append: commas and line breaks in names cannot break the row");

        boolean refused = false;
        try {
            repo.append(new HistoryRecord(2, Difficulty.EASY, "03/11/2026;13:25:13", new String[]{"A", "B"}, "00:00:13"));
        } catch (IllegalArgumentException e) {
            refused = true;
        }
        check(refused, "append: a record without four places is refused");

        Path folder = tmp.resolve("a-folder");
        Files.createDirectory(folder);
        boolean failed = false;
        try {
            new HistoryRepository(folder).append(record(1));
        } catch (IOException e) {
            failed = true;
        }
        check(failed, "append: a write failure is reported to the caller");
    }

    static void exporting() throws IOException {
        HistoryRepository repo = repoWith(GOOD_ROW);
        Path target = newFile();
        Files.write(target, "old".getBytes(StandardCharsets.UTF_8));
        repo.exportTo(target);
        check(java.util.Arrays.equals(Files.readAllBytes(target), Files.readAllBytes(repo.file())), "export: exact copy, replacing an older file");

        boolean failed = false;
        Path nothing = newFile();
        try {
            new HistoryRepository(newFile()).exportTo(nothing);
        } catch (IOException e) {
            failed = e.getMessage().equals("No games have been saved yet.");
        }
        check(failed && !Files.exists(nothing), "export: clear message when there is no history yet");
    }

    public static void main(String[] args) throws Exception {
        tmp = Files.createTempDirectory("ludo-history");
        setupRules();
        reading();
        gameIds();
        writing();
        exporting();
        System.out.println("\n" + pass + " passed, " + fail + " failed");
        System.exit(fail == 0 ? 0 : 1);
    }
}
