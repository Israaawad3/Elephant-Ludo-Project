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

    public QuestionBank(Path file) { this.file = file; load(); }

    public List<Question> all() { return Collections.unmodifiableList(questions); }
    public Question byId(int id) { for (Question q : questions) if (q.id == id) return q; return null; }
    public int count(Difficulty l) { int n = 0; for (Question q : questions) if (q.level == l) n++; return n; }

    /** Why a deletion is blocked, or null if it is allowed (FR-QM-06). */
    public String deletionBlockedReason(Question q) {
        if (questions.size() - 1 < MIN_TOTAL) return "Deleting this question would leave only " + (questions.size() - 1) + " questions (minimum 30). Add a question first.";
        if (count(q.level) - 1 < MIN_PER_LEVEL) return "Deleting this question would leave only " + (count(q.level) - 1) + " " + q.level.label.toLowerCase() + " questions (minimum 5). Add a question first.";
        return null;
    }
    public boolean duplicateText(String text, int ignoreId) {
        for (Question q : questions) if (q.id != ignoreId && q.text.trim().equalsIgnoreCase(text.trim())) return true;
        return false;
    }
    public void add(Difficulty level, String topic, String text, String[] opts, int correct) {
        questions.add(new Question(nextId++, level, topic, text, opts, correct)); save();
    }
    public void update(Question q, Difficulty level, String topic, String text, String[] opts, int correct) {
        q.level = level; q.topic = topic; q.text = text; q.options = opts; q.correct = correct; save();
    }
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
    private void load() {
        questions.clear();
        try {
            String text = Files.exists(file) ? decrypt(Files.readAllBytes(file)) : defaults();
            parse(text);
            if (!Files.exists(file)) save();
        } catch (Exception e) {
            try { questions.clear(); parse(defaults()); save(); } catch (Exception ignored) {}
        }
    }
    private void parse(String text) {
        for (String line : text.split("\n")) {
            if (line.isBlank()) continue;
            String[] f = line.split("\t", -1);
            if (f.length < 9) continue;
            int id = Integer.parseInt(f[0].trim());
            questions.add(new Question(id, Difficulty.fromCsv(f[1]), f[2], f[3], new String[]{f[4], f[5], f[6], f[7]}, Integer.parseInt(f[8].trim())));
            nextId = Math.max(nextId, id + 1);
        }
    }
    private String serialize() {
        StringBuilder sb = new StringBuilder();
        for (Question q : questions) sb.append(q.id).append('\t').append(q.level.csv).append('\t').append(clean(q.topic)).append('\t').append(clean(q.text))
            .append('\t').append(clean(q.options[0])).append('\t').append(clean(q.options[1])).append('\t').append(clean(q.options[2])).append('\t').append(clean(q.options[3]))
            .append('\t').append(q.correct).append('\n');
        return sb.toString();
    }
    private static String clean(String s) { return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' '); }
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
