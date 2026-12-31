package View;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import Model.Animal;
import org.junit.Test;

/**
 * JUnit 4 unit tests of {@link RaceChart} (bonus: race chart): which moment a click on the chart chooses (boundary
 * values), and a color of its own for every player. No window is opened.
 * Test IDs RC-01 … RC-06, one assert each. Developer: Samah.
 */
public class RaceChartTest {
    /** The chart is 460 pixels wide, so the lines are 400 pixels wide, from 44 to 444. */
    private static final int WIDTH = 460, FRAMES = 101;

    /** RC-01: the left end is the start of the game. */
    @Test
    public void leftEnd() {
        assertEquals(0, RaceChart.frameAt(44, WIDTH, FRAMES));
    }

    /** RC-02: the middle of the lines is the middle of the game. */
    @Test
    public void middle() {
        assertEquals(50, RaceChart.frameAt(244, WIDTH, FRAMES));
    }

    /** RC-03: the right end is the last frame. */
    @Test
    public void rightEnd() {
        assertEquals(100, RaceChart.frameAt(444, WIDTH, FRAMES));
    }

    /** RC-04: dragging out of the chart on the left stays at the start. */
    @Test
    public void leftOfTheChart() {
        assertEquals(0, RaceChart.frameAt(-50, WIDTH, FRAMES));
    }

    /** RC-05: dragging out of the chart on the right stays at the end. */
    @Test
    public void rightOfTheChart() {
        assertEquals(100, RaceChart.frameAt(900, WIDTH, FRAMES));
    }

    /** RC-06: four players, four colors. */
    @Test
    public void colorsAreDifferent() {
        assertEquals(4, Arrays.stream(Animal.values()).map(RaceChart::color).distinct().count());
    }
}
