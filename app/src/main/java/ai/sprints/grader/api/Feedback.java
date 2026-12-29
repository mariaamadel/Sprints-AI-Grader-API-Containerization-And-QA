package ai.sprints.grader.api;

import java.util.List;

/** Nested feedback object returned inside a successful grading response. */
public class Feedback {
    private final String summary;
    private final List<String> strengths;
    private final List<String> improvements;
    private final String language;
    private final List<Check> checks;

    public Feedback(String summary, List<String> strengths, List<String> improvements,
                    String language, List<Check> checks) {
        this.summary = summary;
        this.strengths = strengths;
        this.improvements = improvements;
        this.language = language;
        this.checks = checks;
    }

    public String getSummary() { return summary; }
    public List<String> getStrengths() { return strengths; }
    public List<String> getImprovements() { return improvements; }
    public String getLanguage() { return language; }
    public List<Check> getChecks() { return checks; }
}
