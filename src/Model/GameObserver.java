package Model;

/**
 * Observer pattern – Observer interface.
 * Every class that wants to react to changes of a {@link Game} (the Subject) implements this interface
 * and registers with {@link Game#addObserver(GameObserver)}. The Model only knows this interface,
 * never the concrete View or Controller classes, so the Model stays independent of Swing (loose coupling).
 */
public interface GameObserver {
    /**
     * Called by the Subject after its state changed. It may be called on the game-flow thread,
     * so an observer that touches Swing must switch to the Event Dispatch Thread itself.
     * @param event what changed, and the game it happened in
     */
    void update(GameEvent event);
}
