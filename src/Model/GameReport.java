package Model;

import java.util.List;

/**
 * Game report (bonus): a finished game as one web page – ranking, race chart, key moments and questions. The page
 * needs no other files, so it can be sent or printed. Names and questions are escaped, so they are always shown as text.
 */
public final class GameReport {
    private static final String STYLE = "body{font-family:Arial,sans-serif;background:#f6e9d1;color:#291327;max-width:820px;margin:24px auto;padding:0 16px}"
            + "table{border-collapse:collapse;width:100%}td,th{border-bottom:1px solid #b49ca9;padding:6px 8px;text-align:left}img{width:100%}li{margin:4px 0}";

    private GameReport() {}

    /**
     * @param game the finished game
     * @param recording its recording
     * @param questions the questions that were asked
     * @param chartPng the race chart as a Base64 PNG picture, or an empty text for a report without it
     * @return the report as HTML
     */
    public static String html(Game game, GameRecording recording, List<Question> questions, String chartPng) {
        StringBuilder b = new StringBuilder("<!DOCTYPE html>\n<html lang=\"en\"><head><meta charset=\"utf-8\"><title>Ludo game report</title><style>" + STYLE + "</style></head><body>\n");
        b.append("<h1>Ludo game report</h1>\n<p>Level: ").append(game.difficulty.label).append("</p>\n");
        ranking(b, game);
        if (!chartPng.isEmpty()) b.append("<h2>The race</h2>\n<img alt=\"How far every player was during the game\" src=\"data:image/png;base64,").append(chartPng).append("\">\n");
        moments(b, KeyMoment.of(recording, game));
        questions(b, questions);
        return b.append("</body></html>\n").toString();
    }

    private static void ranking(StringBuilder b, Game game) {
        b.append("<h2>Ranking</h2>\n<table><tr><th>Place</th><th>Player</th><th>Right answers</th><th>Captures</th><th>Awards</th></tr>\n");
        List<Player> ranking = game.finalRanking();
        for (int i = 0; i < ranking.size(); i++) {
            Player p = ranking.get(i);
            b.append("<tr><td>").append(i + 1).append("</td><td>").append(escape(p.name)).append("</td><td>").append(p.questionsCorrect).append(" of ").append(p.questionsAsked)
                    .append("</td><td>").append(p.capturesMade).append("</td><td>").append(String.join(", ", GameHighlights.of(p, ranking))).append("</td></tr>\n");
        }
        b.append("</table>\n");
    }

    private static void moments(StringBuilder b, List<KeyMoment> moments) {
        if (moments.isEmpty()) return;
        b.append("<h2>Key moments</h2>\n<ol>\n");
        for (KeyMoment m : moments) b.append("<li>").append(escape(m.text)).append("</li>\n");
        b.append("</ol>\n");
    }

    private static void questions(StringBuilder b, List<Question> questions) {
        if (questions.isEmpty()) return;
        b.append("<h2>Questions</h2>\n<ol>\n");
        for (Question q : questions) {
            b.append("<li><b>").append(escape(q.text)).append("</b><br>Correct answer: ").append(escape(q.options[q.correct]));
            if (!q.explanation.isEmpty()) b.append("<br>Why: ").append(escape(q.explanation));
            b.append("</li>\n");
        }
        b.append("</ol>\n");
    }

    /** @return the text with the special characters of HTML replaced */
    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
