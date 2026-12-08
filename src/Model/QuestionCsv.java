package Model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Export and import of the question bank as a CSV file that opens in Excel (bonus feature of iteration 3).
 * <p>
 * Columns: ID, Level, Topic, Question, Answer A, Answer B, Answer C, Answer D, Correct answer (A–D), Explanation.
 * The file is UTF-8 with a byte-order mark so that Excel shows Hebrew and symbols correctly. Fields with commas,
 * quotes or line breaks are quoted (RFC 4180). A file saved by Excel with semicolons is also accepted. On import the
 * ID column is ignored – imported questions get new IDs.
 */
public final class QuestionCsv {
    private QuestionCsv() {}

    /** The header row written by {@link #export}. */
    public static final String[] HEADER = {"ID", "Level", "Topic", "Question", "Answer A", "Answer B", "Answer C", "Answer D", "Correct answer", "Explanation"};

    /** One question read from a CSV file, before it is checked by {@link QuestionBank#importQuestions}. */
    public static final class Row {
        /** the line of the file where the row starts (1 = header) */
        public final int line;
        public final Difficulty level; public final String topic, text, explanation; public final String[] options; public final int correct;
        Row(int line, Difficulty level, String topic, String text, String[] options, int correct, String explanation) {
            this.line = line; this.level = level; this.topic = topic; this.text = text; this.options = options; this.correct = correct; this.explanation = explanation;
        }
    }

    /** The rows that could be read, and a message for every row that could not. */
    public static final class ParseResult {
        public final List<Row> rows = new ArrayList<>();
        public final List<String> errors = new ArrayList<>();
    }

    /**
     * Writes all questions to {@code file}.
     * @param questions the questions to export
     * @param file the CSV file to write (replaced if it exists)
     * @throws IOException if the file cannot be written
     */
    public static void export(List<Question> questions, Path file) throws IOException {
        StringBuilder sb = new StringBuilder("﻿");
        sb.append(line(HEADER));
        for (Question q : questions) {
            sb.append(line(new String[]{String.valueOf(q.id), q.level.label, q.topic, q.text, q.options[0], q.options[1], q.options[2], q.options[3],
                    String.valueOf("ABCD".charAt(q.correct)), q.explanation == null ? "" : q.explanation}));
        }
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
    }

    /**
     * Reads a CSV file in the export format. Rows with a wrong number of columns, an unknown level or a correct
     * answer other than A–D are reported in {@link ParseResult#errors} with their line number; the other rows are
     * returned for checking.
     * @param file the CSV file
     * @return the rows read and the problems found
     * @throws IOException if the file cannot be read
     */
    public static ParseResult parse(Path file) throws IOException {
        String content = Files.readString(file, StandardCharsets.UTF_8);
        if (content.startsWith("﻿")) content = content.substring(1);
        ParseResult res = new ParseResult();
        String firstLine = content.lines().findFirst().orElse("");
        char sep = firstLine.indexOf(';') >= 0 && firstLine.indexOf(',') < 0 ? ';' : ',';
        List<int[]> starts = new ArrayList<>();
        List<List<String>> records = records(content, sep, starts);
        if (records.isEmpty()) { res.errors.add("The file is empty."); return res; }
        boolean header = records.get(0).size() > 1 && records.get(0).get(1).trim().equalsIgnoreCase("Level");
        if (!header) { res.errors.add("Line 1: the first row must be the header (ID, Level, Topic, Question, Answer A–D, Correct answer, Explanation)."); return res; }
        for (int i = 1; i < records.size(); i++) {
            List<String> f = records.get(i); int line = starts.get(i)[0];
            if (f.size() == 1 && f.get(0).isBlank()) continue;                          // empty line
            if (f.size() < 9 || f.size() > 10) { res.errors.add("Line " + line + ": expected 9 or 10 columns, found " + f.size() + "."); continue; }
            Difficulty level;
            try { level = Difficulty.fromCsv(f.get(1).trim().toLowerCase(Locale.ROOT)); }
            catch (IllegalArgumentException e) { res.errors.add("Line " + line + ": unknown level \"" + f.get(1).trim() + "\" (Easy, Medium or Hard)."); continue; }
            String letter = f.get(8).trim().toUpperCase(Locale.ROOT);
            if (letter.length() != 1 || "ABCD".indexOf(letter.charAt(0)) < 0) { res.errors.add("Line " + line + ": the correct answer must be A, B, C or D."); continue; }
            String topic = f.get(2).trim().isEmpty() ? "General" : f.get(2).trim();
            res.rows.add(new Row(line, level, topic, f.get(3).trim(), new String[]{f.get(4).trim(), f.get(5).trim(), f.get(6).trim(), f.get(7).trim()},
                    "ABCD".indexOf(letter.charAt(0)), f.size() > 9 ? f.get(9).trim() : ""));
        }
        return res;
    }

    /** @return one CSV line (with CRLF, as Excel writes it) */
    static String line(String[] fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(',');
            String f = fields[i] == null ? "" : fields[i];
            if (f.contains(",") || f.contains("\"") || f.contains("\n") || f.contains("\r") || f.contains(";")) sb.append('"').append(f.replace("\"", "\"\"")).append('"');
            else sb.append(f);
        }
        return sb.append("\r\n").toString();
    }

    /** Splits the text into records and fields (quoted fields may contain the separator, quotes and line breaks). */
    static List<List<String>> records(String s, char sep, List<int[]> starts) {
        List<List<String>> out = new ArrayList<>();
        List<String> rec = new ArrayList<>(); StringBuilder f = new StringBuilder();
        boolean quoted = false, any = false; int line = 1, recLine = 1;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i); any = true;
            if (quoted) {
                if (c == '"' && i + 1 < s.length() && s.charAt(i + 1) == '"') { f.append('"'); i++; }
                else if (c == '"') quoted = false;
                else { if (c == '\n') line++; f.append(c); }
            } else if (c == '"') quoted = true;
            else if (c == sep) { rec.add(f.toString()); f.setLength(0); }
            else if (c == '\r') { /* part of CRLF */ }
            else if (c == '\n') { rec.add(f.toString()); f.setLength(0); out.add(rec); starts.add(new int[]{recLine}); rec = new ArrayList<>(); line++; recLine = line; any = false; }
            else f.append(c);
        }
        if (any || f.length() > 0 || !rec.isEmpty()) { rec.add(f.toString()); out.add(rec); starts.add(new int[]{recLine}); }
        return out;
    }
}
