package ai.sprints.grader.api;

/** One scored rule inside the nested feedback block. */
public class Check {
    private final String id;
    private final String description;
    private final int pointsPossible;
    private final boolean passed;
    private final int pointsAwarded;

    public Check(String id, String description, int pointsPossible, boolean passed) {
        this.id = id;
        this.description = description;
        this.pointsPossible = pointsPossible;
        this.passed = passed;
        this.pointsAwarded = passed ? pointsPossible : 0;
    }

    public String getId() { return id; }
    public String getDescription() { return description; }
    public int getPoints_possible() { return pointsPossible; }
    public boolean isPassed() { return passed; }
    public int getPoints_awarded() { return pointsAwarded; }
}
