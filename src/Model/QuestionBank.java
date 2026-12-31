package Model;

import javax.crypto.Cipher;
import javax.crypto.spec.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.sql.*;
import java.util.*;

/**
 * The question bank, stored in an MS Access database (data/questions.accdb, table {@value #TABLE}) through the
 * UCanAccess JDBC driver. The correct answer of every question is stored encrypted (AES-GCM), so opening the
 * database does not reveal the answers to players (NFR-13). On first start the database is created from the
 * default questions.
 */
public class QuestionBank {
    public static final int MIN_TOTAL = 30, MIN_PER_LEVEL = 5;
    /** Maximum length of the explanation shown after a question is answered. */
    public static final int MAX_EXPLANATION = 300;
    /** Maximum length of a topic (the same limit as in the question form). */
    public static final int MAX_TOPIC = 60;
    private final List<Question> questions = new ArrayList<>();
    private final Path file;
    /** How players answered each question (bonus: question statistics), in the same database file. */
    private final QuestionStatsStore stats;
    private int nextId = 1;
    private static final byte[] KEY = sha256("Elephant-Ludo-2026-question-bank".getBytes(StandardCharsets.UTF_8), 16);

    /**
     * Loads the question bank from the database {@code file}, or creates it from the default questions.
     * @param file the question database (data/questions.accdb)
     */
    public QuestionBank(Path file) { this.file = file; this.stats = new QuestionStatsStore(file); load(); }

    /** @return all questions (read-only) */
    public List<Question> all() { return Collections.unmodifiableList(questions); }
    /**
     * @param id a question id
     * @return the question with this id, or null if there is none
     */
    public Question byId(int id) { for (Question q : questions) if (q.id == id) return q; return null; }
    /**
     * @param l a level
     * @return the number of questions of that level
     */
    public int count(Difficulty l) { int n = 0; for (Question q : questions) if (q.level == l) n++; return n; }

    /** Why a deletion is blocked, or null if it is allowed (FR-QM-06). */
    public String deletionBlockedReason(Question q) {
        if (questions.size() - 1 < MIN_TOTAL) return "Deleting this question would leave only " + (questions.size() - 1) + " questions (minimum 30). Add a question first.";
        if (count(q.level) - 1 < MIN_PER_LEVEL) return "Deleting this question would leave only " + (count(q.level) - 1) + " " + q.level.label.toLowerCase() + " questions (minimum 5). Add a question first.";
        return null;
    }
    /**
     * Why changing the level of {@code q} to {@code newLevel} is blocked, or null if it is allowed.
     * Moving a question out of its level must not leave that level with fewer than {@link #MIN_PER_LEVEL}
     * questions, the same rule as deleting (FR-QM-06).
     * @param q the question being edited
     * @param newLevel the level chosen in the form
     * @return the reason, or null if the change is allowed
     */
    public String levelChangeBlockedReason(Question q, Difficulty newLevel) {
        if (q == null || newLevel == null || q.level == newLevel) return null;
        if (count(q.level) - 1 < MIN_PER_LEVEL) return "Changing the level would leave only " + (count(q.level) - 1) + " " + q.level.label.toLowerCase() + " questions (minimum 5). Add a " + q.level.label.toLowerCase() + " question first.";
        return null;
    }
    /**
     * @param text a question text
     * @param ignoreId id of the question being edited (it may keep its own text), or -1
     * @return true if another question already has this text (ignoring case and outer spaces)
     */
    public boolean duplicateText(String text, int ignoreId) {
        for (Question q : questions) if (q.id != ignoreId && q.text.trim().equalsIgnoreCase(text.trim())) return true;
        return false;
    }

    /** The problems found when checking a question before it is saved; each field is null when that part is valid. */
    public static final class Problems {
        /** Problem with the question text, the four answers / correct answer, the level, or the explanation. */
        public String text, answers, level, explanation;
        /** @return true if nothing is wrong and the question may be saved */
        public boolean ok() { return text == null && answers == null && level == null && explanation == null; }
        @Override public String toString() { return String.join(" ", Objects.toString(text, ""), Objects.toString(answers, ""), Objects.toString(level, ""), Objects.toString(explanation, "")).trim(); }
    }

    /**
     * Checks a question before it is added or edited (FR-QM-05, FR-QM-06): text of 1–300 characters and not a
     * duplicate; four different answers of 1–150 characters; one correct answer (index 0–3); a level that may be
     * chosen. The rules live in the Model so that the form and any other caller use the same checks.
     * @param editing the question being edited, or null when a new question is added
     * @param level the chosen level
     * @param text the question text
     * @param opts the four answers
     * @param correct index of the correct answer (0–3), or −1 if none is selected
     * @return the problems found (see {@link Problems#ok()})
     */
    public Problems check(Question editing, Difficulty level, String text, String[] opts, int correct) {
        return check(editing, level, text, opts, correct, "");
    }
    /**
     * Same as {@link #check(Question, Difficulty, String, String[], int)}, and the optional explanation may have at
     * most {@link #MAX_EXPLANATION} characters.
     * @param explanation why the correct answer is right (may be empty)
     * @return the problems found (see {@link Problems#ok()})
     */
    public Problems check(Question editing, Difficulty level, String text, String[] opts, int correct, String explanation) {
        Problems p = new Problems();
        if (explanation != null && explanation.trim().length() > MAX_EXPLANATION) p.explanation = "The explanation can have at most " + MAX_EXPLANATION + " characters.";
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) p.text = "Enter the question text.";
        else if (t.length() > 300) p.text = "The question text can have at most 300 characters.";
        else if (duplicateText(t, editing == null ? -1 : editing.id)) p.text = "A question with the same text already exists.";
        if (opts == null || opts.length != 4) p.answers = "Enter exactly four answers.";
        else {
            Set<String> distinct = new HashSet<>(); boolean empty = false, tooLong = false;
            for (String o : opts) { String x = o == null ? "" : o.trim(); empty |= x.isEmpty(); tooLong |= x.length() > 150; distinct.add(x.toLowerCase()); }
            if (empty) p.answers = "Fill in all four answers.";
            else if (tooLong) p.answers = "Each answer can have at most 150 characters.";
            else if (distinct.size() < 4) p.answers = "The four answers must be different.";
            else if (correct < 0 || correct > 3) p.answers = "Select the correct answer.";
        }
        if (level == null) p.level = "Choose a level.";
        else p.level = levelChangeBlockedReason(editing, level);
        return p;
    }

    /**
     * Adds a new question and saves the bank.
     * @throws IllegalArgumentException if the question is not valid (see {@link #check})
     */
    public void add(Difficulty level, String topic, String text, String[] opts, int correct) { add(level, topic, text, opts, correct, ""); }
    /**
     * Adds a new question with an explanation and saves the bank.
     * @param explanation why the correct answer is right (may be empty)
     * @throws IllegalArgumentException if the question is not valid (see {@link #check})
     */
    public void add(Difficulty level, String topic, String text, String[] opts, int correct, String explanation) {
        Problems p = check(null, level, text, opts, correct, explanation);
        if (!p.ok()) throw new IllegalArgumentException(p.toString());
        questions.add(new Question(nextId++, level, topic, text.trim(), trimAll(opts), correct, explanation)); saveOr(() -> questions.remove(questions.size() - 1));
        forgetStats(nextId - 1);
    }
    /**
     * Changes an existing question and saves the bank.
     * @throws IllegalArgumentException if the new values are not valid (see {@link #check})
     */
    public void update(Question q, Difficulty level, String topic, String text, String[] opts, int correct) { update(q, level, topic, text, opts, correct, q.explanation); }
    /**
     * Changes an existing question, including its explanation, and saves the bank.
     * @param explanation why the correct answer is right (may be empty)
     * @throws IllegalArgumentException if the new values are not valid (see {@link #check})
     */
    public void update(Question q, Difficulty level, String topic, String text, String[] opts, int correct, String explanation) {
        Problems p = check(q, level, text, opts, correct, explanation);
        if (!p.ok()) throw new IllegalArgumentException(p.toString());
        Difficulty l0 = q.level; String t0 = q.topic, x0 = q.text, e0 = q.explanation; String[] o0 = q.options; int c0 = q.correct;
        q.level = level; q.topic = topic; q.text = text.trim(); q.options = trimAll(opts); q.correct = correct;
        q.explanation = explanation == null ? "" : explanation.trim();
        saveOr(() -> { q.level = l0; q.topic = t0; q.text = x0; q.options = o0; q.correct = c0; q.explanation = e0; });
        if (!q.text.equals(x0) || !Arrays.equals(q.options, o0) || q.correct != c0) forgetStats(q.id);   // a different question now
    }
    /** The outcome of {@link #importQuestions}: how many questions were added and why the other rows were skipped. */
    public static final class ImportResult {
        public int added;
        public final List<String> skipped = new ArrayList<>();
    }
    /**
     * Imports questions read from a CSV file (see {@link QuestionCsv}). Every row is checked with the same rules as
     * the question form ({@link #check}); a row with the same text as an existing question – or as an earlier row of
     * the file – is skipped. All valid rows are added and the bank is saved once.
     * @param rows the rows read by {@link QuestionCsv#parse}
     * @return how many questions were added and, for each skipped row, the reason
     */
    public ImportResult importQuestions(List<QuestionCsv.Row> rows) {
        ImportResult res = new ImportResult(); int before = questions.size();
        for (QuestionCsv.Row r : rows) {
            Problems p = check(null, r.level, r.text, r.options, r.correct, r.explanation);
            if (r.topic.length() > MAX_TOPIC) { res.skipped.add("Line " + r.line + ": The topic can have at most " + MAX_TOPIC + " characters."); continue; }
            if (!p.ok()) { res.skipped.add("Line " + r.line + ": " + p); continue; }
            questions.add(new Question(nextId++, r.level, r.topic, r.text.trim(), trimAll(r.options), r.correct, r.explanation));
            res.added++;
        }
        if (res.added > 0) saveOr(() -> questions.subList(before, questions.size()).clear());
        for (int i = before; i < questions.size(); i++) forgetStats(questions.get(i).id);
        return res;
    }
    private static String[] trimAll(String[] a) { String[] r = new String[a.length]; for (int i = 0; i < a.length; i++) r[i] = a[i].trim(); return r; }
    /**
     * Deletes a question and saves the bank. The caller checks {@link #deletionBlockedReason} first (FR-QM-06).
     * @param q the question to delete
     */
    public void delete(Question q) {
        int at = questions.indexOf(q); if (at < 0) return;
        questions.remove(at); saveOr(() -> questions.add(at, q));
        forgetStats(q.id);
    }
    /** Saves the bank; if the database cannot be written, {@code undo} takes the change back, so the bank in memory always equals the database. */
    private void saveOr(Runnable undo) {
        try { save(); } catch (RuntimeException e) { undo.run(); throw e; }
    }

    // ---- question statistics (bonus) ----

    /**
     * Counts the answer of a human player in a game (bots answer at random and are not counted).
     * @param q the question that was answered
     * @param right true if the answer was right
     * @return true if the answer was counted; false if the database cannot be written – the game goes on anyway
     */
    public boolean recordAnswer(Question q, boolean right) {
        try { stats.record(q.id, right); return true; } catch (SQLException e) { return false; }
    }
    /** @return how players answered each question, by question id (a question without answers is missing) */
    public Map<Integer, QuestionStats> stats() { return stats.loadAll(); }
    /**
     * @param q a question
     * @return how players answered it ({@link QuestionStats#none(int)} if it has no answers yet)
     */
    public QuestionStats stats(Question q) { return stats.get(q.id); }
    /**
     * Removes the counts of all questions (the administrator's Reset statistics).
     * @return true if they were removed; false if the database cannot be written
     */
    public boolean resetStats() {
        try { stats.resetAll(); return true; } catch (SQLException e) { return false; }
    }
    /**
     * Removes the counts of a question that was deleted or became a different question (new text, answers or correct
     * answer), and of a new question, so it never gets the counts of an old question with the same id. A change of
     * level, topic or explanation keeps the counts – changing the level is what the warning suggests. If the database
     * cannot be written the counts stay; the question itself is already saved.
     */
    private void forgetStats(int id) {
        try { stats.remove(id); } catch (SQLException ignored) { }
    }

    /** A random question of a level, without repeating until all of that level were asked (FR-QST-04). */
    public Question pick(Difficulty level, Set<Integer> used, Random rnd) {
        List<Question> pool = new ArrayList<>();
        for (Question q : questions) if (q.level == level && !used.contains(q.id)) pool.add(q);
        if (pool.isEmpty()) { used.clear(); for (Question q : questions) if (q.level == level) pool.add(q); }
        if (pool.isEmpty()) return null;
        Question q = pool.get(rnd.nextInt(pool.size())); used.add(q.id); return q;
    }

    /* ---------- storage: MS Access database (UCanAccess) ---------- */
    /** Name of the database table that holds the questions. */
    public static final String TABLE = "Questions";
    /** Number of damaged rows that were skipped the last time the bank was loaded. */
    private int skippedLines;
    /** @return how many damaged rows (or lines) were skipped when the bank was loaded (0 when the data was fine) */
    public int skippedLines() { return skippedLines; }

    /**
     * Loads the bank from the database. A damaged row is skipped instead of discarding the whole bank. If the
     * database cannot be opened at all, it is kept as {@code questions.accdb.bad} (so the admin's questions are not
     * silently lost) and a new database is created from the default questions. A missing database is created from
     * an older encrypted {@code questions.dat} in the same folder if there is one, otherwise from the defaults.
     */
    private void load() {
        questions.clear(); skippedLines = 0; nextId = 1;
        if (Files.exists(file)) {
            try { readDatabase(); return; }
            catch (Exception e) {
                questions.clear(); skippedLines = 0; nextId = 1;
                try { Files.move(file, file.resolveSibling(file.getFileName() + ".bad"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException ignored) {}
            }
        }
        String text = null;
        Path legacy = file.resolveSibling("questions.dat");
        if (Files.exists(legacy)) { try { text = decrypt(Files.readAllBytes(legacy)); } catch (Exception ignored) { } }
        if (text == null) { try { text = defaults(); } catch (IOException e) { throw new IllegalStateException("The default questions are missing from the program.", e); } }
        parse(text);
        try { save(); } catch (RuntimeException ignored) { }                         // the game still works if the folder is read-only
    }
    /** Reads the tab-separated default lines; lines with a wrong format or invalid values are skipped and counted. */
    private void parse(String text) {
        Set<Integer> ids = new HashSet<>();
        for (String line : text.split("\n")) {
            if (line.isBlank()) continue;
            Question q = parseLine(line);
            if (q == null || !ids.add(q.id)) { skippedLines++; continue; }
            questions.add(q);
            nextId = Math.max(nextId, q.id + 1);
        }
    }
    /** @return the question on this line, or null if the line is damaged (wrong field count, level, id or correct index) */
    public static Question parseLine(String line) {
        String[] f = line.replace("\r", "").split("\t", -1);
        if (f.length < 9) return null;
        try {
            int id = Integer.parseInt(f[0].trim()), correct = Integer.parseInt(f[8].trim());
            Difficulty level = Difficulty.fromCsv(f[1]);
            String[] opts = {f[4], f[5], f[6], f[7]};
            if (id < 1 || correct < 0 || correct > 3 || f[3].isBlank()) return null;
            for (String o : opts) if (o.isBlank()) return null;
            return new Question(id, level, f[2], f[3], opts, correct, f.length > 9 ? f[9] : "");   // 10th field: the optional explanation
        } catch (IllegalArgumentException e) { return null; }                     // NumberFormatException or unknown level
    }

    /** @return a connection to the question database; a missing file is created as an Access 2010 database */
    private Connection connect() throws SQLException {
        try { Class.forName("net.ucanaccess.jdbc.UcanaccessDriver"); } catch (ClassNotFoundException e) { throw new SQLException("The UCanAccess driver is missing.", e); }
        return DriverManager.getConnection("jdbc:ucanaccess://" + file.toAbsolutePath() + ";newdatabaseversion=V2010;immediatelyReleaseResources=true");
    }
    /** Reads every row of the Questions table into the bank; damaged rows are skipped and counted. */
    private void readDatabase() throws SQLException {
        try (Connection c = connect(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT * FROM " + TABLE + " ORDER BY ID")) {
            Set<Integer> ids = new HashSet<>();
            while (r.next()) {
                Question q = fromRow(r);
                if (q == null || !ids.add(q.id)) { skippedLines++; continue; }
                questions.add(q);
                nextId = Math.max(nextId, q.id + 1);
            }
        }
    }
    /** @return the question in the current row, or null if the row is damaged (unknown level, empty field, unreadable correct answer) */
    private static Question fromRow(ResultSet r) {
        try {
            int id = r.getInt("ID");
            String text = r.getString("QuestionText"), topic = r.getString("Topic");
            String[] opts = {r.getString("Answer1"), r.getString("Answer2"), r.getString("Answer3"), r.getString("Answer4")};
            if (id < 1 || text == null || text.isBlank()) return null;
            for (String o : opts) if (o == null || o.isBlank()) return null;
            int correct = decryptCorrect(id, r.getString("CorrectAnswer"));
            String explanation = hasColumn(r.getMetaData(), "Explanation") ? r.getString("Explanation") : "";   // databases of iteration 3 v1 have no such column
            return new Question(id, Difficulty.fromCsv(r.getString("QuestionLevel")), topic == null ? "" : topic, text, opts, correct, explanation);
        } catch (Exception e) { return null; }
    }
    /**
     * Saves the whole bank to the database in one transaction: the Questions table is created if needed and
     * its rows are replaced by the questions in memory. The correct answer is stored encrypted (NFR-13).
     * @throws RuntimeException if the database cannot be written
     */
    public void save() {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            try (Connection c = connect()) {
                c.setAutoCommit(false);
                try (Statement s = c.createStatement()) {
                    if (!tableExists(c)) s.execute("CREATE TABLE " + TABLE + " (ID INTEGER PRIMARY KEY, QuestionLevel VARCHAR(10) NOT NULL, Topic VARCHAR(100), "
                        + "QuestionText MEMO NOT NULL, Answer1 VARCHAR(150) NOT NULL, Answer2 VARCHAR(150) NOT NULL, Answer3 VARCHAR(150) NOT NULL, "
                        + "Answer4 VARCHAR(150) NOT NULL, CorrectAnswer VARCHAR(100) NOT NULL, Explanation MEMO)");
                    else if (!columnExists(c, "Explanation")) s.execute("ALTER TABLE " + TABLE + " ADD COLUMN Explanation MEMO");   // older database
                    s.executeUpdate("DELETE FROM " + TABLE);
                }
                try (PreparedStatement p = c.prepareStatement("INSERT INTO " + TABLE + " (ID, QuestionLevel, Topic, QuestionText, Answer1, Answer2, Answer3, Answer4, CorrectAnswer, Explanation) VALUES (?,?,?,?,?,?,?,?,?,?)")) {
                    for (Question q : questions) {
                        p.setInt(1, q.id); p.setString(2, q.level.csv); p.setString(3, q.topic); p.setString(4, q.text);
                        for (int i = 0; i < 4; i++) p.setString(5 + i, q.options[i]);
                        p.setString(9, encryptCorrect(q.id, q.correct));
                        p.setString(10, q.explanation == null ? "" : q.explanation);
                        p.addBatch();
                    }
                    p.executeBatch();
                }
                c.commit();
            }
        } catch (Exception e) { throw new RuntimeException("Could not save the question bank: " + e.getMessage(), e); }
    }
    private static boolean columnExists(Connection c, String column) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM " + TABLE + " WHERE 1 = 0")) { return hasColumn(r.getMetaData(), column); }
    }
    private static boolean hasColumn(ResultSetMetaData m, String column) throws SQLException {
        for (int i = 1; i <= m.getColumnCount(); i++) if (column.equalsIgnoreCase(m.getColumnName(i))) return true;
        return false;
    }
    private static boolean tableExists(Connection c) throws SQLException {
        try (ResultSet r = c.getMetaData().getTables(null, null, null, new String[]{"TABLE"})) {
            while (r.next()) if (TABLE.equalsIgnoreCase(r.getString("TABLE_NAME"))) return true;
        }
        return false;
    }
    private static String defaults() throws IOException {
        try (InputStream in = QuestionBank.class.getResourceAsStream("/data/questions_default.tsv")) {
            if (in == null) throw new IOException("Default questions are missing.");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
    /** The correct answer is stored as AES-GCM of "id:index" in Base64, so it cannot be read or copied to another row. */
    static String encryptCorrect(int id, int correct) throws GeneralSecurityException {
        return Base64.getEncoder().encodeToString(encrypt(id + ":" + correct));
    }
    static int decryptCorrect(int id, String stored) throws GeneralSecurityException {
        String[] f = decrypt(Base64.getDecoder().decode(stored)).split(":");
        int correct = Integer.parseInt(f[1]);
        if (Integer.parseInt(f[0]) != id || correct < 0 || correct > 3) throw new GeneralSecurityException("Wrong correct-answer value");
        return correct;
    }
    private static byte[] encrypt(String plain) throws GeneralSecurityException {
        byte[] iv = new byte[12]; new SecureRandom().nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(KEY, "AES"), new GCMParameterSpec(128, iv));
        byte[] enc = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        byte[] out = new byte[12 + enc.length]; System.arraycopy(iv, 0, out, 0, 12); System.arraycopy(enc, 0, out, 12, enc.length);
        return out;
    }
    private static String decrypt(byte[] data) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(KEY, "AES"), new GCMParameterSpec(128, data, 0, 12));
        return new String(c.doFinal(data, 12, data.length - 12), StandardCharsets.UTF_8);
    }
    static byte[] sha256(byte[] in, int len) {
        try { return Arrays.copyOf(MessageDigest.getInstance("SHA-256").digest(in), len); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
