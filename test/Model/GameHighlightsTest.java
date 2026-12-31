package Model;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * JUnit 4 unit tests of {@link GameHighlights} (bonus: game highlights): a clear leader, a tie, nothing counted, and
 * the least number of questions for "All answers right" (boundary values 1 and 2).
 * Test IDs GH-01 … GH-11, one assert each. Developer: Samah.
 */
public class GameHighlightsTest {
    private Player samah, habib, israa;
    private List<Player> players;

    /** Fixture: three players without captures or answers. */
    @Before
    public void setUp() {
        samah = new Player("Samah", Animal.CAT);
        habib = new Player("Habib", Animal.BIRD);
        israa = new Player("Israa", Animal.RABBIT);
        players = Arrays.asList(samah, habib, israa);
    }

    private static void answers(Player p, int right, int asked) {
        p.questionsCorrect = right;
        p.questionsAsked = asked;
    }

    private String awards(Player p) {
        return String.join(", ", GameHighlights.of(p, players));
    }

    /** GH-01: nothing counted – no awards. */
    @Test
    public void nothingCounted() {
        assertEquals("", awards(samah));
    }

    /** GH-02: the most captures. */
    @Test
    public void mostCaptures() {
        samah.capturesMade = 2;
        habib.capturesMade = 1;
        assertEquals("Most captures", awards(samah));
    }

    /** GH-03: fewer captures than the leader – no award. */
    @Test
    public void fewerCaptures() {
        samah.capturesMade = 2;
        habib.capturesMade = 1;
        assertEquals("", awards(habib));
    }

    /** GH-04: a tie in captures – no award. */
    @Test
    public void tieInCaptures() {
        samah.capturesMade = 2;
        israa.capturesMade = 2;
        assertEquals("", awards(samah));
    }

    /** GH-05: the most right answers, although one was wrong. */
    @Test
    public void quizMaster() {
        answers(samah, 3, 4);
        answers(habib, 1, 3);
        assertEquals("Quiz master", awards(samah));
    }

    /** GH-06: a tie in right answers – no award. */
    @Test
    public void tieInAnswers() {
        answers(samah, 2, 3);
        answers(habib, 2, 4);
        assertEquals("", awards(samah));
    }

    /** GH-07: two of two right is enough, also for a player who does not lead. */
    @Test
    public void allRightWithTwoQuestions() {
        answers(samah, 3, 4);
        answers(habib, 2, 2);
        assertEquals("All answers right", awards(habib));
    }

    /** GH-08: one of one right is not enough. */
    @Test
    public void allRightNeedsTwoQuestions() {
        answers(samah, 3, 4);
        answers(habib, 1, 1);
        assertEquals("", awards(habib));
    }

    /** GH-09: only wrong answers – no award. */
    @Test
    public void onlyWrongAnswers() {
        answers(samah, 0, 3);
        assertEquals("", awards(samah));
    }

    /** GH-10: one player can get every award, in a fixed order. */
    @Test
    public void allAwards() {
        samah.capturesMade = 1;
        answers(samah, 2, 2);
        assertEquals("Most captures, Quiz master, All answers right", awards(samah));
    }

    /** GH-11: the place in the ranking does not matter. */
    @Test
    public void lastPlayerCanLead() {
        israa.capturesMade = 1;
        assertEquals("Most captures", awards(israa));
    }
}
