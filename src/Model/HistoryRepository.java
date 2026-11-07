package Model;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Reads and appends the game history, using the course's CSV template file unchanged:
 * gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),1st_place_name,2nd_place_name,3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)
 */
public class HistoryRepository {
    public static final String HEADER = "gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),1st_place_name,2nd_place_name,3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)";
    private final Path file;

    public static class LoadResult { public final List<HistoryRecord> records = new ArrayList<>(); public int invalidRows; public boolean missing; }

    public HistoryRepository(Path file) { this.file = file; }
    public Path file() { return file; }

    /** Loads all valid rows; invalid rows are skipped and counted (FR-HIS-02). */
    public LoadResult load() {
        LoadResult r = new LoadResult();
        if (!Files.exists(file)) { r.missing = true; return r; }
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i).replace("\r", "");
                if (line.isBlank()) continue;
                try { r.records.add(parse(line)); } catch (Exception e) { r.invalidRows++; }
            }
        } catch (IOException e) { r.missing = true; }
        return r;
    }
    private static HistoryRecord parse(String line) {
        String[] f = line.split(",", -1);
        if (f.length < 8) throw new IllegalArgumentException("columns");
        int id = Integer.parseInt(f[0].trim());
        Difficulty d = Difficulty.fromCsv(f[1]);
        String ts = f[2].trim(), dur = f[7].trim();
        if (!ts.matches("\\d{2}/\\d{2}/\\d{4}; ?\\d{2}:\\d{2}:\\d{2}") || !dur.matches("\\d{2}:\\d{2}:\\d{2}")) throw new IllegalArgumentException("format");
        String[] places = {f[3].trim(), f[4].trim(), f[5].trim(), f[6].trim()};
        if (places[0].isEmpty()) throw new IllegalArgumentException("winner");
        return new HistoryRecord(id, d, ts.replace("; ", ";"), places, dur);
    }

    public int nextGameId() { int max = 0; for (HistoryRecord h : load().records) max = Math.max(max, h.gameId); return max + 1; }

    /** Appends one finished game (FR-END-04). Creates the file with the template header if it is missing. */
    public void append(HistoryRecord h) throws IOException {
        Files.createDirectories(file.getParent());
        boolean exists = Files.exists(file) && Files.size(file) > 0;
        StringBuilder sb = new StringBuilder();
        if (!exists) sb.append(HEADER).append("\r\n");
        else { byte[] all = Files.readAllBytes(file); byte last = all[all.length - 1]; if (last != '\n') sb.append("\r\n"); }
        sb.append(h.gameId).append(',').append(h.difficulty.csv).append(',').append(h.timestamp);
        for (String p : h.places) sb.append(',').append(p == null ? "" : p.replace(",", " "));
        sb.append(',').append(h.duration).append("\r\n");
        Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
