package ai.sprints.grader;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

/**
 * BDD-style suite over the grader API.
 *
 * Pseudocode, written before the assertions:
 *   for each case:
 *     build the request (base URI from GRADER_BASE_URL, bearer token, JSON body)
 *     when() the request is posted
 *     then() assert status, content type, response time and the body fields
 *
 * Cases:
 *   1. GET /health                     -> 200, status UP, under 800ms
 *   2. POST /api/v1/grade (valid)      -> 200, score 0..100, nested feedback.summary present
 *   3. POST /api/v1/grade (incomplete) -> 400, error VALIDATION_ERROR, missing fields named
 *   4. POST /api/v1/grade (no token)   -> 401, error UNAUTHORIZED
 */
class GradeApiBddTest {

    private static final String TOKEN =
            "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJzcHJpbnRzLXFhIiwicm9sZSI6InFhIn0.mock-signature";

    private static final String VALID_BODY = """
            {
              "student_id": "SPR-10001",
              "assignment_id": "ASG-HW-01",
              "language": "java",
              "code_snippet": "public class Main {\\n  // entry point\\n  public static void main(String[] a) {\\n    for (int i = 0; i < 3; i++) { System.out.println(i); }\\n  }\\n}"
            }
            """;

    @BeforeAll
    static void setUp() {
        RestAssured.baseURI = System.getenv().getOrDefault("GRADER_BASE_URL", "http://localhost:8080");
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    @Test
    void healthReportsUp() {
        given()
                .when().get("/health")
                .then().statusCode(200)
                .body("status", equalTo("UP"))
                .time(lessThan(800L));
    }

    @Test
    void validSubmissionReturnsScoreAndNestedFeedback() {
        given()
                .header("Authorization", "Bearer " + TOKEN)
                .contentType(ContentType.JSON)
                .body(VALID_BODY)
                .when().post("/api/v1/grade")
                .then().statusCode(200)
                .body("score", allOf(greaterThanOrEqualTo(0), lessThanOrEqualTo(100)))
                .body("max_score", equalTo(100))
                .body("feedback", notNullValue())
                .body("feedback.summary", not(emptyString()))
                .body("feedback.checks", hasSize(7))
                .time(lessThan(800L));
    }

    @Test
    void missingFieldsReturnBadRequest() {
        given()
                .header("Authorization", "Bearer " + TOKEN)
                .contentType(ContentType.JSON)
                .body("{\"student_id\":\"SPR-10001\"}")
                .when().post("/api/v1/grade")
                .then().statusCode(400)
                .body("error", equalTo("VALIDATION_ERROR"))
                .body("details.field", hasItems("assignment_id", "language", "code_snippet"));
    }

    @Test
    void missingTokenReturnsUnauthorized() {
        given()
                .contentType(ContentType.JSON)
                .body(VALID_BODY)
                .when().post("/api/v1/grade")
                .then().statusCode(401)
                .body("error", equalTo("UNAUTHORIZED"));
    }
}
