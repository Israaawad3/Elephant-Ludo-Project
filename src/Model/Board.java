package Model;

import java.util.*;

/**
 * Board geometry for one game: the squares and the route of every animal.
 * <p>
 * Factory Method pattern – the abstract <b>Product</b>. Each level has its own subclass ({@link EasyBoard},
 * {@link MediumBoard}, {@link HardBoard}) that knows the outer tracks and arrows of that level. All levels share
 * the classic 52-square inner track and the home path, which are defined here. Boards are created and filled by
 * a {@link BoardCreator}; the rest of the game only uses this class.
 */
public abstract class Board {
    public final Difficulty difficulty;
    public final int size, offset;
    final Map<String, Cell> cells = new LinkedHashMap<>();
    final Map<Animal, List<String>> routes = new EnumMap<>(Animal.class);

    /** The classic 52-square inner track of the top-left animal on a 15 × 15 grid, starting next to its castle. */
    static final int[][] INNER = {{6,1},{6,2},{6,3},{6,4},{6,5},{5,6},{4,6},{3,6},{2,6},{1,6},{0,6},{0,7},{0,8},{1,8},{2,8},{3,8},{4,8},{5,8},
        {6,9},{6,10},{6,11},{6,12},{6,13},{6,14},{7,14},{8,14},{8,13},{8,12},{8,11},{8,10},{8,9},{9,8},{10,8},{11,8},{12,8},{13,8},{14,8},
        {14,7},{14,6},{13,6},{12,6},{11,6},{10,6},{9,6},{8,5},{8,4},{8,3},{8,2},{8,1},{8,0},{7,0},{6,0}};

    Board(Difficulty d) { this.difficulty = d; this.size = d.gridSize; this.offset = d.offset; }

    /**
     * The squares the top-left animal walks on the outer track(s) of this level, before it reaches the inner track.
     * @return the outer-track squares in walking order; empty when the level has no outer track
     */
    protected abstract List<int[]> outerTrack();

    /**
     * The arrow squares on the outer track(s) of this level (for the top-left animal).
     * @return the arrow squares; empty when the level has no outer track
     */
    protected abstract List<int[]> outerArrows();

    /**
     * The full route of the top-left animal: the outer track(s) of the level, the inner 52-square track
     * and the 5-square home path. The routes of the other animals are this route rotated.
     * @return the route squares in walking order (the finish is added by the creator)
     */
    final List<int[]> baseRoute() {
        int o = offset;
        List<int[]> r = new ArrayList<>(outerTrack());
        if (!r.isEmpty()) r.add(off(INNER[51], o));                    // step from the outer track onto the inner track
        for (int i = 0; i <= 50; i++) r.add(off(INNER[i], o));
        for (int c = 1; c <= 5; c++) r.add(new int[]{7 + o, c + o});      // home path
        return r;
    }

    /** @return the arrow squares of the top-left animal: the arrow into the home path and the arrows of the outer tracks */
    final List<int[]> baseArrows() {
        List<int[]> a = new ArrayList<>();
        a.add(new int[]{7 + offset, offset});
        a.addAll(outerArrows());
        return a;
    }

    /**
     * @param n the side length of a square ring
     * @return the squares of the outer ring of an n × n grid, clockwise from the top-left corner
     */
    static List<int[]> ring(int n) {
        List<int[]> a = new ArrayList<>();
        for (int c = 0; c < n; c++) a.add(new int[]{0, c});
        for (int r = 1; r < n; r++) a.add(new int[]{r, n - 1});
        for (int c = n - 2; c >= 0; c--) a.add(new int[]{n - 1, c});
        for (int r = n - 2; r >= 1; r--) a.add(new int[]{r, 0});
        return a;
    }

    /**
     * @param rc a square (row, column)
     * @param d how far to move it down and to the right
     * @return the moved square
     */
    static int[] off(int[] rc, int d) { return new int[]{rc[0] + d, rc[1] + d}; }

    /**
     * @param rc a square (row, column)
     * @param g the grid size
     * @param k how many times to turn it 90° clockwise around the center of the grid
     * @return the turned square
     */
    static int[] rotate(int[] rc, int g, int k) {
        int r = rc[0], c = rc[1];
        for (int i = 0; i < k; i++) { int nr = c, nc = g - 1 - r; r = nr; c = nc; }
        return new int[]{r, c};
    }

    /**
     * @param r grid row
     * @param c grid column
     * @return the key that identifies the square at (r, c)
     */
    public static String key(int r, int c) { return r + "," + c; }
    /**
     * @param a an animal
     * @return the key of that animal's finish (the center of the board), which is not a grid square
     */
    public static String finishKey(Animal a) { return "F-" + a.name(); }
    /**
     * @param k a square key, or null
     * @return true if {@code k} is the key of a finish
     */
    public static boolean isFinishKey(String k) { return k != null && k.startsWith("F-"); }

    /** @return all squares of the board (read-only) */
    public Collection<Cell> cells() { return Collections.unmodifiableCollection(cells.values()); }
    /**
     * @param key a square key (see {@link #key})
     * @return the square with this key, or null if there is none
     */
    public Cell cell(String key) { return cells.get(key); }
    /** Route of an animal: index 0 = start square … last 6 = home path (5) + finish. */
    public List<String> route(Animal a) { return Collections.unmodifiableList(routes.get(a)); }
    /** number of positions on a route (including the finish) */
    public int routeLength() { return routes.get(Animal.CAT).size(); }
    /** @return the route position of the finish; a piece at this position has finished */
    public int finishIndex() { return routeLength() - 1; }

    /**
     * @param s a kind of special square
     * @return how many squares of that kind the board has (used to check the counts per level)
     */
    public long count(Cell.Special s) { return cells.values().stream().filter(c -> c.special == s).count(); }
    /** @return the number of arrow squares on the board (4, 8 or 12 by level) */
    public long arrowCount() { return cells.values().stream().filter(c -> c.arrowOwner != null).count(); }
}
