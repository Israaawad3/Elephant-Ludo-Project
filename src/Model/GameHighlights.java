package Model;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Game highlights (bonus): the awards of the players of a finished game, from the captures and answers that the game
 * already counts. An award for "the most" needs one clear leader: on a tie nobody gets it.
 */
public final class GameHighlights {
    public static final String MOST_CAPTURES = "Most captures";
    public static final String QUIZ_MASTER = "Quiz master";
    public static final String ALL_RIGHT = "All answers right";
    /** The fewest questions for {@link #ALL_RIGHT}, so one lucky answer is not enough. */
    public static final int MIN_QUESTIONS = 2;

    private GameHighlights() {}

    /**
     * @param player  one player of the game
     * @param players all players of the game
     * @return the awards of this player, most special first; empty if there are none
     */
    public static List<String> of(Player player, List<Player> players) {
        List<String> awards = new ArrayList<>();
        if (leads(player, players, p -> p.capturesMade)) awards.add(MOST_CAPTURES);
        if (leads(player, players, p -> p.questionsCorrect)) awards.add(QUIZ_MASTER);
        if (player.questionsAsked >= MIN_QUESTIONS && player.questionsCorrect == player.questionsAsked) awards.add(ALL_RIGHT);
        return awards;
    }

    /** @return true if the player's count is above 0 and higher than that of every other player */
    private static boolean leads(Player player, List<Player> players, ToIntFunction<Player> count) {
        int mine = count.applyAsInt(player);
        if (mine == 0) return false;
        for (Player other : players) {
            if (other != player && count.applyAsInt(other) >= mine) return false;
        }
        return true;
    }
}
