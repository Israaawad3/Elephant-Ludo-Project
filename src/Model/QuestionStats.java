package Model;

/**
 * How players answered one question (bonus: question statistics for the administrator).
 * Counts only the answers of human players in a game; bots answer at random and are not counted.
 * The counts are kept in the database (table {@code QuestionStats} of {@code data/questions.accdb}). Pure Java, no Swing (MVC – Model).
 * <p>
 * An object never changes: {@link #withAnswer(boolean)} returns a new object with one more answer.
 */
public final class QuestionStats {
    /** The id of the question ({@link Question#id}). */
    public final int questionId;
    /** How many times the question was answered. */
    public final int asked;
    /** How many of these answers were right. */
    public final int correct;

    /**
     * @param questionId the id of the question
     * @param asked how many times it was answered (0 or more)
     * @param correct how many answers were right (0 to {@code asked})
     * @throws IllegalArgumentException if a count is negative or {@code correct} is larger than {@code asked}
     */
    public QuestionStats(int questionId, int asked, int correct) {
        if (asked < 0 || correct < 0 || correct > asked) throw new IllegalArgumentException("Wrong counts: " + correct + " right of " + asked + " answers.");
        this.questionId = questionId; this.asked = asked; this.correct = correct;
    }

    /** @return the statistics of a question that was never answered */
    public static QuestionStats none(int questionId) { return new QuestionStats(questionId, 0, 0); }

    /**
     * @param right true if the new answer was right
     * @return a new object with this answer added
     */
    public QuestionStats withAnswer(boolean right) { return new QuestionStats(questionId, asked + 1, correct + (right ? 1 : 0)); }

    /** @return true if the question was answered at least once */
    public boolean hasAnswers() { return asked > 0; }

    /** @return the right answers in percent of all answers, rounded to a whole number (0 when there are no answers) */
    public int ratePercent() { return asked == 0 ? 0 : (int) Math.round(100.0 * correct / asked); }

    /** @return the text for the question bank table, for example "60 % (12/20)", or "–" when there are no answers */
    public String text() { return asked == 0 ? "–" : ratePercent() + " % (" + correct + "/" + asked + ")"; }

    // ---- level warning: does the question fit its level? ----

    /** A question gets a warning only after this many answers, so that a few guesses do not decide. */
    public static final int MIN_ANSWERS = 10;

    /** What the answers say about the level of a question. */
    public enum Warning {
        /** No warning: too few answers, or the rate fits the level. */
        NONE(""),
        /** Fewer players answer it right than its level expects. */
        TOO_HARD("Too hard?"),
        /** More players answer it right than its level expects. */
        TOO_EASY("Too easy?");
        /** The short text for the question bank table (empty for {@link #NONE}). */
        public final String label;
        Warning(String label) { this.label = label; }
    }

    /**
     * Below this rate (in %) a question is too hard for its level: Easy 40, Medium 25 (a random guess of
     * four answers is right 25 % of the time), Hard 0 (a hard question may be hard).
     * @param level the level of the question
     * @return the lowest rate that fits the level
     */
    public static int tooHardBelow(Difficulty level) { return level == Difficulty.EASY ? 40 : level == Difficulty.MEDIUM ? 25 : 0; }

    /**
     * From this rate (in %) on a question is too easy for its level: Easy never (101), Medium 90, Hard 80.
     * @param level the level of the question
     * @return the rate from which the question is too easy for the level
     */
    public static int tooEasyFrom(Difficulty level) { return level == Difficulty.EASY ? 101 : level == Difficulty.MEDIUM ? 90 : 80; }

    /**
     * Compares the rounded rate ({@link #ratePercent()}, the number the administrator sees) with the limits of the level.
     * @param level the level of the question
     * @return the warning, or {@link Warning#NONE} with fewer than {@link #MIN_ANSWERS} answers
     */
    public Warning warning(Difficulty level) {
        if (asked < MIN_ANSWERS) return Warning.NONE;
        int rate = ratePercent();
        if (rate < tooHardBelow(level)) return Warning.TOO_HARD;
        if (rate >= tooEasyFrom(level)) return Warning.TOO_EASY;
        return Warning.NONE;
    }

    /**
     * @param level the level of the question
     * @return the explanation of the warning for the tooltip, or "" when there is no warning
     */
    public String warningText(Difficulty level) {
        switch (warning(level)) {
            case TOO_HARD: return "Only " + ratePercent() + " % of " + asked + " answers were right – maybe too hard for " + level.label + ". Check the question and the correct answer, or choose a harder level.";
            case TOO_EASY: return ratePercent() + " % of " + asked + " answers were right – maybe too easy for " + level.label + ". Consider an easier level.";
            default: return "";
        }
    }
}
