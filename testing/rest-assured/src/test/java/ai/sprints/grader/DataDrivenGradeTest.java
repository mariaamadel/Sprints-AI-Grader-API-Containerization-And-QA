package ai.sprints.grader;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Data-driven suite over the 50 starter submissions.
 *
 * Pseudocode:
 *   load student_submissions_mock_data.json
 *   start a timer
 *   for each submission:
 *     post it to /api/v1/grade with a bearer token
 *     assert 200
 *     assert the body parses and contains score, max_score and feedback.summary
 *     assert score is inside 0..100
 *   assert the whole run finished in under 3 minutes
 */
class DataDrivenGradeTest {

    private static final String TOKEN =
            "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJzcHJpbnRzLXFhIiwicm9sZSI6InFhIn0.mock-signature";

    @BeforeAll
    static void setUp() {
        RestAssured.baseURI = System.getenv().getOrDefault("GRADER_BASE_URL", "http://localhost:8080");
    }

    @Test
    void gradesAllFiftySubmissionsStructurally() throws Exception {
        File data = new File("student_submissions_mock_data.json");
        assertTrue(data.exists(), "student_submissions_mock_data.json must sit next to pom.xml");

        ObjectMapper mapper = new ObjectMapper();
        List<Map<String, Object>> submissions = mapper.readValue(data, new TypeReference<>() {});

        long start = System.currentTimeMillis();
        for (Map<String, Object> submission : submissions) {
            var response = given()
                    .header("Authorization", "Bearer " + TOKEN)
                    .contentType(ContentType.JSON)
                    .body(submission)
                    .when().post("/api/v1/grade")
                    .then().statusCode(200)
                    .extract().response();

            int score = response.jsonPath().getInt("score");
            String summary = response.jsonPath().getString("feedback.summary");

            assertTrue(score >= 0 && score <= 100,
                    "score out of range for " + submission.get("student_id") + ": " + score);
            assertNotNull(summary, "feedback.summary missing for " + submission.get("student_id"));
            assertFalse(summary.isBlank(), "feedback.summary blank for " + submission.get("student_id"));
        }
        long elapsed = System.currentTimeMillis() - start;

        assertEquals(50, submissions.size(), "the starter dataset should hold 50 submissions");
        assertTrue(elapsed < Duration.ofMinutes(3).toMillis(),
                "suite took " + elapsed + "ms, over the 3 minute bar");
    }
}
