package com.trustactionengine.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.trustactionengine.api.ParseRequest;
import com.trustactionengine.domain.ParseResult;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class ExamplesConsistencyTests {

    private final ObjectMapper objectMapper = new ObjectMapper()
            .findAndRegisterModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private final ParserRouter parserRouter = new ParserRouter();

    @Test
    void salesFollowupExampleOutputMatchesParser() throws Exception {
        assertExampleMatches("sales_followup_zh");
    }

    @Test
    void paymentIntentExampleOutputMatchesParser() throws Exception {
        assertExampleMatches("payment_intent_en");
    }

    @Test
    void creatorSubscriptionExampleOutputMatchesParser() throws Exception {
        assertExampleMatches("creator_subscription_issue");
    }

    private void assertExampleMatches(String scenario) throws Exception {
        ParseRequest input = objectMapper.readValue(
                Path.of("examples", scenario + "_input.json").toFile(),
                ParseRequest.class
        );
        ParseResult actual = parserRouter.parse(input.scenario(), input.text());
        JsonNode actualJson = objectMapper.valueToTree(actual);
        JsonNode expectedJson = objectMapper.readTree(Path.of("examples", scenario + "_output.json").toFile());

        assertThat(actualJson).isEqualTo(expectedJson);
    }
}
