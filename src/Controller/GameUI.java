package Controller;

import Model.*;
import java.util.List;

/** What the game flow needs from the view. Every method blocks until the player answers (called from the game thread). */
public interface GameUI {
    boolean askQuestion(Question q);
    /**
     * Asks a question with an optional time limit (bonus). When the time runs out the answer counts as wrong.
     * @param q the question
     * @param seconds the time limit, or 0 for none
     * @return true if the answer was right
     */
    default boolean askQuestion(Question q, int seconds) { return askQuestion(q); }
    void showSurprise(String title, String text);
    Player chooseOpponent(List<Player> opponents);
    int rollForOpponent(Player opponent);
    /** The history file could not be written: returns true to retry. */
    boolean saveFailed(String error);
    /** Automated players can pick the opponent's piece directly; the window returns null so the player clicks it on the board. */
    default Integer choosePieceDirectly(Player opponent, List<Integer> pieces) { return null; }
}
