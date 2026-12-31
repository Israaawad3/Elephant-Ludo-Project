package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * One practice round (bonus: practice mode): up to {@link #LENGTH} questions of one level, asked outside a game,
 * each question at most once, in a random order. The player sees the explanation after each answer and the score
 * at the end. Practice answers are not counted in the question statistics, which describe answers in games.
 * Pure Java, no Swing (MVC – Model).
 */
public final class PracticeSession {
    /** How many questions one round asks (fewer if the level has fewer questions). */
    public static final int LENGTH = 10;

    /** The level of all questions of this round. */
    public final Difficulty level;
    private final List<Question> questions;
    private final List<Question> wrong = new ArrayList<>();
    private int index, correct;

    /**
     * @param all the questions to choose from, for example {@link QuestionBank#all()}; only those of {@code level} are used
     * @param level the level of the round
     * @param rnd the random source (a fixed seed gives the same round, for the tests)
     */
    public PracticeSession(List<Question> all, Difficulty level, Random rnd) {
        this.level = level;
        List<Question> pool = new ArrayList<>();
        for (Question q : all) if (q.level == level) pool.add(q);
        Collections.shuffle(pool, rnd);
        questions = Collections.unmodifiableList(new ArrayList<>(pool.subList(0, Math.min(LENGTH, pool.size()))));
    }

    /** @return how many questions this round has ({@link #LENGTH}, or fewer if the level has fewer questions) */
    public int size() { return questions.size(); }

    /** @return the questions of this round, in the order they are asked (read-only) */
    public List<Question> questions() { return questions; }

    /** @return true when every question was answered (also true at once if the level has no questions) */
    public boolean finished() { return index >= questions.size(); }

    /** @return the question to answer now, or null when the round is finished */
    public Question current() { return finished() ? null : questions.get(index); }

    /** @return the number of the current question, counted from 1 (for "Question 3 of 10") */
    public int number() { return Math.min(index + 1, questions.size()); }

    /**
     * Records the answer to the current question and moves on to the next one.
     * @param right true if the answer was right
     * @throws IllegalStateException if the round is already finished
     */
    public void answer(boolean right) {
        if (finished()) throw new IllegalStateException("The practice round is finished.");
        if (right) correct++; else wrong.add(questions.get(index));
        index++;
    }

    /** @return how many questions were answered so far */
    public int answered() { return index; }

    /** @return how many of the answers were right */
    public int correct() { return correct; }

    /** @return the questions answered wrongly, in the order they were asked (read-only) – to read their explanations again */
    public List<Question> wrong() { return Collections.unmodifiableList(wrong); }

    /** @return the right answers in percent of the answered questions, rounded (0 before the first answer) */
    public int scorePercent() { return index == 0 ? 0 : (int) Math.round(100.0 * correct / index); }

    /** @return the score for the result card, for example "8 of 10 right (80 %)" */
    public String scoreText() { return correct + " of " + index + " right (" + scorePercent() + " %)"; }

    /**
     * @return a short comment on the score: from 80 % "Great …", from 50 % "Good …", below 50 % "Keep practising …"
     */
    public String verdict() {
        int s = scorePercent();
        if (s >= 80) return "Great – you know the " + level.label + " questions well.";
        if (s >= 50) return "Good – read the explanations of the questions you missed.";
        return "Keep practising – read the explanations and try again.";
    }
}
