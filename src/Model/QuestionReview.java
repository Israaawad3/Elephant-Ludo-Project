package Model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Question review (bonus): the questions that were asked in a game, found by the question ids that the game already
 * remembers ({@link Game#usedQuestions}) so that no question repeats. A continued saved game remembers them too.
 * If a level ran out of questions and started again, only the questions since then are known.
 */
public final class QuestionReview {
    private QuestionReview() {}

    /**
     * @param bank the questions of the question bank
     * @param used the ids of the asked questions of each level
     * @return the asked questions, easy ones first, then by id; a question that was deleted meanwhile is left out
     */
    public static List<Question> of(List<Question> bank, Map<Difficulty, Set<Integer>> used) {
        List<Question> asked = new ArrayList<>();
        for (Question q : bank) {
            Set<Integer> ids = used.get(q.level);
            if (ids != null && ids.contains(q.id)) asked.add(q);
        }
        asked.sort(Comparator.<Question, Difficulty>comparing(q -> q.level).thenComparing(q -> q.id));
        return asked;
    }
}
