package Model;

import java.util.*;

/**
 * Factory Method pattern – a <b>Concrete Product</b>: the Easy board, 15 × 15.
 * Only the classic 52-square track; no outer track and no extra arrows. Created by {@link EasyBoardCreator}.
 */
public final class EasyBoard extends Board {
    EasyBoard() {
        super(Difficulty.EASY);
    }

    /** @return an empty list: the Easy board has no outer track */
    @Override
    protected List<int[]> outerTrack() {
        return new ArrayList<>();
    }

    /** @return an empty list: the Easy board has only the arrow into the home path */
    @Override
    protected List<int[]> outerArrows() {
        return new ArrayList<>();
    }
}
