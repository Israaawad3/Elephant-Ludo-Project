package Model;

import java.util.Random;

/** Surprise square outcomes with their probabilities (FR-SUR-01). */
public enum Surprise {
    FINISH(10, "Move to finish", "The piece moves directly into the finish."),
    OPPONENT(10, "Move an opponent back", "Choose an opponent and roll the regular die: one of their pieces moves back half the result, rounded up."),
    CASTLE(10, "Back to castle", "The piece returns to its castle."),
    BACK3(30, "Back 3 steps", "The piece moves back 3 steps (it stops at its own start square)."),
    LOSE(30, "Lose next turn", null),
    ULTRA(10, "Extra UltraBoost roll", "You get an immediate extra roll with the regular and UltraBoost dice.");

    public final int percent; public final String title; private final String text;
    Surprise(int p, String t, String x) { percent = p; title = t; text = x; }
    /**
     * @param playerName the player who landed on the surprise square
     * @return the explanation shown to the players
     */
    public String text(String playerName) { return this == LOSE ? playerName + " will skip the next turn." : text; }

    /**
     * Draws one outcome with the probabilities of FR-SUR-01 (10/10/10/30/30/10 %).
     * @param rnd the random generator
     * @return the outcome
     */
    public static Surprise draw(Random rnd) {
        int r = rnd.nextInt(100);
        for (Surprise s : values()) { if ((r -= s.percent) < 0) return s; }
        return BACK3;
    }
}
