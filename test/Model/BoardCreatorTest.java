package Model;

import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.assertEquals;

import java.util.*;
import org.junit.Before;
import org.junit.Test;

/**
 * JUnit 4 unit tests of the Factory Method pattern: {@link BoardCreator}, its three creators and the boards they
 * build (FR-BRD-01 to FR-BRD-05). Test IDs BT-01 … BT-16, one assert each. Developer: Samar.
 */
public class BoardCreatorTest {
    private static final long SEED = 2026;

    private Board easy, medium, hard;

    /** Fixture: one board of every level. The seed is fixed, so every run places the special squares the same way. */
    @Before
    public void setUp() {
        easy = new EasyBoardCreator().create(new Random(SEED));
        medium = new MediumBoardCreator().create(new Random(SEED));
        hard = new HardBoardCreator().create(new Random(SEED));
    }

    /** @return the special square (kind and question level) of every square, in board order */
    private static List<String> specials(Board b) {
        List<String> r = new ArrayList<>();
        for (Cell c : b.cells()) r.add(c.key() + " " + c.special + " " + c.questionLevel);
        return r;
    }

    /** @return how many question squares of a level the board has */
    private static int questions(Board b, Difficulty level) {
        int n = 0;
        for (Cell c : b.cells()) if (c.special == Cell.Special.QUESTION && c.questionLevel == level) n++;
        return n;
    }

    /* ---------- the factory method: which board is created ---------- */

    /** BT-01: the creator of the Easy level builds an EasyBoard. */
    @Test
    public void easyLevelCreatesEasyBoard() {
        Board board = Difficulty.EASY.boardCreator().create(new Random(SEED));
        assertThat(board, instanceOf(EasyBoard.class));
    }

    /** BT-02: the creator of the Medium level builds a MediumBoard. */
    @Test
    public void mediumLevelCreatesMediumBoard() {
        Board board = Difficulty.MEDIUM.boardCreator().create(new Random(SEED));
        assertThat(board, instanceOf(MediumBoard.class));
    }

    /** BT-03: the creator of the Hard level builds a HardBoard. */
    @Test
    public void hardLevelCreatesHardBoard() {
        Board board = Difficulty.HARD.boardCreator().create(new Random(SEED));
        assertThat(board, instanceOf(HardBoard.class));
    }

    /* ---------- routes ---------- */

    /** BT-04: the Easy route has 57 positions: 51 track squares, 5 home-path squares and the finish (FR-BRD-01). */
    @Test
    public void easyRouteLength() {
        assertEquals(57, easy.routeLength());
    }

    /** BT-05: the 64-square outer track makes the Medium route 116 positions long (FR-BRD-02). */
    @Test
    public void mediumRouteLength() {
        assertEquals(116, medium.routeLength());
    }

    /** BT-06: the 64- and 72-square outer tracks make the Hard route 188 positions long (FR-BRD-02). */
    @Test
    public void hardRouteLength() {
        assertEquals(188, hard.routeLength());
    }

    /** BT-07: the four animals start on four different squares (FR-BRD-04). */
    @Test
    public void everyAnimalHasItsOwnStartSquare() {
        Set<String> starts = new HashSet<>();
        for (Animal a : Animal.values()) starts.add(hard.route(a).get(0));
        assertEquals(4, starts.size());
    }

    /** BT-08: the last position of a route is the finish of that animal, not of another one. */
    @Test
    public void routeEndsAtTheOwnFinish() {
        String expected = Board.finishKey(Animal.FROG);
        String lastSquare = medium.route(Animal.FROG).get(medium.finishIndex());
        assertEquals(expected, lastSquare);
    }

    /** BT-09: the home path of the Cat is private: none of its 5 squares is on the route of the Bird. */
    @Test
    public void homePathIsPrivate() {
        List<String> shared = new ArrayList<>(easy.route(Animal.CAT).subList(easy.finishIndex() - 5, easy.finishIndex()));
        shared.retainAll(easy.route(Animal.BIRD));
        assertEquals(Collections.emptyList(), shared);
    }

    /* ---------- special squares ---------- */

    /** BT-10: the Hard board has 12 arrow squares, 3 for each animal (FR-BRD-03). */
    @Test
    public void hardBoardHasTwelveArrows() {
        assertEquals(12, hard.arrowCount());
    }

    /** BT-11: the Medium board has 8 safe squares (FR-BRD-03). */
    @Test
    public void mediumBoardHasEightSafeSquares() {
        assertEquals(8, medium.count(Cell.Special.SAFE));
    }

    /** BT-12: the Hard board has 3 question squares of the hard level (FR-BRD-03). */
    @Test
    public void hardBoardHasThreeHardQuestionSquares() {
        assertEquals(3, questions(hard, Difficulty.HARD));
    }

    /** BT-13: the Easy board has no question squares (FR-BRD-03). */
    @Test
    public void easyBoardHasNoQuestionSquares() {
        assertEquals(0, easy.count(Cell.Special.QUESTION));
    }

    /** BT-14: on 200 random Hard boards no special square is on a start, arrow or home-path square (FR-BRD-05). */
    @Test(timeout = 10000)
    public void specialSquaresAreOnlyOnRegularSquares() {
        int wrong = 0;
        for (int seed = 0; seed < 200; seed++)
            for (Cell c : new HardBoardCreator().create(new Random(seed)).cells())
                if (c.special != Cell.Special.NONE && (c.kind == Cell.Kind.HOME || c.startOwner != null || c.arrowOwner != null)) wrong++;
        assertEquals(0, wrong);
    }

    /** BT-15: another random seed places the special squares elsewhere, so games differ (FR-BRD-05). */
    @Test
    public void anotherSeedGivesAnotherPlacement() {
        List<String> first = specials(hard);
        List<String> second = specials(new HardBoardCreator().create(new Random(SEED + 1)));
        assertThat(second, is(not(first)));
    }

    /** BT-16: the squares of a finished board cannot be removed from outside the Model. */
    @Test(expected = UnsupportedOperationException.class)
    public void squaresAreReadOnly() {
        easy.cells().clear();
    }
}
