package Model;

import java.util.*;

/**
 * Factory Method: builds the board of a difficulty level.
 * Easy = 52-square track, Medium = + 64-square outer track, Hard = + 64 and 72-square outer tracks.
 * The route of the top-left animal is built once and rotated 90° clockwise for the other castles.
 * Safe, question and surprise squares are placed at random on the shared tracks only.
 */
public final class BoardFactory {
    private BoardFactory() {}

    static final int[][] INNER = {{6,1},{6,2},{6,3},{6,4},{6,5},{5,6},{4,6},{3,6},{2,6},{1,6},{0,6},{0,7},{0,8},{1,8},{2,8},{3,8},{4,8},{5,8},
        {6,9},{6,10},{6,11},{6,12},{6,13},{6,14},{7,14},{8,14},{8,13},{8,12},{8,11},{8,10},{8,9},{9,8},{10,8},{11,8},{12,8},{13,8},{14,8},
        {14,7},{14,6},{13,6},{12,6},{11,6},{10,6},{9,6},{8,5},{8,4},{8,3},{8,2},{8,1},{8,0},{7,0},{6,0}};
    private static final char[] DIRS = {'→', '↓', '←', '↑'};

    /**
     * Builds the board of a difficulty level (Factory Method): the tracks and home paths, the start and
     * arrow squares in their fixed places, and the safe, question and surprise squares at random places
     * on the shared tracks (FR-BRD-01 to FR-BRD-05).
     * @param d the difficulty level
     * @param rnd the random generator used to place the special squares
     * @return a new board
     */
    public static Board create(Difficulty d, Random rnd) {
        Board b = new Board(d);
        int g = d.gridSize;
        for (Animal a : Animal.BOARD_ORDER) {
            int k = a.boardIndex();
            List<int[]> route = new ArrayList<>();
            for (int[] rc : baseRoute(d)) route.add(rotate(rc, g, k));
            List<String> keys = new ArrayList<>();
            for (int i = 0; i < route.size(); i++) {
                int[] rc = route.get(i);
                String key = Board.key(rc[0], rc[1]);
                keys.add(key);
                Cell c = b.cells.computeIfAbsent(key, x -> new Cell(rc[0], rc[1]));
                if (i >= route.size() - 5) { c.kind = Cell.Kind.HOME; c.homeOwner = a; }
            }
            b.cells.get(keys.get(0)).startOwner = a;
            for (int[] rc : baseArrows(d)) {
                int[] r = rotate(rc, g, k);
                Cell c = b.cells.get(Board.key(r[0], r[1]));
                c.arrowOwner = a; c.arrowDir = DIRS[k];
            }
            keys.add(Board.finishKey(a));
            b.routes.put(a, keys);
        }
        placeSpecials(b, rnd);
        return b;
    }

    static List<int[]> ring(int n) {
        List<int[]> a = new ArrayList<>();
        for (int c = 0; c < n; c++) a.add(new int[]{0, c});
        for (int r = 1; r < n; r++) a.add(new int[]{r, n - 1});
        for (int c = n - 2; c >= 0; c--) a.add(new int[]{n - 1, c});
        for (int r = n - 2; r >= 1; r--) a.add(new int[]{r, 0});
        return a;
    }
    private static int[] off(int[] rc, int d) { return new int[]{rc[0] + d, rc[1] + d}; }

    static List<int[]> baseRoute(Difficulty d) {
        int o = d.offset; List<int[]> r = new ArrayList<>();
        if (d == Difficulty.MEDIUM) { List<int[]> ring = ring(17); for (int i = 0; i <= 57; i++) r.add(ring.get(i)); }
        if (d == Difficulty.HARD) {
            List<int[]> outer = ring(19), mid = ring(17);
            for (int i = 0; i <= 70; i++) r.add(outer.get(i));
            r.add(off(mid.get(63), 1));
            for (int i = 0; i <= 57; i++) r.add(off(mid.get(i), 1));
        }
        if (d != Difficulty.EASY) r.add(off(INNER[51], o));
        for (int i = 0; i <= 50; i++) r.add(off(INNER[i], o));
        for (int c = 1; c <= 5; c++) r.add(new int[]{7 + o, c + o});      // home path
        return r;
    }
    static List<int[]> baseArrows(Difficulty d) {
        int o = d.offset; List<int[]> a = new ArrayList<>();
        a.add(new int[]{7 + o, o});
        if (d == Difficulty.MEDIUM) a.add(new int[]{7, 0});
        if (d == Difficulty.HARD) { a.add(new int[]{2, 0}); a.add(new int[]{8, 1}); }
        return a;
    }
    static int[] rotate(int[] rc, int g, int k) {
        int r = rc[0], c = rc[1];
        for (int i = 0; i < k; i++) { int nr = c, nc = g - 1 - r; r = nr; c = nc; }
        return new int[]{r, c};
    }
    private static void placeSpecials(Board b, Random rnd) {
        Difficulty d = b.difficulty;
        List<Cell> cand = new ArrayList<>();
        for (Cell c : b.cells.values()) if (c.kind == Cell.Kind.TRACK && c.startOwner == null && c.arrowOwner == null) cand.add(c);
        Collections.shuffle(cand, rnd);
        int p = 0;
        for (int i = 0; i < d.safeSquares; i++) cand.get(p++).special = Cell.Special.SAFE;
        for (Difficulty lvl : Difficulty.values())
            for (int i = 0; i < d.questionsPerLevel; i++) { Cell c = cand.get(p++); c.special = Cell.Special.QUESTION; c.questionLevel = lvl; }
        for (int i = 0; i < d.surpriseSquares; i++) cand.get(p++).special = Cell.Special.SURPRISE;
    }
}
