package Model;

import java.util.*;

/**
 * A saved unfinished game as text (bonus: save and resume). It holds everything needed to continue the game
 * exactly where it was left: the level, the special squares of this board (they are placed at random), the
 * players with their pieces and statistics, whose turn it is, the dice, the rule-of-6 counters, the questions
 * already asked, the timers, the game time and the move log.
 * <p>
 * The format is one {@code key=value} line per item, so it can be read and checked by a person. {@code |} separates
 * the values of a player; a {@code |} inside a name is written as {@code %7C} (and {@code %} as {@code %25}).
 */
public final class GameSnapshot {
    private GameSnapshot() {}

    /** Format version, written first; an unknown version is refused when reading. */
    public static final String VERSION = "1";

    /**
     * Writes a game as text.
     * @param g the game
     * @param phase the phase to continue in: {@link Game.Phase#ROLL}, {@link Game.Phase#MOVE} or {@link Game.Phase#NO_MOVE}
     * @return the snapshot text
     */
    public static String write(Game g, Game.Phase phase) {
        if (phase != Game.Phase.ROLL && phase != Game.Phase.MOVE && phase != Game.Phase.NO_MOVE)
            throw new IllegalArgumentException("A game can only be saved while it waits for a roll or a move.");
        StringBuilder b = new StringBuilder();
        line(b, "version", VERSION);
        line(b, "difficulty", g.difficulty.name());
        line(b, "phase", phase.name());
        line(b, "turn", g.turn);
        line(b, "elapsed", g.elapsedMillis());
        line(b, "dice", n(g.roll) + "," + n(g.boost) + "," + n(g.steps) + "," + (g.multiplierName == null ? "" : g.multiplierName));
        line(b, "flags", g.rolled + "," + g.ultraRoll + "," + g.extraUltra + "," + g.endTurn);
        line(b, "sixes", g.sixes + "," + g.pendingSixRolls);
        line(b, "timers", g.turnSeconds + "," + g.questionSeconds);
        for (Player p : g.players)
            line(b, "player", encode(p.name) + "|" + p.animal.name() + "|" + p.isBot + "|" + p.botLevel + "|" + join(p.pieces) + "|" + p.skipNextTurn
                    + "|" + p.questionsAsked + "|" + p.questionsCorrect + "|" + p.capturesMade);
        List<String> rank = new ArrayList<>(); for (Player p : g.ranking) rank.add(String.valueOf(g.players.indexOf(p)));
        line(b, "ranking", String.join(",", rank));
        for (Difficulty d : Difficulty.values()) {
            List<String> ids = new ArrayList<>(); for (int id : new TreeSet<>(g.usedQuestions.get(d))) ids.add(String.valueOf(id));
            line(b, "used." + d.name(), String.join(",", ids));
        }
        for (Cell c : g.board.cells())
            if (c.special != Cell.Special.NONE) line(b, "square", c.key() + "|" + c.special.name() + "|" + (c.questionLevel == null ? "" : c.questionLevel.name()));
        line(b, "message", oneLine(g.message()));
        List<String> log = new ArrayList<>(g.log()); Collections.reverse(log);   // oldest first, so reading can replay it
        for (String s : log) line(b, "log", oneLine(s));
        return b.toString();
    }

    /** A game read back from a snapshot, and the phase it continues in. */
    public static final class Restored {
        public final Game game; public final Game.Phase phase;
        Restored(Game game, Game.Phase phase) { this.game = game; this.phase = phase; }
    }

    /**
     * Reads a game from a snapshot.
     * @param text a snapshot made by {@link #write}
     * @return the restored game and the phase to continue in
     * @throws IllegalArgumentException if the text is not a valid snapshot (the message says why)
     */
    public static Restored read(String text) {
        Map<String, String> one = new HashMap<>(); List<String> players = new ArrayList<>(), squares = new ArrayList<>(), log = new ArrayList<>();
        for (String raw : text.split("\r?\n")) {
            if (raw.isEmpty()) continue;
            int eq = raw.indexOf('='); if (eq < 1) throw new IllegalArgumentException("Bad line: " + raw);
            String k = raw.substring(0, eq), v = raw.substring(eq + 1);
            switch (k) { case "player": players.add(v); break; case "square": squares.add(v); break; case "log": log.add(v); break; default: one.put(k, v); }
        }
        if (!VERSION.equals(one.get("version"))) throw new IllegalArgumentException("Unknown snapshot version.");
        Difficulty d = Difficulty.valueOf(need(one, "difficulty"));
        Game.Phase phase = Game.Phase.valueOf(need(one, "phase"));
        if (players.size() < GameSetup.MIN_PLAYERS || players.size() > GameSetup.MAX_PLAYERS) throw new IllegalArgumentException("A saved game needs 2–4 players.");
        List<Player> ps = new ArrayList<>(); List<int[]> pieces = new ArrayList<>(); List<String[]> extra = new ArrayList<>();
        for (String s : players) {
            String[] f = s.split("\\|", -1); if (f.length != 9) throw new IllegalArgumentException("Bad player: " + s);
            ps.add(new Player(decode(f[0]), Animal.valueOf(f[1]), Boolean.parseBoolean(f[2]), Integer.parseInt(f[3])));
            pieces.add(ints(f[4], 4)); extra.add(f);
        }
        Game g = new Game(d, ps, new Random());                      // builds the board of the level; its random squares are replaced below
        for (int i = 0; i < g.players.size(); i++) {                 // the game orders the players by castle, as when the game started
            Player p = g.players.get(i); int j = ps.indexOf(p); String[] f = extra.get(j);
            System.arraycopy(pieces.get(j), 0, p.pieces, 0, 4);
            for (int x : p.pieces) if (x < -1 || x > g.finish()) throw new IllegalArgumentException("Bad piece position: " + x);
            p.skipNextTurn = Boolean.parseBoolean(f[5]); p.questionsAsked = Integer.parseInt(f[6]); p.questionsCorrect = Integer.parseInt(f[7]); p.capturesMade = Integer.parseInt(f[8]);
        }
        g.turn = Integer.parseInt(need(one, "turn"));
        if (g.turn < 0 || g.turn >= g.players.size()) throw new IllegalArgumentException("Bad turn: " + g.turn);
        String[] dice = need(one, "dice").split(",", -1);
        g.roll = num(dice[0]); g.boost = num(dice[1]); g.steps = num(dice[2]); g.multiplierName = dice[3].isEmpty() ? null : dice[3];
        String[] fl = need(one, "flags").split(",");
        g.rolled = Boolean.parseBoolean(fl[0]); g.ultraRoll = Boolean.parseBoolean(fl[1]); g.extraUltra = Boolean.parseBoolean(fl[2]); g.endTurn = Boolean.parseBoolean(fl[3]);
        int[] six = ints(need(one, "sixes"), 2); g.sixes = six[0]; g.pendingSixRolls = six[1];
        int[] tm = ints(need(one, "timers"), 2); g.turnSeconds = tm[0]; g.questionSeconds = tm[1];
        String rank = one.getOrDefault("ranking", "");
        if (!rank.isEmpty()) for (String r : rank.split(",")) g.ranking.add(g.players.get(Integer.parseInt(r)));
        for (Difficulty l : Difficulty.values()) {
            String u = one.getOrDefault("used." + l.name(), "");
            if (!u.isEmpty()) for (String id : u.split(",")) g.usedQuestions.get(l).add(Integer.parseInt(id));
        }
        for (Cell c : g.board.cells()) { c.special = Cell.Special.NONE; c.questionLevel = null; }
        for (String s : squares) {
            String[] f = s.split("\\|", -1); Cell c = g.board.cell(f[0]);
            if (c == null) throw new IllegalArgumentException("Unknown square: " + f[0]);
            c.special = Cell.Special.valueOf(f[1]); c.questionLevel = f[2].isEmpty() ? null : Difficulty.valueOf(f[2]);
        }
        g.startMillis = System.currentTimeMillis() - Long.parseLong(need(one, "elapsed"));
        g.restoreLog(log, one.getOrDefault("message", ""));
        g.phase = phase;
        return new Restored(g, phase);
    }

    /**
     * A short description for the main menu, for example "Medium · Habib, Israa, Robo".
     * @param text a snapshot
     * @return the level and the players' names, or an empty string if the text cannot be read
     */
    public static String summary(String text) {
        String level = ""; List<String> names = new ArrayList<>();
        for (String raw : text.split("\r?\n")) {
            if (raw.startsWith("difficulty=")) try { level = Difficulty.valueOf(raw.substring(11)).label; } catch (IllegalArgumentException e) { return ""; }
            if (raw.startsWith("player=")) names.add(decode(raw.substring(7).split("\\|", -1)[0]));
        }
        return level.isEmpty() ? "" : level + " · " + String.join(", ", names);
    }

    private static void line(StringBuilder b, String k, Object v) { b.append(k).append('=').append(v).append('\n'); }
    private static String n(Integer x) { return x == null ? "" : x.toString(); }
    private static Integer num(String s) { return s.isEmpty() ? null : Integer.valueOf(s); }
    private static String join(int[] a) { StringBuilder s = new StringBuilder(); for (int i = 0; i < a.length; i++) s.append(i > 0 ? "," : "").append(a[i]); return s.toString(); }
    private static int[] ints(String s, int n) {
        String[] f = s.split(","); if (f.length != n) throw new IllegalArgumentException("Expected " + n + " numbers: " + s);
        int[] r = new int[n]; for (int i = 0; i < n; i++) r[i] = Integer.parseInt(f[i].trim()); return r;
    }
    private static String need(Map<String, String> m, String k) { String v = m.get(k); if (v == null) throw new IllegalArgumentException("Missing " + k + "."); return v; }
    private static String encode(String name) { return oneLine(name).replace("%", "%25").replace("|", "%7C"); }
    private static String decode(String s) { return s.replace("%7C", "|").replace("%25", "%"); }
    private static String oneLine(String s) { return s.replace('\r', ' ').replace('\n', ' '); }
}
