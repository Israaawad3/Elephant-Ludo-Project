package Model;

import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

/**
 * JUnit 4 unit tests of {@link Certificate} (bonus: winner certificate): the texts for 2, 3 and 4 players, the
 * singular and plural of the facts, and a file name that is safe on every system.
 * Test IDs CT-01 … CT-15, one assert each. Developer: Samah.
 */
public class CertificateTest {
    private Player samah;

    /** Fixture: the winner, without any answers or captures yet. */
    @Before
    public void setUp() {
        samah = new Player("Samah", Animal.CAT);
    }

    private static HistoryRecord game(Difficulty d, String... others) {
        String[] places = {"Samah", "", "", ""};
        System.arraycopy(others, 0, places, 1, others.length);
        return new HistoryRecord(7, d, "31/12/2026;18:05:09", places, "00:12:30");
    }

    private Certificate certificate() {
        return new Certificate(samah, game(Difficulty.MEDIUM, "Habib"));
    }

    private static String fileNameOf(String player) {
        return new Certificate(new Player(player, Animal.CAT), game(Difficulty.EASY, "Habib")).fileName();
    }

    /** CT-01: the certificate carries the winner's name. */
    @Test
    public void nameIsTheWinner() {
        assertEquals("Samah", certificate().name());
    }

    /** CT-02: two players – one opponent. */
    @Test
    public void oneOpponent() {
        assertEquals("won a Medium game against Habib", certificate().achievement());
    }

    /** CT-03: three players – "and" between the opponents. */
    @Test
    public void twoOpponents() {
        assertEquals("won a Hard game against Habib and Israa", new Certificate(samah, game(Difficulty.HARD, "Habib", "Israa")).achievement());
    }

    /** CT-04: four players, and "an" before Easy. */
    @Test
    public void threeOpponentsOnEasy() {
        assertEquals("won an Easy game against Habib, Israa and Samar", new Certificate(samah, game(Difficulty.EASY, "Habib", "Israa", "Samar")).achievement());
    }

    /** CT-05: an unused place that is null is skipped. */
    @Test
    public void nullPlaceIsSkipped() {
        assertEquals("Habib", new Certificate(samah, game(Difficulty.EASY, "Habib", null)).opponents());
    }

    /** CT-06: no questions and no captures – no facts. */
    @Test
    public void noFacts() {
        assertEquals("", certificate().facts());
    }

    /** CT-07: one question is singular. */
    @Test
    public void oneQuestion() {
        samah.questionsAsked = 1;
        samah.questionsCorrect = 1;
        assertEquals("1 of 1 question right", certificate().facts());
    }

    /** CT-08: questions and captures together, in the plural. */
    @Test
    public void questionsAndCaptures() {
        samah.questionsAsked = 4;
        samah.questionsCorrect = 3;
        samah.capturesMade = 2;
        assertEquals("3 of 4 questions right · 2 captures", certificate().facts());
    }

    /** CT-09: one capture is singular, and no questions are mentioned. */
    @Test
    public void oneCaptureOnly() {
        samah.capturesMade = 1;
        assertEquals("1 capture", certificate().facts());
    }

    /** CT-10: only wrong answers are shown too. */
    @Test
    public void onlyWrongAnswers() {
        samah.questionsAsked = 2;
        assertEquals("0 of 2 questions right", certificate().facts());
    }

    /** CT-11: the game number, the date without the time, and the length. */
    @Test
    public void details() {
        assertEquals("Game 7 · 31/12/2026 · 00:12:30", certificate().details());
    }

    /** CT-12: the file name has the player and the game. */
    @Test
    public void fileName() {
        assertEquals("certificate_Samah_game7.png", certificate().fileName());
    }

    /** CT-13: characters that a file name cannot have are replaced. */
    @Test
    public void fileNameWithoutForbiddenCharacters() {
        assertEquals("certificate_a_b_c_game7.png", fileNameOf("a/b\\:*?\"<>|c"));
    }

    /** CT-14: a name cannot lead to another folder. */
    @Test
    public void fileNameStaysInTheFolder() {
        assertEquals("certificate_x_game7.png", fileNameOf("../x").replace("__", "_"));
    }

    /** CT-15: Hebrew letters stay. */
    @Test
    public void fileNameKeepsHebrew() {
        assertEquals("certificate_\u05E1\u05DE\u05D0\u05D7_game7.png", fileNameOf("\u05E1\u05DE\u05D0\u05D7"));
    }
}
