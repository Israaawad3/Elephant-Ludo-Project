package Model;

/** Factory Method pattern – a <b>Concrete Creator</b>: creates the Hard board ({@link HardBoard}). */
public class HardBoardCreator extends BoardCreator {
    /** @return a new, empty {@link HardBoard} */
    @Override
    protected Board createBoard() {
        return new HardBoard();
    }
}
