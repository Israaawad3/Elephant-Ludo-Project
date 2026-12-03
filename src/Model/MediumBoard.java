package Model;

import java.util.*;

/**
 * Factory Method pattern – a <b>Concrete Product</b>: the Medium board, 17 × 17.
 * Adds a 64-square outer track around the classic board, with an arrow that leads from it to the inner track.
 * Created by {@link MediumBoardCreator}.
 */
public final class MediumBoard extends Board {
    MediumBoard() {
        super(Difficulty.MEDIUM);
    }

    /** @return the part of the 64-square outer ring (17 × 17) that the top-left animal walks before the inner track */
    @Override
    protected List<int[]> outerTrack() {
        List<int[]> ring = ring(17);
        List<int[]> r = new ArrayList<>();
        for (int i = 0; i <= 57; i++) r.add(ring.get(i));
        return r;
    }

    /** @return the arrow that leads from the outer track to the inner track */
    @Override
    protected List<int[]> outerArrows() {
        List<int[]> a = new ArrayList<>();
        a.add(new int[]{7, 0});
        return a;
    }
}
