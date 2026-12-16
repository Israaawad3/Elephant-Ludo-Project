package Model;

import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.MatcherAssert.assertThat;

import java.util.*;
import org.junit.Test;

/**
 * JUnit 4 unit tests of the Factory Method pattern: {@link BoardCreator}, its three creators and the boards they
 * build (FR-BRD-01 to FR-BRD-05). Test IDs BT-01 … BT-03, one assert each. Developer: Samar.
 */
public class BoardCreatorTest {
    private static final long SEED = 2026;

    /* ---------- the factory method: which board is created ---------- */

    /** BT-01: the creator of the Easy level builds an EasyBoard. */
    @Test
    public void easyLevelCreatesEasyBoard() {
        assertThat(Difficulty.EASY.boardCreator().create(new Random(SEED)), instanceOf(EasyBoard.class));
    }

    /** BT-02: the creator of the Medium level builds a MediumBoard. */
    @Test
    public void mediumLevelCreatesMediumBoard() {
        assertThat(Difficulty.MEDIUM.boardCreator().create(new Random(SEED)), instanceOf(MediumBoard.class));
    }

    /** BT-03: the creator of the Hard level builds a HardBoard. */
    @Test
    public void hardLevelCreatesHardBoard() {
        assertThat(Difficulty.HARD.boardCreator().create(new Random(SEED)), instanceOf(HardBoard.class));
    }
}
