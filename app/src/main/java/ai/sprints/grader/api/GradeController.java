package ai.sprints.grader.api;

import ai.sprints.grader.service.GraderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class GradeController {

    private final GraderService graderService;

    public GradeController(GraderService graderService) {
        this.graderService = graderService;
    }

    @PostMapping("/grade")
    public ResponseEntity<GradeResponse> grade(@Valid @RequestBody GradeRequest request) {
        return ResponseEntity.ok(graderService.grade(request));
    }

    /** Turns bean validation failures into the 400 body the test suite asserts on. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> onValidation(MethodArgumentNotValidException ex) {
        List<Map<String, String>> details = new ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> {
            Map<String, String> detail = new LinkedHashMap<>();
            detail.put("field", error.getField());
            detail.put("issue", error.getDefaultMessage());
            details.add(detail);
        });
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "VALIDATION_ERROR");
        body.put("message", "One or more required fields are missing or invalid");
        body.put("details", details);
        return ResponseEntity.badRequest().body(body);
    }
}
