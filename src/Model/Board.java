package Model;

import java.util.*;

/** Board geometry for one game: the squares and the route of every animal. Created by {@link BoardFactory}. */
public class Board {
    public final Difficulty difficulty;
    public final int size, offset;
    final Map<String, Cell> cells = new LinkedHashMap<>();
    final Map<Animal, List<String>> routes = new EnumMap<>(Animal.class);

    Board(Difficulty d) { this.difficulty = d; this.size = d.gridSize; this.offset = d.offset; }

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
