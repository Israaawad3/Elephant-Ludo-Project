package Model;

import java.util.ArrayList;
import java.util.List;

/**
 * A key moment of a recorded game (bonus: key moments): a piece that lost its way home, a piece that reached the
 * finish, or a new leader. They are found by comparing every frame of the {@link GameRecording} with the one before.
 */
public final class KeyMoment {
    /** What happened. */
    public enum Type { BACK_TO_CASTLE, FINISH, NEW_LEADER }

    /** The frame of the recording. */
    public final int frame;
    public final Type type;
    /** Index of the player it happened to. */
    public final int player;
    /** One sentence for the player, for example "Habib's piece was captured". */
    public final String text;

    private KeyMoment(int frame, Type type, int player, String text) {
        this.frame = frame;
        this.type = type;
        this.player = player;
        this.text = text;
    }

    /**
     * @param recording the recorded game
     * @param game the game or its copy (for the names of the players and the finish)
     * @return the key moments in the order they happened
     */
    public static List<KeyMoment> of(GameRecording recording, Game game) {
        List<KeyMoment> moments = new ArrayList<>();
        int leader = recording.leader(0);
        for (int f = 1; f < recording.size(); f++) {
            GameRecording.Frame now = recording.frame(f);
            for (int p = 0; p < game.players.size(); p++) {
                String name = game.players.get(p).name;
                int home = 0;
                boolean arrived = false;
                for (int k = 0; k < 4; k++) {
                    int from = recording.frame(f - 1).position(p, k), to = now.position(p, k);
                    if (from >= 0 && to < 0)
                        moments.add(new KeyMoment(f, Type.BACK_TO_CASTLE, p, name + (now.message.contains("Capture!") ? "'s piece was captured" : "'s piece went back to the castle")));
                    if (to == game.finish()) home++;
                    if (to == game.finish() && from != to) arrived = true;
                }
                if (arrived) moments.add(new KeyMoment(f, Type.FINISH, p, home == 4 ? name + " brought all four pieces home" : name + " brought piece " + home + " of 4 home"));
            }
            int first = recording.leader(f);
            if (first >= 0 && first != leader) {
                if (leader >= 0) moments.add(new KeyMoment(f, Type.NEW_LEADER, first, game.players.get(first).name + " took the lead"));
                leader = first;
            }
        }
        return moments;
    }

    /**
     * @param moments the key moments of a game, in order
     * @param frame the frame shown now
     * @return the first key moment after it, or null if there is none
     */
    public static KeyMoment next(List<KeyMoment> moments, int frame) {
        for (KeyMoment m : moments) if (m.frame > frame) return m;
        return null;
    }
}
