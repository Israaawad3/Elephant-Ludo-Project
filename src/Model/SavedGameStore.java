package Model;

import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Keeps one saved unfinished game in the MS Access database (bonus: save and resume), in the table
 * {@code SavedGames} of {@code data/questions.accdb} – next to the questions, read through the same UCanAccess
 * driver. There is one slot: saving again replaces the saved game, and resuming removes it, so a game can
 * never be continued twice and saved twice to the history. The history CSV of the course is not touched.
 * <p>
 * Table {@code SavedGames}: {@code Slot} (text, key), {@code SavedAt} (dd/MM/yyyy HH:mm), {@code Summary}
 * (level and players, shown on the main menu) and {@code Snapshot} (MEMO – the text of a {@link GameSnapshot}).
 */
public class SavedGameStore {
    static final String TABLE = "SavedGames";
    private static final String SLOT = "main";
    private final Path file;

    /** A saved game as read from the database. */
    public static final class Saved {
        public final String savedAt, summary, snapshot;
        Saved(String savedAt, String summary, String snapshot) { this.savedAt = savedAt; this.summary = summary; this.snapshot = snapshot; }
    }

    /** @param file the Access database (data/questions.accdb); it is created if it does not exist */
    public SavedGameStore(Path file) { this.file = file; }

    /**
     * Saves a game, replacing the game saved before.
     * @param snapshot the text of a {@link GameSnapshot}
     * @throws SQLException if the database cannot be written (for example it is open in Access)
     */
    public void save(String snapshot) throws SQLException {
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            ensureTable(c);
            try (PreparedStatement del = c.prepareStatement("DELETE FROM " + TABLE + " WHERE Slot = ?");
                 PreparedStatement ins = c.prepareStatement("INSERT INTO " + TABLE + " (Slot, SavedAt, Summary, Snapshot) VALUES (?, ?, ?, ?)")) {
                del.setString(1, SLOT); del.executeUpdate();
                ins.setString(1, SLOT); ins.setString(2, now); ins.setString(3, GameSnapshot.summary(snapshot)); ins.setString(4, snapshot); ins.executeUpdate();
            }
            c.commit();
        }
    }

    /**
     * @return the saved game, or null if there is none (or the database cannot be read)
     */
    public Saved load() {
        try (Connection c = connect()) {
            if (!tableExists(c)) return null;
            try (PreparedStatement s = c.prepareStatement("SELECT SavedAt, Summary, Snapshot FROM " + TABLE + " WHERE Slot = ?")) {
                s.setString(1, SLOT);
                try (ResultSet r = s.executeQuery()) { return r.next() ? new Saved(r.getString(1), r.getString(2), r.getString(3)) : null; }
            }
        } catch (SQLException e) {
            return null;
        }
    }

    /** @return true if a saved game exists */
    public boolean exists() { return load() != null; }

    /**
     * Removes the saved game (when it is resumed, or when it cannot be read).
     * @throws SQLException if the database cannot be written
     */
    public void delete() throws SQLException {
        try (Connection c = connect()) {
            if (!tableExists(c)) return;
            try (PreparedStatement s = c.prepareStatement("DELETE FROM " + TABLE + " WHERE Slot = ?")) { s.setString(1, SLOT); s.executeUpdate(); }
        }
    }

    private Connection connect() throws SQLException {
        try { Class.forName("net.ucanaccess.jdbc.UcanaccessDriver"); } catch (ClassNotFoundException e) { throw new SQLException("The UCanAccess driver is missing.", e); }
        return DriverManager.getConnection("jdbc:ucanaccess://" + file.toAbsolutePath() + ";newdatabaseversion=V2010;immediatelyReleaseResources=true");
    }
    private static void ensureTable(Connection c) throws SQLException {
        if (tableExists(c)) return;
        try (Statement s = c.createStatement()) {
            s.execute("CREATE TABLE " + TABLE + " (Slot VARCHAR(20) PRIMARY KEY, SavedAt VARCHAR(20), Summary VARCHAR(255), Snapshot MEMO)");
        }
    }
    private static boolean tableExists(Connection c) throws SQLException {
        try (ResultSet r = c.getMetaData().getTables(null, null, null, new String[]{"TABLE"})) {
            while (r.next()) if (TABLE.equalsIgnoreCase(r.getString("TABLE_NAME"))) return true;
        }
        return false;
    }
}
