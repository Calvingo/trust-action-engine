package com.trustactionengine.parser;

import com.trustactionengine.domain.ParseResult;
import com.trustactionengine.policy.ConfirmationPolicyEngine;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;

@Component
public class ParserRouter {

    private final Map<String, IntentParser> parsers;

    public ParserRouter() {
        this(new ConfirmationPolicyEngine());
    }

    public ParserRouter(ConfirmationPolicyEngine policyEngine) {
        this.parsers = Map.of(
                "sales_followup_zh", new SalesFollowupZhParser(policyEngine),
                "payment_intent_en", new PaymentIntentEnParser(policyEngine),
                "creator_subscription_issue", new CreatorSubscriptionIssueParser(policyEngine)
        );
    }

    public ParseResult parse(String scenario, String inputText) {
        IntentParser parser = parsers.get(Objects.requireNonNull(scenario, "scenario is required"));
        if (parser == null) {
            throw new IllegalArgumentException("Unsupported scenario: " + scenario);
        }
        return parser.parse(inputText);
    }
}
