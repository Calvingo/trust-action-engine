package com.trustactionengine.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustactionengine.parser.ParserRouter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ActionParseControllerTests {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ActionParseController controller = new ActionParseController(new ParserRouter());
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void healthReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void parseReturnsParseResult() throws Exception {
        ParseRequest request = new ParseRequest(
                "payment_intent_en",
                "Pay Kevin $80 for dinner and remind me to ask him about the investor intro next Friday."
        );

        mockMvc.perform(post("/api/v1/parse")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entities[0].displayName").value("Kevin"))
                .andExpect(jsonPath("$.proposedActions", hasSize(2)))
                .andExpect(jsonPath("$.proposedActions[0].type").value("PAYMENT_INTENT"))
                .andExpect(jsonPath("$.proposedActions[0].requiresConfirmation").value(true))
                .andExpect(jsonPath("$.proposedActions[0].status").value("BLOCKED"))
                .andExpect(jsonPath("$.riskFlags[0].type").value("FINANCIAL_ACTION"))
                .andExpect(jsonPath("$.auditEvents").isArray());
    }

    @Test
    void parseRejectsMissingScenario() throws Exception {
        mockMvc.perform(post("/api/v1/parse")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "text": "Pay Kevin $80"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad_request"))
                .andExpect(jsonPath("$.message").value("scenario is required."));
    }

    @Test
    void parseRejectsBlankScenario() throws Exception {
        ParseRequest request = new ParseRequest(" ", "Pay Kevin $80");

        mockMvc.perform(post("/api/v1/parse")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad_request"))
                .andExpect(jsonPath("$.message").value("scenario is required."));
    }

    @Test
    void parseRejectsMissingText() throws Exception {
        mockMvc.perform(post("/api/v1/parse")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "scenario": "payment_intent_en"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad_request"))
                .andExpect(jsonPath("$.message").value("text is required."));
    }

    @Test
    void parseRejectsBlankText() throws Exception {
        ParseRequest request = new ParseRequest("payment_intent_en", " ");

        mockMvc.perform(post("/api/v1/parse")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad_request"))
                .andExpect(jsonPath("$.message").value("text is required."));
    }

    @Test
    void parseRejectsUnsupportedScenario() throws Exception {
        ParseRequest request = new ParseRequest("unknown", "hello");

        mockMvc.perform(post("/api/v1/parse")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad_request"))
                .andExpect(jsonPath("$.message").value("Unsupported scenario: unknown"));
    }
}
