package Model;

/** A multiple-choice question with four answers. */
public class Question {
    public int id; public Difficulty level; public String topic, text; public String[] options; public int correct;
    /** Why the correct answer is right; shown after the question is answered (may be empty). */
    public String explanation = "";
    /**
     * @param id unique question id
     * @param level the question level (easy, medium or hard)
     * @param topic the course topic, for example "Scrum"
     * @param text the question text
     * @param options the four answers
     * @param correct index (0–3) of the correct answer
     */
    public Question(int id, Difficulty level, String topic, String text, String[] options, int correct) {
        this.id = id; this.level = level; this.topic = topic; this.text = text; this.options = options; this.correct = correct;
    }
    /**
     * @param explanation why the correct answer is right (null or empty when there is none)
     * @see #Question(int, Difficulty, String, String, String[], int)
     */
    public Question(int id, Difficulty level, String topic, String text, String[] options, int correct, String explanation) {
        this(id, level, topic, text, options, correct);
        this.explanation = explanation == null ? "" : explanation.trim();
    }
}
