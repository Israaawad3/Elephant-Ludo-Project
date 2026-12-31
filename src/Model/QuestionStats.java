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
}
