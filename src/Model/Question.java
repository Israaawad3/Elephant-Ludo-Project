package Model;

/** A multiple-choice question with four answers. */
public class Question {
    public int id; public Difficulty level; public String topic, text; public String[] options; public int correct;
    public Question(int id, Difficulty level, String topic, String text, String[] options, int correct) {
        this.id = id; this.level = level; this.topic = topic; this.text = text; this.options = options; this.correct = correct;
    }
}
