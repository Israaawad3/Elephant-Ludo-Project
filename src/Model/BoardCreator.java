package Model;

import java.util.*;

/**
 * Factory Method pattern – the <b>Creator</b>.
 * <p>
 * {@link #create(Random)} builds a complete, ready-to-play board: the routes of the four animals, the start
 * and arrow squares in their fixed places, and the safe, question and surprise squares at random places on the
 * shared tracks (FR-BRD-01 to FR-BRD-05). This building work is the same for every level.
 * <p>
 * What differs is <i>which</i> board is built. That decision is left to the factory method
 * {@link #createBoard()}: each concrete creator ({@link EasyBoardCreator}, {@link MediumBoardCreator},
 * {@link HardBoardCreator}) returns its own concrete product ({@link EasyBoard}, {@link MediumBoard},
 * {@link HardBoard}). This class only knows the abstract product {@link Board}, so a new level can be added by
 * writing a new board and a new creator, without changing this class or the game.
 * <p>
 * The creator of a level is obtained with {@link Difficulty#boardCreator()}.
 */
public abstract class BoardCreator {
    private static final char[] DIRS = {'→', '↓', '←', '↑'};

    /**
     * The factory method: creates the empty board of this creator's level.
     * Each concrete creator decides which {@link Board} subclass is created.
     * @return a new board with no squares yet
     */
    protected abstract Board createBoard();

    /**
     * Creates the board with {@link #createBoard()} and fills it: the squares and routes of every animal and
     * the random special squares.
     * @param rnd the random generator used to place the safe, question and surprise squares
     * @return a new board, ready to play
     */
    public final Board create(Random rnd) {
        Board b = createBoard();
        layOutRoutes(b);
        placeSpecials(b, rnd);
        return b;
    }

    /**
     * Builds the route of every animal. The board gives the route and arrows of the top-left animal;
     * they are rotated 90° clockwise for each next castle.
     * @param b the board to fill
     */
    private static void layOutRoutes(Board b) {
        int g = b.size;
        for (Animal a : Animal.BOARD_ORDER) {
            int k = a.boardIndex();
            List<int[]> route = new ArrayList<>();
            for (int[] rc : b.baseRoute()) route.add(Board.rotate(rc, g, k));
            List<String> keys = new ArrayList<>();
            for (int i = 0; i < route.size(); i++) {
                int[] rc = route.get(i);
                String key = Board.key(rc[0], rc[1]);
                keys.add(key);
                Cell c = b.cells.computeIfAbsent(key, x -> new Cell(rc[0], rc[1]));
                if (i >= route.size() - 5) {
                    c.kind = Cell.Kind.HOME;
                    c.homeOwner = a;
                }
            }
            b.cells.get(keys.get(0)).startOwner = a;
            for (int[] rc : b.baseArrows()) {
                int[] r = Board.rotate(rc, g, k);
                Cell c = b.cells.get(Board.key(r[0], r[1]));
                c.arrowOwner = a;
                c.arrowDir = DIRS[k];
            }
            keys.add(Board.finishKey(a));
            b.routes.put(a, keys);
        }
    }

    /**
     * Places the safe, question and surprise squares of the level at random on the shared tracks only
     * (not on start, arrow or home-path squares).
     * @param b the board to fill
     * @param rnd the random generator
     */
    private static void placeSpecials(Board b, Random rnd) {
        Difficulty d = b.difficulty;
        List<Cell> cand = new ArrayList<>();
        for (Cell c : b.cells.values()) {
            if (c.kind == Cell.Kind.TRACK && c.startOwner == null && c.arrowOwner == null) cand.add(c);
        }
        Collections.shuffle(cand, rnd);
        int p = 0;
        for (int i = 0; i < d.safeSquares; i++) cand.get(p++).special = Cell.Special.SAFE;
        for (Difficulty lvl : Difficulty.values()) {
            for (int i = 0; i < d.questionsPerLevel; i++) {
                Cell c = cand.get(p++);
                c.special = Cell.Special.QUESTION;
                c.questionLevel = lvl;
            }
        }
        for (int i = 0; i < d.surpriseSquares; i++) cand.get(p++).special = Cell.Special.SURPRISE;
    }
}
