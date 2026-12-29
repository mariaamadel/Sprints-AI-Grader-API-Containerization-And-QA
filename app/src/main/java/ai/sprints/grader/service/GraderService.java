package ai.sprints.grader.service;

import ai.sprints.grader.api.Check;
import ai.sprints.grader.api.Feedback;
import ai.sprints.grader.api.GradeRequest;
import ai.sprints.grader.api.GradeResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Rule-based grading engine used by the API.
 *
 * The client's production engine is an AI model that is not part of this handover. This
 * service implements the same request and response contract with a deterministic rule set
 * so that the transport, validation and response shape can be exercised and tested. Every
 * response carries engine = "rule-based-stand-in" so no consumer can mistake it for the
 * model's output.
 */
@Service
public class GraderService {

    public static final int MAX_SCORE = 100;
    public static final int PASS_MARK = 60;
    public static final String ENGINE = "rule-based-stand-in";

    private static final Pattern STRUCTURE = Pattern.compile("class\\s+\\w+|def\\s+\\w+\\s*\\(|function\\s+\\w+\\s*\\(|=>");
    private static final Pattern OUTPUT = Pattern.compile("system\\.out\\.print|console\\.log|print\\s*\\(|cout\\s*<<",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CONTROL = Pattern.compile("\\bfor\\s*\\(|\\bwhile\\s*\\(|\\bif\\s*\\(|\\bfor\\s+\\w+\\s+in\\b|\\bif\\s+.*:");
    private static final Pattern COMMENT = Pattern.compile("//|#\\s|/\\*");
    private static final Pattern ERROR = Pattern.compile("try\\s*\\{|catch\\s*\\(|except\\s|throw\\s");
    private static final Pattern CALLABLE = Pattern.compile("def\\s+\\w+\\s*\\(|function\\s+\\w+\\s*\\(|(public|private|static)\\s+[\\w<>\\[\\]]+\\s+\\w+\\s*\\(");

    public GradeResponse grade(GradeRequest request) {
        String code = request.getCode_snippet() == null ? "" : request.getCode_snippet();

        List<Check> checks = new ArrayList<>();
        checks.add(new Check("structure", "Defines a class or a function", 20, STRUCTURE.matcher(code).find()));
        checks.add(new Check("output", "Produces output", 20, OUTPUT.matcher(code).find()));
        checks.add(new Check("control_flow", "Uses a loop or a conditional", 15, CONTROL.matcher(code).find()));
        checks.add(new Check("comments", "Contains at least one comment", 10, COMMENT.matcher(code).find()));
        checks.add(new Check("substance", "Body is at least 80 characters", 15, code.trim().length() >= 80));
        checks.add(new Check("error_handling", "Handles an error path", 10, ERROR.matcher(code).find()));
        checks.add(new Check("decomposition", "Has a named method or function beyond the entry point", 10,
                countMatches(CALLABLE, code) > 1));

        int score = checks.stream().mapToInt(Check::getPoints_awarded).sum();
        List<String> strengths = new ArrayList<>();
        List<String> improvements = new ArrayList<>();
        for (Check c : checks) {
            (c.isPassed() ? strengths : improvements).add(c.getDescription());
        }
        String summary = score >= PASS_MARK
                ? "Submission meets the pass mark with " + score + " of " + MAX_SCORE + "."
                : "Submission scores " + score + " of " + MAX_SCORE + ", below the pass mark of " + PASS_MARK + ".";

        Feedback feedback = new Feedback(summary, strengths, improvements, request.getLanguage(), checks);
        return new GradeResponse(request.getStudent_id(), request.getAssignment_id(),
                score, MAX_SCORE, score >= PASS_MARK, ENGINE, feedback);
    }

    private int countMatches(Pattern pattern, String text) {
        var matcher = pattern.matcher(text);
        int count = 0;
        while (matcher.find()) count++;
        return count;
    }
}
