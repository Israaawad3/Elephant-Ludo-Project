package Model;

/** Factory Method pattern – a <b>Concrete Creator</b>: creates the Easy board ({@link EasyBoard}). */
public class EasyBoardCreator extends BoardCreator {
    /** @return a new, empty {@link EasyBoard} */
    @Override
    protected Board createBoard() {
        return new EasyBoard();
    }
}
