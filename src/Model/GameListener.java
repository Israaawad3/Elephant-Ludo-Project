package Model;

/** Observer: the view registers to be told when the game state changes. */
public interface GameListener { void gameChanged(Game game); }
