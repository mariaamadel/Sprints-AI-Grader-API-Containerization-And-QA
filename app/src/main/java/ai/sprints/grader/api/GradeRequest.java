package ai.sprints.grader.api;

import jakarta.validation.constraints.NotBlank;

/** One student submission, matching the fields in student_submissions_mock_data.json. */
public class GradeRequest {

    @NotBlank(message = "is required")
    private String student_id;

    @NotBlank(message = "is required")
    private String assignment_id;

    @NotBlank(message = "is required")
    private String language;

    @NotBlank(message = "is required")
    private String code_snippet;

    public String getStudent_id() { return student_id; }
    public void setStudent_id(String student_id) { this.student_id = student_id; }

    public String getAssignment_id() { return assignment_id; }
    public void setAssignment_id(String assignment_id) { this.assignment_id = assignment_id; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getCode_snippet() { return code_snippet; }
    public void setCode_snippet(String code_snippet) { this.code_snippet = code_snippet; }
}
