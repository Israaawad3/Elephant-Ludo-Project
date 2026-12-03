package Model;

/** Factory Method pattern – a <b>Concrete Creator</b>: creates the Medium board ({@link MediumBoard}). */
public class MediumBoardCreator extends BoardCreator {
    /** @return a new, empty {@link MediumBoard} */
    @Override
    protected Board createBoard() {
        return new MediumBoard();
    }
}
