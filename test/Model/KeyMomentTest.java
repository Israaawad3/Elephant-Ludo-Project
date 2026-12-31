package Model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import org.junit.Before;
import org.junit.Test;

/**
 * JUnit 4 unit tests of {@link KeyMoment} (bonus: key moments): lost pieces, pieces at the finish, new leaders, their
 * order, and jumping to the next one. Test IDs KM-01 … KM-13, one assert each. Developer: Samah.
 */
public class KeyMomentTest {
    private Game game;
    private Player bird, cat;
    private GameRecording recording;

    /** Fixture: an Easy game; the bird plays first in the list (castle order), then the cat. */
    @Before
    public void setUp() {
        game = new Game(Difficulty.EASY, Arrays.asList(new Player("Samah", Animal.CAT), new Player("Habib", Animal.BIRD)), new Random(2026));
        recording = new GameRecording(game);
        bird = game.players.get(0);
        cat = game.players.get(1);
    }

    private void put(Player p, int piece, int position, String message) {
        p.pieces[piece] = position;
        game.say(message);
    }

    private String texts() {
        return KeyMoment.of(recording, game).stream().map(m -> m.text).collect(Collectors.joining(", "));
    }

    /** KM-01: a game that just started has none. */
    @Test
    public void noneAtTheStart() {
        assertEquals("", texts());
    }

    /** KM-02: a normal move is not a key moment. */
    @Test
    public void normalMove() {
        put(cat, 0, 4, "Moved.");
        assertEquals("", texts());
    }

    /** KM-03: a piece that leaves the castle is not a key moment. */
    @Test
    public void leavingTheCastle() {
        put(cat, 0, 0, "Out.");
        assertEquals("", texts());
    }

    /** KM-04: a captured piece. */
    @Test
    public void capture() {
        put(cat, 0, 4, "Moved.");
        put(cat, 0, -1, "Habib moved piece 1. Capture! Samah's piece returns to its castle.");
        assertEquals("Samah's piece was captured", texts());
    }

    /** KM-05: a piece sent back by a surprise was not captured. */
    @Test
    public void surprise() {
        put(cat, 0, 4, "Moved.");
        put(cat, 0, -1, "Surprise: back to the castle.");
        assertEquals("Samah's piece went back to the castle", texts());
    }

    /** KM-06: the first piece at the finish. */
    @Test
    public void firstPieceHome() {
        put(cat, 0, game.finish(), "Finish.");
        assertEquals("Samah brought piece 1 of 4 home", texts());
    }

    /** KM-07: the last piece at the finish. */
    @Test
    public void lastPieceHome() {
        for (int k = 0; k < 3; k++) cat.pieces[k] = game.finish();
        recording = new GameRecording(game);
        put(cat, 3, game.finish(), "Finish.");
        assertEquals("Samah brought all four pieces home", texts());
    }

    /** KM-08: a piece that stays at the finish is counted once. */
    @Test
    public void finishIsCountedOnce() {
        put(cat, 0, game.finish(), "Finish.");
        put(cat, 1, 2, "Moved.");
        assertEquals("Samah brought piece 1 of 4 home", texts());
    }

    /** KM-09: another player takes the lead. */
    @Test
    public void newLeader() {
        put(cat, 0, 4, "Moved.");
        put(bird, 0, 9, "Moved on.");
        assertEquals("Habib took the lead", texts());
    }

    /** KM-10: the same leader after a tie is not new. */
    @Test
    public void sameLeaderAfterATie() {
        put(cat, 0, 4, "Moved.");
        put(bird, 0, 4, "Tie.");
        put(cat, 0, 6, "Moved on.");
        assertEquals("", texts());
    }

    private List<KeyMoment> twoMoments() {     // frame 2: Habib leads, frame 3: Samah leads
        put(cat, 0, 4, "One.");
        put(bird, 0, 9, "Two.");
        put(cat, 0, 12, "Three.");
        return KeyMoment.of(recording, game);
    }

    /** KM-11: the next moment is the first one after the frame. */
    @Test
    public void next() {
        assertEquals(2, KeyMoment.next(twoMoments(), 1).frame);
    }

    /** KM-12: a moment at the frame itself is skipped. */
    @Test
    public void nextSkipsTheCurrentFrame() {
        assertEquals(3, KeyMoment.next(twoMoments(), 2).frame);
    }

    /** KM-13: nothing after the last moment. */
    @Test
    public void nothingAfterTheLast() {
        assertNull(KeyMoment.next(twoMoments(), 3));
    }
}
