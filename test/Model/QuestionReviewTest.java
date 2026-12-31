package Model;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.Before;
import org.junit.Test;

/**
 * JUnit 4 unit tests of {@link QuestionReview} (bonus: question review): only the asked questions, their order,
 * deleted questions, and a game that was saved and continued. The questions are made in memory – no database.
 * Test IDs QR-01 … QR-08, one assert each. Developer: Samah.
 */
public class QuestionReviewTest {
    private List<Question> bank;
    private Map<Difficulty, Set<Integer>> used;

    private static Question question(int id, Difficulty level) {
        return new Question(id, level, "Test", "Question " + id + "?", new String[]{"A", "B", "C", "D"}, 0);
    }

    /** Fixture: five questions, not in order, and none asked yet. */
    @Before
    public void setUp() {
        bank = new ArrayList<>(Arrays.asList(question(5, Difficulty.HARD), question(4, Difficulty.EASY), question(3, Difficulty.MEDIUM),
                question(2, Difficulty.EASY), question(1, Difficulty.HARD)));
        used = new EnumMap<>(Difficulty.class);
        for (Difficulty d : Difficulty.values()) used.put(d, new HashSet<>());
    }

    private String ids() {
        List<String> ids = new ArrayList<>();
        for (Question q : QuestionReview.of(bank, used)) ids.add(String.valueOf(q.id));
        return String.join(",", ids);
    }

    /** QR-01: no question asked. */
    @Test
    public void nothingAsked() {
        assertEquals("", ids());
    }

    /** QR-02: only the asked question is shown. */
    @Test
    public void onlyAskedQuestions() {
        used.get(Difficulty.MEDIUM).add(3);
        assertEquals("3", ids());
    }

    /** QR-03: easy, medium, hard, and by id inside a level. */
    @Test
    public void orderedByLevelAndId() {
        used.get(Difficulty.HARD).addAll(Arrays.asList(5, 1));
        used.get(Difficulty.MEDIUM).add(3);
        used.get(Difficulty.EASY).addAll(Arrays.asList(4, 2));
        assertEquals("2,4,3,1,5", ids());
    }

    /** QR-04: a question that was deleted after it was asked is left out. */
    @Test
    public void deletedQuestionIsLeftOut() {
        used.get(Difficulty.EASY).addAll(Arrays.asList(2, 99));
        assertEquals("2", ids());
    }

    /** QR-05: a level without an entry has no asked questions. */
    @Test
    public void missingLevel() {
        used.remove(Difficulty.HARD);
        used.get(Difficulty.EASY).add(2);
        assertEquals("2", ids());
    }

    /** QR-06: the order of the question bank itself does not change. */
    @Test
    public void bankIsNotChanged() {
        used.get(Difficulty.EASY).addAll(Arrays.asList(4, 2));
        QuestionReview.of(bank, used);
        assertEquals(5, bank.get(0).id);
    }

    private static Game game() {
        return new Game(Difficulty.MEDIUM, Arrays.asList(new Player("Samah", Animal.CAT), new Player("Habib", Animal.BIRD)), new Random(2026));
    }

    /** QR-07: a new game has nothing to review. */
    @Test
    public void newGame() {
        used = game().usedQuestions;
        assertEquals("", ids());
    }

    /** QR-08: a game that was saved and continued still knows its questions. */
    @Test
    public void savedGameKeepsItsQuestions() {
        Game g = game();
        g.usedQuestions.get(Difficulty.HARD).add(1);
        used = GameSnapshot.read(GameSnapshot.write(g, Game.Phase.ROLL)).game.usedQuestions;
        assertEquals("1", ids());
    }
}
