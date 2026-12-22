package Model;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;

/**
 * The administrator account. Only a salted SHA-256 hash of the password is stored (data/admin.dat, NFR-14).
 * After 3 failed logins, login is blocked for 60 seconds (FR-AUT-03).
 */
public class AdminAccount {
    public static final String USER = "admin", DEFAULT_PASSWORD = "ludo2026";
    private final Path file;
    private String salt, hash;
    private int fails; private long lockedUntil;

    /**
     * Loads the administrator account from {@code file}, or creates it with the default password
     * ({@link #DEFAULT_PASSWORD}) if the file is missing or unreadable.
     * @param file the account file (data/admin.dat), holding "salt:hash"
     */
    public AdminAccount(Path file) {
        this.file = file;
        try {
            if (Files.exists(file)) { String[] p = Files.readString(file).trim().split(":"); salt = p[0]; hash = p[1]; hash(salt, ""); }   // a damaged salt fails here, not at the first login
            else setPassword(DEFAULT_PASSWORD);
        } catch (Exception e) { setPassword(DEFAULT_PASSWORD); }
    }
    /** @return true while login is blocked after 3 failed attempts (FR-AUT-03) */
    public boolean isLocked() { return System.currentTimeMillis() < lockedUntil; }
    /** @return the number of whole seconds until login is possible again (0 if not locked) */
    public long lockSecondsLeft() { return Math.max(0, (lockedUntil - System.currentTimeMillis() + 999) / 1000); }

    /** Result of a login attempt: success, wrong credentials, blocked, or an empty field. */
    public enum LoginResult { OK, WRONG, LOCKED, EMPTY }
    /**
     * Checks a login attempt (FR-AUT-01, FR-AUT-03). The third failure in a row blocks login for 60 seconds.
     * @param user the user name typed by the user
     * @param password the password typed by the user
     * @return {@link LoginResult#OK} if the credentials are right, otherwise the reason it failed
     */
    public LoginResult login(String user, String password) {
        if (isLocked()) return LoginResult.LOCKED;
        if (user.trim().isEmpty() || password.isEmpty()) return LoginResult.EMPTY;
        if (user.trim().equals(USER) && hash(salt, password).equals(hash)) { fails = 0; return LoginResult.OK; }
        if (++fails >= 3) { lockedUntil = System.currentTimeMillis() + 60_000; fails = 0; return LoginResult.LOCKED; }
        return LoginResult.WRONG;
    }
    /**
     * @param p a password to check
     * @return true if {@code p} is the current administrator password (used before changing it, FR-AUT-04)
     */
    public boolean checkPassword(String p) { return hash(salt, p).equals(hash); }
    /** Rule for a new password: 8+ characters with a letter and a digit (FR-AUT-04). */
    public static boolean validNewPassword(String p) { return p.length() >= 8 && p.matches(".*[A-Za-z].*") && p.matches(".*\\d.*"); }
    /**
     * Sets a new administrator password: a new random salt is created and only the salted SHA-256 hash
     * is stored in the account file (NFR-14). The caller checks the rule with {@link #validNewPassword}.
     * @param p the new password
     */
    public void setPassword(String p) {
        byte[] s = new byte[16]; new SecureRandom().nextBytes(s);
        salt = Base64.getEncoder().encodeToString(s); hash = hash(salt, p);
        try { Files.createDirectories(file.getParent()); Files.writeString(file, salt + ":" + hash); } catch (Exception ignored) {}
    }
    private static String hash(String salt, String p) {
        try { MessageDigest md = MessageDigest.getInstance("SHA-256"); md.update(Base64.getDecoder().decode(salt));
              return Base64.getEncoder().encodeToString(md.digest(p.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
