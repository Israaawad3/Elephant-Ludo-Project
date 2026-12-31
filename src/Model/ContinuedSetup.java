package Model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Setup of a continued game: "Play again" starts a game with the choices of the setup screen, but a saved game is
 * continued without that screen. So the choices are taken from the game itself; otherwise "Play again" would find an
 * empty setup, or the players of another game.
 */
public final class ContinuedSetup {
    private ContinuedSetup() {}

    /**
     * Fills the setup with the players, the level and the timers of a game. Places that are not used get an empty
     * name and one of the animals that are still free.
     *
     * @param game the continued game
     * @param setup the setup to fill
     */
    public static void fill(Game game, GameSetup setup) {
        setup.count = game.players.size();
        setup.difficulty = game.difficulty;
        setup.turnSeconds = game.turnSeconds;
        setup.questionSeconds = game.questionSeconds;
        Set<Animal> free = EnumSet.allOf(Animal.class);
        for (Player p : game.players) free.remove(p.animal);
        for (int i = 0; i < GameSetup.MAX_PLAYERS; i++) {
            Player p = i < setup.count ? game.players.get(i) : null;
            setup.names[i] = p == null ? "" : p.name;
            setup.bots[i] = p != null && p.isBot;
            setup.botLevels[i] = setup.bots[i] ? p.botLevel : 1;
            if (p == null) {
                setup.animals[i] = free.iterator().next();
                free.remove(setup.animals[i]);
            } else setup.animals[i] = p.animal;
        }
    }
}
