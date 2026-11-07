package Model;

import java.util.*;

/** Board geometry for one game: the squares and the route of every animal. Created by {@link BoardFactory}. */
public class Board {
    public final Difficulty difficulty;
    public final int size, offset;
    final Map<String, Cell> cells = new LinkedHashMap<>();
    final Map<Animal, List<String>> routes = new EnumMap<>(Animal.class);

    Board(Difficulty d) { this.difficulty = d; this.size = d.gridSize; this.offset = d.offset; }

    public static String key(int r, int c) { return r + "," + c; }
    public static String finishKey(Animal a) { return "F-" + a.name(); }
    public static boolean isFinishKey(String k) { return k != null && k.startsWith("F-"); }

    public Collection<Cell> cells() { return Collections.unmodifiableCollection(cells.values()); }
    public Cell cell(String key) { return cells.get(key); }
    /** Route of an animal: index 0 = start square … last 6 = home path (5) + finish. */
    public List<String> route(Animal a) { return Collections.unmodifiableList(routes.get(a)); }
    /** number of positions on a route (including the finish) */
    public int routeLength() { return routes.get(Animal.CAT).size(); }
    public int finishIndex() { return routeLength() - 1; }

    public long count(Cell.Special s) { return cells.values().stream().filter(c -> c.special == s).count(); }
    public long arrowCount() { return cells.values().stream().filter(c -> c.arrowOwner != null).count(); }
}
