package View;

import static org.junit.Assert.assertEquals;

import Model.Animal;
import Model.Difficulty;
import Model.Game;
import Model.GameEvent;
import Model.GameRecording;
import Model.Player;
import java.util.Arrays;
import java.util.Random;
import org.junit.Test;

/**
 * JUnit 4 unit tests of the "30 s" speed of {@link ReplayPanel} (bonus: game replay). No window is opened.
 * Test IDs RP-01 … RP-03, one assert each. Developer: Samah.
 */
public class ReplayPanelTest {
    private static final double EXACT = 0.0001;

    /** @return a recording with the start, {@code moments} messages and {@code steps} steps of a piece */
    private static GameRecording recording(int moments, int steps) {
        Game g = new Game(Difficulty.HARD, Arrays.asList(new Player("Samah", Animal.CAT), new Player("Habib", Animal.BIRD)), new Random(2026));
        GameRecording r = new GameRecording(g);
        for (int i = 1; i <= moments; i++) g.say("Message " + i);
        for (int i = 1; i <= steps; i++) {
            g.players.get(0).pieces[0] = i;
            g.notifyObservers(GameEvent.Type.PIECE_MOVED);
        }
        return r;
    }

    /** RP-01: 100 moments of 900 ms are 90 seconds, so three times as fast. */
    @Test
    public void longGame() {
        assertEquals(3, ReplayPanel.wholeGameSpeed(recording(100, 0)), EXACT);
    }

    /** RP-02: a step of a piece takes 120 ms (100 moments and 100 steps; the last frame needs no time). */
    @Test
    public void stepsAreShorter() {
        assertEquals((101 * 900 + 99 * 120) / 30000.0, ReplayPanel.wholeGameSpeed(recording(100, 100)), EXACT);
    }

    /** RP-03: a very short game is not slowed down. */
    @Test
    public void shortGame() {
        assertEquals(1, ReplayPanel.wholeGameSpeed(recording(1, 0)), EXACT);
    }
}
