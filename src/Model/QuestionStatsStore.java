package Model;

import java.nio.file.Path;
import java.sql.*;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Keeps the {@link QuestionStats} of every question in the MS Access database (bonus: question statistics),
 * in the table {@code QuestionStats} of {@code data/questions.accdb} – next to the questions and the saved game,
 * read through the same UCanAccess driver. The history CSV of the course is not touched.
 * <p>
 * Table {@code QuestionStats}: {@code QuestionID} (number, key), {@code Asked} and {@code Correct} (numbers).
 * The table is created by the first answer; a question without a row has no answers.
 */
public class QuestionStatsStore {
    static final String TABLE = "QuestionStats";
    private final Path file;

    /** @param file the Access database (data/questions.accdb); it is created if it does not exist */
    public QuestionStatsStore(Path file) { this.file = file; }

    /**
     * Counts one answer of a question.
     * @param questionId the id of the question
     * @param right true if the answer was right
     * @throws SQLException if the database cannot be written (for example it is open in Access)
     */
    public void record(int questionId, boolean right) throws SQLException {
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            ensureTable(c);
            try (PreparedStatement up = c.prepareStatement("UPDATE " + TABLE + " SET Asked = Asked + 1, Correct = Correct + ? WHERE QuestionID = ?")) {
                up.setInt(1, right ? 1 : 0); up.setInt(2, questionId);
                if (up.executeUpdate() == 0) {
                    try (PreparedStatement ins = c.prepareStatement("INSERT INTO " + TABLE + " (QuestionID, Asked, Correct) VALUES (?, 1, ?)")) {
                        ins.setInt(1, questionId); ins.setInt(2, right ? 1 : 0); ins.executeUpdate();
                    }
                }
            }
            c.commit();
        }
    }

    /**
     * Reads the counts of all questions. A row with wrong counts (for example edited by hand in Access) is skipped.
     * @return the counts by question id; empty if nothing was answered yet or the database cannot be read
     */
    public Map<Integer, QuestionStats> loadAll() {
        Map<Integer, QuestionStats> all = new HashMap<>();
        try (Connection c = connect()) {
            if (!tableExists(c)) return all;
            try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT QuestionID, Asked, Correct FROM " + TABLE)) {
                while (r.next()) {
                    try { QuestionStats q = new QuestionStats(r.getInt(1), r.getInt(2), r.getInt(3)); all.put(q.questionId, q); }
                    catch (IllegalArgumentException wrongCounts) { /* skip the row */ }
                }
            }
        } catch (SQLException e) {
            return Collections.emptyMap();
        }
        return all;
    }

    /**
     * @param questionId the id of the question
     * @return the counts of the question ({@link QuestionStats#none(int)} if it has no answers yet)
     */
    public QuestionStats get(int questionId) { return loadAll().getOrDefault(questionId, QuestionStats.none(questionId)); }

    /**
     * Removes the counts of one question (when it is deleted, or its text or answers are changed).
     * @param questionId the id of the question
     * @throws SQLException if the database cannot be written
     */
    public void remove(int questionId) throws SQLException {
        try (Connection c = connect()) {
            if (!tableExists(c)) return;
            try (PreparedStatement s = c.prepareStatement("DELETE FROM " + TABLE + " WHERE QuestionID = ?")) { s.setInt(1, questionId); s.executeUpdate(); }
        }
    }

    /**
     * Removes the counts of all questions (the administrator's Reset statistics).
     * @throws SQLException if the database cannot be written
     */
    public void resetAll() throws SQLException {
        try (Connection c = connect()) {
            if (!tableExists(c)) return;
            try (Statement s = c.createStatement()) { s.executeUpdate("DELETE FROM " + TABLE); }
        }
    }

    private Connection connect() throws SQLException {
        try { Class.forName("net.ucanaccess.jdbc.UcanaccessDriver"); } catch (ClassNotFoundException e) { throw new SQLException("The UCanAccess driver is missing.", e); }
        return DriverManager.getConnection("jdbc:ucanaccess://" + file.toAbsolutePath() + ";newdatabaseversion=V2010;immediatelyReleaseResources=true");
    }
    private static void ensureTable(Connection c) throws SQLException {
        if (tableExists(c)) return;
        try (Statement s = c.createStatement()) {
            s.execute("CREATE TABLE " + TABLE + " (QuestionID INTEGER PRIMARY KEY, Asked INTEGER NOT NULL, Correct INTEGER NOT NULL)");
        }
    }
    private static boolean tableExists(Connection c) throws SQLException {
        try (ResultSet r = c.getMetaData().getTables(null, null, null, new String[]{"TABLE"})) {
            while (r.next()) if (TABLE.equalsIgnoreCase(r.getString("TABLE_NAME"))) return true;
        }
        return false;
    }
}
