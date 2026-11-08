package Model;

import javax.crypto.Cipher;
import javax.crypto.spec.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;

/**
 * The question bank. It is stored encrypted (AES-GCM) in data/questions.dat so that the answers
 * cannot be read by opening the file (NFR-13). On first start it is created from the default questions.
 */
public class QuestionBank {
    public static final int MIN_TOTAL = 30, MIN_PER_LEVEL = 5;
    private final List<Question> questions = new ArrayList<>();
    private final Path file;
    private int nextId = 1;
    private static final byte[] KEY = sha256("Elephant-Ludo-2026-question-bank".getBytes(StandardCharsets.UTF_8), 16);

    /**
     * Loads the question bank from {@code file}, or creates it from the default questions.
     * @param file the encrypted bank file (data/questions.dat)
     */
    public QuestionBank(Path file) { this.file = file; load(); }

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
        /** Problem with the question text, the four answers / correct answer, or the level. */
        public String text, answers, level;
        /** @return true if nothing is wrong and the question may be saved */
        public boolean ok() { return text == null && answers == null && level == null; }
        @Override public String toString() { return String.join(" ", Objects.toString(text, ""), Objects.toString(answers, ""), Objects.toString(level, "")).trim(); }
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
        Problems p = new Problems();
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
    public void add(Difficulty level, String topic, String text, String[] opts, int correct) {
        Problems p = check(null, level, text, opts, correct);
        if (!p.ok()) throw new IllegalArgumentException(p.toString());
        questions.add(new Question(nextId++, level, topic, text.trim(), trimAll(opts), correct)); save();
    }
    /**
     * Changes an existing question and saves the bank.
     * @throws IllegalArgumentException if the new values are not valid (see {@link #check})
     */
    public void update(Question q, Difficulty level, String topic, String text, String[] opts, int correct) {
        Problems p = check(q, level, text, opts, correct);
        if (!p.ok()) throw new IllegalArgumentException(p.toString());
        q.level = level; q.topic = topic; q.text = text.trim(); q.options = trimAll(opts); q.correct = correct; save();
    }
    private static String[] trimAll(String[] a) { String[] r = new String[a.length]; for (int i = 0; i < a.length; i++) r[i] = a[i].trim(); return r; }
    /**
     * Deletes a question and saves the bank. The caller checks {@link #deletionBlockedReason} first (FR-QM-06).
     * @param q the question to delete
     */
    public void delete(Question q) { questions.remove(q); save(); }

    /** A random question of a level, without repeating until all of that level were asked (FR-QST-04). */
    public Question pick(Difficulty level, Set<Integer> used, Random rnd) {
        List<Question> pool = new ArrayList<>();
        for (Question q : questions) if (q.level == level && !used.contains(q.id)) pool.add(q);
        if (pool.isEmpty()) { used.clear(); for (Question q : questions) if (q.level == level) pool.add(q); }
        if (pool.isEmpty()) return null;
        Question q = pool.get(rnd.nextInt(pool.size())); used.add(q.id); return q;
    }

    /* ---------- storage ---------- */
    /** Number of damaged lines that were skipped the last time the bank was loaded. */
    private int skippedLines;
    /** @return how many damaged lines were skipped when the bank was loaded (0 when the file was fine) */
    public int skippedLines() { return skippedLines; }

    /**
     * Loads the bank. A damaged line is skipped instead of discarding the whole bank. If the file cannot be
     * decrypted at all, it is kept as {@code questions.dat.bad} (so the admin's questions are not silently lost)
     * and the bank starts again from the default questions.
     */
    private void load() {
        questions.clear(); skippedLines = 0;
        boolean exists = Files.exists(file);
        String text;
        try { text = exists ? decrypt(Files.readAllBytes(file)) : defaults(); }
        catch (Exception e) {
            try { if (exists) Files.copy(file, file.resolveSibling(file.getFileName() + ".bad"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException ignored) {}
            exists = false;
            try { text = defaults(); } catch (IOException e2) { throw new IllegalStateException("The default questions are missing from the program.", e2); }
        }
        parse(text);
        if (!exists) { try { save(); } catch (RuntimeException ignored) {} }   // the game still works if the folder is read-only
    }
    /** Reads the tab-separated lines; lines with a wrong format or invalid values are skipped and counted. */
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
            return new Question(id, level, f[2], f[3], opts, correct);
        } catch (IllegalArgumentException e) { return null; }                     // NumberFormatException or unknown level
    }
    private String serialize() {
        StringBuilder sb = new StringBuilder();
        for (Question q : questions) sb.append(q.id).append('\t').append(q.level.csv).append('\t').append(clean(q.topic)).append('\t').append(clean(q.text))
            .append('\t').append(clean(q.options[0])).append('\t').append(clean(q.options[1])).append('\t').append(clean(q.options[2])).append('\t').append(clean(q.options[3]))
            .append('\t').append(q.correct).append('\n');
        return sb.toString();
    }
    private static String clean(String s) { return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' '); }
    /**
     * Saves the bank, encrypted, to its file (NFR-13).
     * @throws RuntimeException if the file cannot be written
     */
    public void save() {
        try { Files.createDirectories(file.getParent()); Files.write(file, encrypt(serialize())); }
        catch (Exception e) { throw new RuntimeException("Could not save the question bank: " + e.getMessage(), e); }
    }
    private static String defaults() throws IOException {
        try (InputStream in = QuestionBank.class.getResourceAsStream("/data/questions_default.tsv")) {
            if (in == null) throw new IOException("Default questions are missing.");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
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
