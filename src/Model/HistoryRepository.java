package Model;

import java.io.FileNotFoundException;
import java.nio.file.FileAlreadyExistsException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and appends the game history, using the course's CSV template file unchanged:
 * <pre>gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),1st_place_name,2nd_place_name,3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)</pre>
 * Rows are UTF-8 and end with CRLF. Place columns are empty when fewer than four people played.
 */
public class HistoryRepository {
    /** The first line of the file, exactly as in the course template. */
    public static final String HEADER = "gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),1st_place_name,2nd_place_name,3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)";

    private static final int COLUMNS = 8;
    private static final int PLACES = 4;
    private static final String LINE_END = "\r\n";
    private static final String DURATION_PATTERN = "\\d{2}:[0-5]\\d:[0-5]\\d";
    private static final DateTimeFormatter TIMESTAMP =
        DateTimeFormatter.ofPattern("dd/MM/uuuu;HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);
    private static final String READ_ERROR =
        "The history file could not be read. Close it if it is open in another program, and make sure it is saved as UTF-8.";

    private final Path file;

    /** What {@link HistoryRepository#load()} found in the file. */
    public static class LoadResult {
        /** The valid rows, in file order. */
        public final List<HistoryRecord> records = new ArrayList<>();
        /** Number of rows skipped because they do not follow the template. */
        public int invalidRows;
        /** True if the file does not exist yet, which is normal before the first game ends. */
        public boolean missing;
        /** A message for the user if the file exists but could not be read, otherwise null. */
        public String readError;
    }

    /** @param file location of the CSV file; it does not have to exist yet */
    public HistoryRepository(Path file) {
        this.file = file;
    }

    /** @return location of the CSV file */
    public Path file() {
        return file;
    }

    /**
     * Loads all valid rows; invalid rows are skipped and counted (FR-HIS-02). The first line is
     * always treated as the header. This method never throws: problems are reported in the result.
     *
     * @return the rows found, and any problem with the file
     */
    public LoadResult load() {
        LoadResult result = new LoadResult();
        if (!Files.exists(file)) {
            result.missing = true;
            return result;
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            result.readError = READ_ERROR;
            return result;
        }
        for (String line : lines.subList(Math.min(1, lines.size()), lines.size())) {
            if (line.isBlank()) continue;
            try {
                result.records.add(parse(line));
            } catch (RuntimeException e) {
                result.invalidRows++;
            }
        }
        return result;
    }

    /** Converts one row to a record, or throws a RuntimeException if it does not follow the template. */
    private static HistoryRecord parse(String line) {
        String[] fields = line.split(",", -1);
        if (fields.length != COLUMNS) throw new IllegalArgumentException("columns");

        int id = Integer.parseInt(fields[0].trim());
        if (id <= 0) throw new IllegalArgumentException("gameID");

        Difficulty difficulty = Difficulty.fromCsv(fields[1]);

        String timestamp = fields[2].trim().replace("; ", ";");
        LocalDateTime.parse(timestamp, TIMESTAMP);

        String duration = fields[7].trim();
        if (!duration.matches(DURATION_PATTERN)) throw new IllegalArgumentException("duration");

        String[] places = new String[PLACES];
        for (int i = 0; i < PLACES; i++) {
            places[i] = fields[3 + i].trim();
            if (i > 0 && !places[i].isEmpty() && places[i - 1].isEmpty()) throw new IllegalArgumentException("gap in places");
        }
        if (places[1].isEmpty()) throw new IllegalArgumentException("fewer than two players");

        return new HistoryRecord(id, difficulty, timestamp, places, duration);
    }

    /**
     * Recreates a missing history file with the template header, so the file exists from the
     * first start of the program (NFR-12). An existing file is never changed, even if it is
     * empty or invalid, so no saved game can be lost.
     *
     * @return true if the file was created, false if it already existed
     * @throws IOException if the file or its folder cannot be created
     */
    public boolean createIfMissing() throws IOException {
        if (Files.exists(file)) return false;
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        try {
            Files.write(file, (HEADER + LINE_END).getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (FileAlreadyExistsException e) {
            return false;   // created by someone else in the meantime: keep that file
        }
        return true;
    }

    /**
     * Finds the ID for the next game: one more than the highest valid ID in the file.
     *
     * @return the next game ID, 1 if there are no games yet
     * @throws IOException if the file exists but cannot be read, because any ID chosen
     *                     without seeing the existing rows could duplicate one of them
     */
    public int nextGameId() throws IOException {
        LoadResult loaded = load();
        if (loaded.readError != null) throw new IOException(loaded.readError);
        int max = 0;
        for (HistoryRecord record : loaded.records) max = Math.max(max, record.gameId);
        return max + 1;
    }

    /**
     * Appends one finished game (FR-END-04). Creates the file, and its folder, with the template
     * header if needed. Commas and line breaks in names are replaced by spaces so that a name can
     * never break the row.
     *
     * @param record the game to add; it must have exactly four places
     * @throws IOException if the file cannot be written, for example while it is open in Excel
     */
    public void append(HistoryRecord record) throws IOException {
        if (record.places.length != PLACES) throw new IllegalArgumentException("A history record needs " + PLACES + " places.");
        if (file.getParent() != null) Files.createDirectories(file.getParent());

        StringBuilder text = new StringBuilder();
        if (!Files.exists(file) || Files.size(file) == 0) {
            text.append(HEADER).append(LINE_END);
        } else if (!endsWithNewline()) {
            text.append(LINE_END);
        }
        text.append(record.gameId).append(',').append(record.difficulty.csv).append(',').append(record.timestamp);
        for (String place : record.places) {
            text.append(',').append(place == null ? "" : place.replaceAll("[,\\r\\n]", " "));
        }
        text.append(',').append(record.duration).append(LINE_END);
        Files.write(file, text.toString().getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private boolean endsWithNewline() throws IOException {
        byte[] content = Files.readAllBytes(file);
        return content[content.length - 1] == '\n';
    }

    /**
     * Saves a copy of the history file, replacing the target if it exists.
     *
     * @param target where to save the copy
     * @throws IOException if there is no history file yet or the copy fails
     */
    public void exportTo(Path target) throws IOException {
        if (!Files.exists(file)) throw new FileNotFoundException("No games have been saved yet.");
        Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
    }
}
