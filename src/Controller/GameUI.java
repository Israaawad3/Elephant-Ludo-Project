package Controller;

import Model.*;
import java.util.List;

/** What the game flow needs from the view. Every method blocks until the player answers (called from the game thread). */
public interface GameUI {
    boolean askQuestion(Question q);
    void showSurprise(String title, String text);
    Player chooseOpponent(List<Player> opponents);
    int rollForOpponent(Player opponent);
    /** The history file could not be written: returns true to retry. */
    boolean saveFailed(String error);
    /** Automated players can pick the opponent's piece directly; the window returns null so the player clicks it on the board. */
    default Integer choosePieceDirectly(Player opponent, List<Integer> pieces) { return null; }
}
