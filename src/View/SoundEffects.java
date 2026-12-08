package View;

import Model.*;

/**
 * Observer pattern – Concrete Observer that plays a sound for game events: dice, steps, captures, finished pieces,
 * answers, surprises and the end of the game. It is registered by {@link GamePanel} together with the board and
 * unregistered when the game screen is left.
 */
public final class SoundEffects implements GameObserver {
    @Override
    public void update(GameEvent event) {
        switch (event.type) {
            case DICE_ROLLED: Sound.play(Sound.Effect.DICE); break;
            case PIECE_MOVED: Sound.play(Sound.Effect.STEP); break;
            case CAPTURE: Sound.play(Sound.Effect.CAPTURE); break;
            case PIECE_FINISHED: Sound.play(Sound.Effect.FINISH); break;
            case ANSWER_RIGHT: Sound.play(Sound.Effect.RIGHT); break;
            case ANSWER_WRONG: Sound.play(Sound.Effect.WRONG); break;
            case SURPRISE: Sound.play(Sound.Effect.SURPRISE); break;
            case GAME_OVER: Sound.play(Sound.Effect.FANFARE); break;
            default: break;
        }
    }
}
