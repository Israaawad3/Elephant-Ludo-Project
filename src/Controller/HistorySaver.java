package Controller;

import Model.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

/**
 * Observer pattern – Concrete Observer: saves a finished game to the history CSV.
 * <p>
 * It is registered by {@link GameController} when a game starts and reacts only to
 * {@link GameEvent.Type#GAME_OVER}. It appends one row in the course template format
 * (FR-END-03), offers "Try again" if the file cannot be written, and then hands the result to the
 * results screen. A game that is left before the end never sends GAME_OVER, so it is never saved (FR-END-04).
 * After saving it unregisters itself, so the same game can never be saved twice.
 */
final class HistorySaver implements GameObserver {
    private final GameUI ui; private final HistoryRepository history; private final Consumer<GameController.GameResult> onFinish;
    /** false only for a game that was ended without a real winner (kept for {@link GameController.GameResult#real}) */
    boolean real = true;
    private boolean saved;

    /**
     * @param ui asks "Try again?" when writing the file fails
     * @param history the game history, where the result is appended
     * @param onFinish receives the result (ranking, history row, save error) after saving
     */
    HistorySaver(GameUI ui, HistoryRepository history, Consumer<GameController.GameResult> onFinish) {
        this.ui = ui; this.history = history; this.onFinish = onFinish;
    }

    /** Observer pattern – Concrete Observer: called by the Subject (Game) for every event; only GAME_OVER is handled. */
    @Override public void update(GameEvent event) {
        if (event.type != GameEvent.Type.GAME_OVER || saved) return;
        saved = true;
        Game g = event.game;
        g.removeObserver(this);                                                   // unregister: this observer is done
        List<Player> ranked = g.finalRanking();
        String[] places = {"", "", "", ""}; for (int i = 0; i < ranked.size(); i++) places[i] = ranked.get(i).name;
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy;HH:mm:ss"));
        String err = null; HistoryRecord rec = null;
        while (true) {
            try { rec = new HistoryRecord(history.nextGameId(), g.difficulty, ts, places, GameController.formatDuration(g.elapsedMillis())); history.append(rec); err = null; break; }
            catch (Exception e) { err = e.getMessage(); if (!ui.saveFailed(err)) break; }
        }
        if (rec == null) rec = new HistoryRecord(0, g.difficulty, ts, places, GameController.formatDuration(g.elapsedMillis()));
        onFinish.accept(new GameController.GameResult(ranked, rec, real, err));
    }
}
