package Model;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import org.junit.Before;
import org.junit.Test;

/**
 * JUnit 4 unit tests of {@link GameRecording} (bonus: game replay and race chart): which events add a frame, moving
 * from moment to moment, the copy of the game that the replay uses, and the percentages, the leader and the lead
 * changes of the race chart. Test IDs GR-01 … GR-28, one assert each. Developer: Samah.
 */
public class GameRecordingTest {
    private static final double EXACT = 0.0001;
    private Game game;
    private Player first, second;
    private GameRecording recording;

    /** Fixture: a Medium game of two players that has just started, and its recording. */
    @Before
    public void setUp() {
        game = new Game(Difficulty.MEDIUM, Arrays.asList(new Player("Samah", Animal.CAT), new Player("Habib", Animal.BIRD)), new Random(2026));
        recording = new GameRecording(game);
        first = game.players.get(0);
        second = game.players.get(1);
    }

    private void step(Player p, int piece, int position) {
        p.pieces[piece] = position;
        game.notifyObservers(GameEvent.Type.PIECE_MOVED);
    }

    /* ---------- recording ---------- */

    /** GR-01: the recording begins with the start of the game. */
    @Test
    public void startIsRecorded() {
        assertEquals(1, recording.size());
    }

    /** GR-02: the hint "Press Roll dice" is not part of the replay. */
    @Test
    public void hintIsRemoved() {
        assertEquals(game.current().name + " was chosen at random to start.", recording.frame(0).message);
    }

    /** GR-03: one step of a piece is one frame. */
    @Test
    public void stepAddsAFrame() {
        step(first, 0, 1);
        assertEquals(2, recording.size());
    }

    /** GR-04: a step is not an announced moment. */
    @Test
    public void stepIsNoMoment() {
        step(first, 0, 1);
        assertFalse(recording.frame(1).moment);
    }

    /** GR-05: a step keeps the last message. */
    @Test
    public void stepKeepsTheMessage() {
        game.say("Samah rolled 4.");
        step(first, 0, 1);
        assertEquals("Samah rolled 4.", recording.frame(2).message);
    }

    /** GR-06: a new message is an announced moment. */
    @Test
    public void messageIsAMoment() {
        game.say("Samah rolled 4.");
        assertTrue(recording.frame(1).moment);
    }

    /** GR-07: the same message without a move adds nothing. */
    @Test
    public void sameMessageAddsNothing() {
        game.say("Samah rolled 4.");
        game.say("Samah rolled 4.");
        assertEquals(2, recording.size());
    }

    /** GR-08: events without a move or a message add nothing. */
    @Test
    public void otherEventsAddNothing() {
        game.notifyObservers(GameEvent.Type.DICE_ROLLED);
        assertEquals(1, recording.size());
    }

    /** GR-09: a frame keeps its positions when the game goes on. */
    @Test
    public void framesDoNotChangeLater() {
        step(first, 0, 1);
        step(first, 0, 9);
        Game copy = recording.copyOfGame();
        recording.show(copy, 1);
        assertEquals(1, copy.players.get(0).pieces[0]);
    }

    /** GR-10: the turn is recorded. */
    @Test
    public void turnIsRecorded() {
        game.turn = 1;
        game.say("Next player.");
        assertEquals(1, recording.frame(1).turn);
    }

    /** GR-11: Observer pattern – the recording unregisters when the game is over. */
    @Test
    public void unregistersAtTheEnd() {
        game.notifyObservers(GameEvent.Type.GAME_OVER);
        assertEquals(0, game.observerCount());
    }

    /** GR-12: nothing is recorded after the end. */
    @Test
    public void nothingAfterTheEnd() {
        game.notifyObservers(GameEvent.Type.GAME_OVER);
        step(first, 0, 5);
        assertEquals(1, recording.size());
    }

    /* ---------- moving through the recording ---------- */

    private void twoMomentsWithSteps() {      // 0 start, 1–2 steps, 3 message, 4 step
        step(first, 0, 1);
        step(first, 0, 2);
        game.say("Samah moved piece 1 by 2 steps.");
        step(second, 0, 1);
    }

    /** GR-13: forward skips the steps of a piece. */
    @Test
    public void nextMoment() {
        twoMomentsWithSteps();
        assertEquals(3, recording.nextMoment(0));
    }

    /** GR-14: forward from the last moment goes to the last frame. */
    @Test
    public void nextMomentAtTheEnd() {
        twoMomentsWithSteps();
        assertEquals(4, recording.nextMoment(3));
    }

    /** GR-15: back goes to the moment before. */
    @Test
    public void previousMoment() {
        twoMomentsWithSteps();
        assertEquals(3, recording.previousMoment(4));
    }

    /** GR-16: back from the first moment goes to the start. */
    @Test
    public void previousMomentAtTheStart() {
        twoMomentsWithSteps();
        assertEquals(0, recording.previousMoment(3));
    }

    /** GR-17: an index before the start gives the first frame. */
    @Test
    public void indexBeforeTheStart() {
        assertEquals(recording.frame(0), recording.frame(-1));
    }

    /** GR-18: an index after the end gives the last frame. */
    @Test
    public void indexAfterTheEnd() {
        step(first, 0, 1);
        assertEquals(recording.frame(1), recording.frame(2));
    }

    /* ---------- the copy for the replay ---------- */

    private static List<String> squares(Game g) {
        return g.board.cells().stream().map(c -> c.key() + c.special + c.questionLevel).sorted().collect(Collectors.toList());
    }

    /** GR-19: the copy has the same random squares. */
    @Test
    public void copyHasTheSameBoard() {
        assertEquals(squares(game), squares(recording.copyOfGame()));
    }

    /** GR-20: the copy has its own players. */
    @Test
    public void copyHasItsOwnPlayers() {
        assertNotSame(first, recording.copyOfGame().players.get(0));
    }

    /** GR-21: showing a frame does not move the pieces of the recorded game. */
    @Test
    public void gameIsNotChanged() {
        step(first, 0, 7);
        recording.show(recording.copyOfGame(), 0);
        assertArrayEquals(new int[]{7, -1, -1, -1}, first.pieces);
    }

    /* ---------- the race ---------- */

    /** GR-22: all pieces in the castle are 0 %. */
    @Test
    public void castleIsZeroPercent() {
        assertEquals(0, recording.percent(0, 0), EXACT);
    }

    /** GR-23: one of four pieces at the finish is 25 %. */
    @Test
    public void onePieceHomeIsAQuarter() {
        step(first, 0, game.finish());
        assertEquals(25, recording.percent(1, 0), EXACT);
    }

    /** GR-24: all pieces at the finish are 100 %. */
    @Test
    public void allPiecesHome() {
        Arrays.fill(first.pieces, game.finish());
        game.say("Samah finished.");
        assertEquals(100, recording.percent(1, 0), EXACT);
    }

    /** GR-25: nobody leads at the start. */
    @Test
    public void noLeaderAtTheStart() {
        assertEquals(-1, recording.leader(0));
    }

    /** GR-26: the player who is further is ahead. */
    @Test
    public void leader() {
        step(first, 0, 3);
        step(second, 0, 5);
        assertEquals(1, recording.leader(2));
    }

    /** GR-27: the first leader is not a lead change. */
    @Test
    public void firstLeaderIsNoChange() {
        step(first, 0, 3);
        assertEquals(0, recording.leadChanges());
    }

    /** GR-28: a tie on the way counts once: first, tie, second is one change. */
    @Test
    public void leadChangeOverATie() {
        step(first, 0, 3);
        step(second, 0, 3);
        step(second, 0, 4);
        assertEquals(1, recording.leadChanges());
    }
}
