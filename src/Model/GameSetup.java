package Model;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The choices made before a game starts, and the rules they must satisfy (FR-SET-01…05):
 * 2–4 players, each with a name of 1–15 characters that has no commas and is unique
 * (ignoring case), each with a different animal, and at least one human player.
 * <p>
 * Only the first {@link #count} entries of {@link #names} and {@link #animals} are in use;
 * the others keep their values so that nothing is lost if the player count is raised again.
 */
public class GameSetup {
    public static final int MIN_PLAYERS = 2;
    public static final int MAX_PLAYERS = 4;
    public static final int MAX_NAME_LENGTH = 15;

    /** Number of players taking part. */
    public int count = MAX_PLAYERS;
    /** Difficulty of the game. */
    public Difficulty difficulty = Difficulty.MEDIUM;
    /** Player names exactly as typed. */
    public final String[] names = {"", "", "", ""};
    /** Animal of each player. */
    public final Animal[] animals = {Animal.CAT, Animal.BIRD, Animal.RABBIT, Animal.FROG};
    /** Whether each player slot is computer-controlled (bot). At least one must be false. */
    public final boolean[] bots = new boolean[MAX_PLAYERS];
    /** Turn timer choices in seconds (0 = off) and the chosen one: a human player who does not act in time is played for. */
    public static final int[] TURN_TIMER_OPTIONS = {0, 15, 30, 60};
    public int turnSeconds = 0;
    /** Question timer choices in seconds (0 = off, the default rule) and the chosen one: a question not answered in time counts as wrong. */
    public static final int[] QUESTION_TIMER_OPTIONS = {0, 30, 60};
    public int questionSeconds = 0;
    /** AI difficulty for each bot slot: 0 = Easy, 1 = Medium (default), 2 = Hard. Unused for human slots. */
    public final int[] botLevels = {1, 1, 1, 1};

    /**
     * Checks the name of one player. A duplicate is reported on the later of the two players.
     *
     * @param i index of the player
     * @return the message to show the user, or an empty string if the name is valid
     */
    public String nameError(int i) {
        String name = nameAt(i);
        String trimmed = name.trim();
        if (trimmed.isEmpty()) return "Enter a name (1–" + MAX_NAME_LENGTH + " characters).";
        if (name.length() > MAX_NAME_LENGTH) return "Maximum " + MAX_NAME_LENGTH + " characters.";
        if (name.contains(",")) return "Commas are not allowed.";
        for (int j = 0; j < i; j++) {
            if (nameAt(j).trim().equalsIgnoreCase(trimmed)) return "This name is already used.";
        }
        return "";
    }

    /**
     * Checks the animal (color) of one player (FR-SET-04). A duplicate is reported on the later of
     * the two players, for example when the player count is raised and a new player still has the
     * default animal that an earlier player has already chosen.
     *
     * @param i index of the player
     * @return the message to show the user, or an empty string if the animal is valid
     */
    public String animalError(int i) {
        if (animals[i] == null) return "Choose an animal.";
        for (int j = 0; j < i; j++) {
            if (animals[j] == animals[i]) return "Player " + (j + 1) + " has this animal – choose another.";
        }
        return "";
    }

    /** @return true if two players in the game have the same animal */
    public boolean hasDuplicateAnimal() {
        Set<Animal> used = EnumSet.noneOf(Animal.class);
        for (int i = 0; i < count; i++) {
            if (animals[i] != null && !used.add(animals[i])) return true;
        }
        return false;
    }

    /** @return true if a game can be started with the current choices (at least one human player required) */
    public boolean valid() {
        if (count < MIN_PLAYERS || count > MAX_PLAYERS || difficulty == null) return false;
        int humans = 0;
        for (int i = 0; i < count; i++) {
            if (!nameError(i).isEmpty() || !animalError(i).isEmpty()) return false;
            if (!bots[i]) humans++;
        }
        return humans >= 1;
    }

    /**
     * Creates the players of the game, with surrounding spaces removed from their names.
     *
     * @return one player per participant, in setup order
     * @throws IllegalStateException if {@link #valid()} is false
     */
    public List<Player> players() {
        if (!valid()) throw new IllegalStateException("The game setup is not valid.");
        List<Player> players = new ArrayList<>();
        for (int i = 0; i < count; i++) players.add(new Player(names[i].trim(), animals[i], bots[i], bots[i] ? botLevels[i] : 0));
        return players;
    }

    private String nameAt(int i) {
        return names[i] == null ? "" : names[i];
    }
}
