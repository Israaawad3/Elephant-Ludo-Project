package Model;

import java.util.ArrayList;
import java.util.List;

/**
 * Game recording (bonus: game replay and race chart): remembers every step of a game, so it can be watched again.
 * <p>
 * Observer pattern – Concrete Observer: it registers with the {@link Game} (the Subject) and adds a {@link Frame}
 * when a piece moves or a new message is shown. It never changes the game, and it unregisters when the game is over.
 * A continued saved game is recorded from the moment it was continued.
 */
public final class GameRecording implements GameObserver {
    /** Hints for the player who is acting now; they make no sense in a replay. */
    private static final String[] HINTS = {" Press \"Roll dice\".", " Select a pulsing piece to move it (or press its number).", " Bot is choosing a piece…"};

    /** The game at one moment. */
    public static final class Frame {
        private final int[][] pieces;
        /** Index of the player whose turn it was. */
        public final int turn;
        /** What happened, as shown during the game. */
        public final String message;
        /** True if something was announced (a roll, a capture, an answer …), false for one step of a moving piece. */
        public final boolean moment;

        Frame(int[][] pieces, int turn, String message, boolean moment) {
            this.pieces = pieces;
            this.turn = turn;
            this.message = message;
            this.moment = moment;
        }

        /** @return the position of piece {@code k} (0–3) of a player: −1 = castle, as in {@link Player#pieces} */
        public int position(int player, int k) {
            return pieces[player][k];
        }
    }

    private final Game game;
    private final String start;
    private final List<Frame> frames = new ArrayList<>();

    /**
     * Starts recording a game.
     *
     * @param game the game, before its next roll
     */
    public GameRecording(Game game) {
        this.game = game;
        this.start = GameSnapshot.write(game, Game.Phase.ROLL);
        add(true);
        game.addObserver(this); // Observer pattern: register with the Subject
    }

    /** Observer pattern – Concrete Observer: called on the game-flow thread, so the positions belong together. */
    @Override
    public void update(GameEvent event) {
        if (event.type == GameEvent.Type.PIECE_MOVED) add(false);
        else if (event.type == GameEvent.Type.MESSAGE) add(true);
        else if (event.type == GameEvent.Type.GAME_OVER) {
            add(true);
            game.removeObserver(this); // Observer pattern: unregister, the game is over
        }
    }

    private synchronized void add(boolean moment) {
        int[][] pieces = new int[game.players.size()][];
        for (int i = 0; i < pieces.length; i++) pieces[i] = game.players.get(i).pieces.clone();
        String message = moment || frames.isEmpty() ? withoutHints(game.message()) : last().message;
        if (!frames.isEmpty() && message.equals(last().message) && java.util.Arrays.deepEquals(pieces, last().pieces)) return;   // nothing new
        frames.add(new Frame(pieces, game.turn, message, moment));
    }

    private Frame last() {
        return frames.get(frames.size() - 1);
    }

    private static String withoutHints(String message) {
        for (String hint : HINTS) message = message.replace(hint, "");
        return message;
    }

    /** @return the number of frames (at least 1: the start) */
    public synchronized int size() {
        return frames.size();
    }

    /** @return the frame at {@code index}; an index outside the recording gives the first or the last frame */
    public synchronized Frame frame(int index) {
        return frames.get(Math.max(0, Math.min(frames.size() - 1, index)));
    }

    /** @return the index of the next announced moment after {@code index}, or the last frame */
    public synchronized int nextMoment(int index) {
        for (int i = index + 1; i < frames.size(); i++) if (frames.get(i).moment) return i;
        return frames.size() - 1;
    }

    /** @return the index of the announced moment before {@code index}, or the first frame */
    public synchronized int previousMoment(int index) {
        for (int i = Math.min(index, frames.size()) - 1; i > 0; i--) if (frames.get(i).moment) return i;
        return 0;
    }

    /**
     * @return a separate copy of the game as it was at the start, with the same board, for showing the replay; the
     *     recorded game itself is never touched
     */
    public Game copyOfGame() {
        Game copy = GameSnapshot.read(start).game;
        copy.phase = Game.Phase.BUSY; // no piece can be clicked
        return copy;
    }

    /**
     * Puts the pieces and the turn of one frame on a copy of the game.
     *
     * @param copy a game made by {@link #copyOfGame}
     * @param index the frame
     */
    public void show(Game copy, int index) {
        Frame f = frame(index);
        for (int i = 0; i < f.pieces.length; i++) System.arraycopy(f.pieces[i], 0, copy.players.get(i).pieces, 0, 4);
        copy.turn = f.turn;
    }

    /**
     * How far a player is on the way to bringing all four pieces home.
     *
     * @param index the frame
     * @param player index of the player in {@link Game#players}
     * @return 0 (all pieces in the castle or on the start square) to 100 (all pieces at the finish)
     */
    public double percent(int index, int player) {
        int sum = 0;
        for (int position : frame(index).pieces[player]) sum += Math.max(0, position);
        return 100.0 * sum / (4 * game.finish());
    }

    /** @return the index of the player who is ahead at a frame, or −1 if two or more share the first place */
    public int leader(int index) {
        int leader = -1;
        double best = -1;
        for (int p = 0; p < game.players.size(); p++) {
            double percent = percent(index, p);
            if (percent > best) {
                best = percent;
                leader = p;
            } else if (percent == best) leader = -1;
        }
        return leader;
    }

    /** @return how often another player took the lead; the first leader and a short tie do not count */
    public synchronized int leadChanges() {
        int changes = 0, before = -1;
        for (int i = 0; i < frames.size(); i++) {
            int now = leader(i);
            if (now < 0) continue;
            if (before >= 0 && now != before) changes++;
            before = now;
        }
        return changes;
    }
}
