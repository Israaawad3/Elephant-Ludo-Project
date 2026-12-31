package Model;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Random;
import org.junit.Before;
import org.junit.Test;

/**
 * JUnit 4 unit tests of {@link ContinuedSetup} (bug fix: Play again after a continued game). The game is saved and
 * read again first, as in the program. Test IDs CS-01 … CS-10, one assert each. Developer: Samah.
 */
public class ContinuedSetupTest {
    private GameSetup setup;

    /** Fixture: the setup still has the choices of another game; then a Hard game of a human and a hard bot is continued. */
    @Before
    public void setUp() {
        Game saved = new Game(Difficulty.HARD, Arrays.asList(new Player("Samah", Animal.FROG), new Player("Bot", Animal.RABBIT, true, 2)), new Random(2026));
        saved.turnSeconds = 30;
        saved.questionSeconds = 60;
        setup = new GameSetup();
        for (int i = 0; i < GameSetup.MAX_PLAYERS; i++) setup.names[i] = "Old " + i;
        ContinuedSetup.fill(GameSnapshot.read(GameSnapshot.write(saved, Game.Phase.ROLL)).game, setup);
    }

    private int indexOf(String name) {
        return Arrays.asList(setup.names).indexOf(name);
    }

    /** CS-01: the bug – without the fix the setup of a new program start cannot start a game. */
    @Test
    public void emptySetupIsNotValid() {
        assertFalse(new GameSetup().valid());
    }

    /** CS-02: after continuing a game, Play again can start. */
    @Test
    public void setupIsValid() {
        assertTrue(setup.valid());
    }

    /** CS-03: the number of players. */
    @Test
    public void count() {
        assertEquals(2, setup.count);
    }

    /** CS-04: the level. */
    @Test
    public void level() {
        assertEquals(Difficulty.HARD, setup.difficulty);
    }

    /** CS-05: the timers. */
    @Test
    public void timers() {
        assertArrayEquals(new int[]{30, 60}, new int[]{setup.turnSeconds, setup.questionSeconds});
    }

    /** CS-06: every player keeps the animal. */
    @Test
    public void animal() {
        assertEquals(Animal.FROG, setup.animals[indexOf("Samah")]);
    }

    /** CS-07: a human stays a human. */
    @Test
    public void human() {
        assertFalse(setup.bots[indexOf("Samah")]);
    }

    /** CS-08: a bot keeps its level. */
    @Test
    public void botLevel() {
        assertEquals(2, setup.players().get(indexOf("Bot")).botLevel);
    }

    /** CS-09: names of the other game are gone. */
    @Test
    public void oldNamesAreRemoved() {
        assertArrayEquals(new String[]{"", ""}, Arrays.copyOfRange(setup.names, 2, 4));
    }

    /** CS-10: the free places have the free animals, so more players can be added. */
    @Test
    public void animalsAreDifferent() {
        assertEquals(EnumSet.allOf(Animal.class), EnumSet.copyOf(Arrays.asList(setup.animals)));
    }
}
