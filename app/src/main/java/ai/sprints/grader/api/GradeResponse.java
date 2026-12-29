package ai.sprints.grader.api;

import java.time.Instant;

/** Successful grading response: score plus the nested feedback object. */
public class GradeResponse {
    private final String student_id;
    private final String assignment_id;
    private final int score;
    private final int max_score;
    private final boolean passed;
    private final String engine;
    private final Feedback feedback;
    private final Instant graded_at;

    public GradeResponse(String studentId, String assignmentId, int score, int maxScore,
                         boolean passed, String engine, Feedback feedback) {
        this.student_id = studentId;
        this.assignment_id = assignmentId;
        this.score = score;
        this.max_score = maxScore;
        this.passed = passed;
        this.engine = engine;
        this.feedback = feedback;
        this.graded_at = Instant.now();
    }

    public String getStudent_id() { return student_id; }
    public String getAssignment_id() { return assignment_id; }
    public int getScore() { return score; }
    public int getMax_score() { return max_score; }
    public boolean isPassed() { return passed; }
    public String getEngine() { return engine; }
    public Feedback getFeedback() { return feedback; }
    public Instant getGraded_at() { return graded_at; }
}
