package Model;

import java.util.ArrayList;
import java.util.List;

/**
 * Winner certificate (bonus): the texts of the certificate of a finished game, made from the winner and the
 * game's history record. The View draws them; nothing is saved here.
 */
public final class Certificate {
    private final Player winner;
    private final HistoryRecord game;

    /**
     * @param winner the player in first place
     * @param game   the history record of the finished game
     */
    public Certificate(Player winner, HistoryRecord game) {
        this.winner = winner;
        this.game = game;
    }

    /** @return the winner's name */
    public String name() {
        return winner.name;
    }

    /** @return what the winner did, for example "won a Medium game against Habib, Israa and Samar" */
    public String achievement() {
        String level = game.difficulty.label;
        String article = level.startsWith("E") ? "an " : "a ";
        return "won " + article + level + " game against " + opponents();
    }

    /** @return the other players in finishing order: "Habib", "Habib and Israa" or "Habib, Israa and Samar" */
    String opponents() {
        List<String> names = new ArrayList<>();
        for (int i = 1; i < game.places.length; i++) {
            String s = game.places[i];
            if (s != null && !s.isBlank()) names.add(s);
        }
        int last = names.size() - 1;
        return last < 1 ? String.join("", names) : String.join(", ", names.subList(0, last)) + " and " + names.get(last);
    }

    /** @return the winner's right answers and captures, for example "3 of 4 questions right · 2 captures"; empty if there were none */
    public String facts() {
        List<String> facts = new ArrayList<>();
        if (winner.questionsAsked > 0) {
            facts.add(winner.questionsCorrect + " of " + winner.questionsAsked + (winner.questionsAsked == 1 ? " question" : " questions") + " right");
        }
        if (winner.capturesMade > 0) facts.add(winner.capturesMade + (winner.capturesMade == 1 ? " capture" : " captures"));
        return String.join(" · ", facts);
    }

    /** @return the game number, the date and the length, for example "Game 7 · 31/12/2026 · 00:12:30" */
    public String details() {
        return "Game " + game.gameId + " · " + game.timestamp.split(";")[0] + " · " + game.duration;
    }

    /** @return the suggested file name; everything except letters, digits, - and _ in the player's name becomes _ */
    public String fileName() {
        return "certificate_" + winner.name.replaceAll("[^\\p{L}\\p{M}\\p{N}_-]+", "_") + "_game" + game.gameId + ".png";
    }
}
