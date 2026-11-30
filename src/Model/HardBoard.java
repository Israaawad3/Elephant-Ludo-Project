package Model;

import java.util.*;

/**
 * Factory Method pattern – a <b>Concrete Product</b>: the Hard board, 19 × 19.
 * Adds a 72-square outer track and the 64-square middle track around the classic board, with an arrow from
 * each track to the next one inwards. Created by {@link HardBoardCreator}.
 */
public final class HardBoard extends Board {
    HardBoard() {
        super(Difficulty.HARD);
    }

    /** @return the part of the 72-square outer ring and of the 64-square middle ring that the top-left animal walks */
    @Override
    protected List<int[]> outerTrack() {
        List<int[]> outer = ring(19);
        List<int[]> mid = ring(17);
        List<int[]> r = new ArrayList<>();
        for (int i = 0; i <= 70; i++) r.add(outer.get(i));
        r.add(off(mid.get(63), 1));
        for (int i = 0; i <= 57; i++) r.add(off(mid.get(i), 1));
        return r;
    }

    /** @return the arrows from the outer track to the middle track and from the middle track to the inner track */
    @Override
    protected List<int[]> outerArrows() {
        List<int[]> a = new ArrayList<>();
        a.add(new int[]{2, 0});
        a.add(new int[]{8, 1});
        return a;
    }
}
