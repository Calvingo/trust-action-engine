package com.trustactionengine.api;

import com.trustactionengine.domain.ParseResult;
import com.trustactionengine.parser.ParserRouter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/v1")
public class ActionParseController {

    private final ParserRouter parserRouter;

    public ActionParseController(ParserRouter parserRouter) {
        this.parserRouter = Objects.requireNonNull(parserRouter, "parserRouter is required");
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @PostMapping("/parse")
    public ResponseEntity<?> parse(@RequestBody(required = false) ParseRequest request) {
        if (request == null) {
            return badRequest("Request body is required.");
        }
        if (isBlank(request.scenario())) {
            return badRequest("scenario is required.");
        }
        if (isBlank(request.text())) {
            return badRequest("text is required.");
        }

        try {
            ParseResult result = parserRouter.parse(request.scenario(), request.text());
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException exception) {
            return badRequest(exception.getMessage());
        }
    }

    private ResponseEntity<ErrorResponse> badRequest(String message) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("bad_request", message));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
