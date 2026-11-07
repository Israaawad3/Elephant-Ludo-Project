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

    public AdminAccount(Path file) {
        this.file = file;
        try {
            if (Files.exists(file)) { String[] p = Files.readString(file).trim().split(":"); salt = p[0]; hash = p[1]; }
            else setPassword(DEFAULT_PASSWORD);
        } catch (Exception e) { setPassword(DEFAULT_PASSWORD); }
    }
    public boolean isLocked() { return System.currentTimeMillis() < lockedUntil; }
    public long lockSecondsLeft() { return Math.max(0, (lockedUntil - System.currentTimeMillis() + 999) / 1000); }

    public enum LoginResult { OK, WRONG, LOCKED, EMPTY }
    public LoginResult login(String user, String password) {
        if (isLocked()) return LoginResult.LOCKED;
        if (user.trim().isEmpty() || password.isEmpty()) return LoginResult.EMPTY;
        if (user.trim().equals(USER) && hash(salt, password).equals(hash)) { fails = 0; return LoginResult.OK; }
        if (++fails >= 3) { lockedUntil = System.currentTimeMillis() + 60_000; fails = 0; return LoginResult.LOCKED; }
        return LoginResult.WRONG;
    }
    public boolean checkPassword(String p) { return hash(salt, p).equals(hash); }
    /** Rule for a new password: 8+ characters with a letter and a digit (FR-AUT-04). */
    public static boolean validNewPassword(String p) { return p.length() >= 8 && p.matches(".*[A-Za-z].*") && p.matches(".*\\d.*"); }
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
