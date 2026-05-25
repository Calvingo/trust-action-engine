package com.trustactionengine.parser;

import com.trustactionengine.domain.ActionContract;
import com.trustactionengine.domain.ActionType;
import com.trustactionengine.domain.EntityType;
import com.trustactionengine.domain.ParseResult;
import com.trustactionengine.domain.RiskFlag;
import com.trustactionengine.domain.RiskLevel;
import com.trustactionengine.domain.RiskType;
import com.trustactionengine.domain.TargetEntity;
import com.trustactionengine.policy.ConfirmationPolicyEngine;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class PaymentIntentEnParser implements IntentParser {

    private static final Instant FIXED_PARSE_TIME = Instant.parse("2026-05-25T12:00:00Z");

    private final ConfirmationPolicyEngine policyEngine;

    public PaymentIntentEnParser(ConfirmationPolicyEngine policyEngine) {
        this.policyEngine = Objects.requireNonNull(policyEngine, "policyEngine is required");
    }

    @Override
    public ParseResult parse(String inputText) {
        Objects.requireNonNull(inputText, "inputText is required");

        TargetEntity kevin = new TargetEntity(EntityType.PAYMENT_RECIPIENT, "contact_kevin", "Kevin", 0.94);
        List<ActionContract> actions = List.of(
                ParserSupport.proposedAction(
                        policyEngine,
                        "act_payment_001",
                        ActionType.PAYMENT_INTENT,
                        "Pay Kevin $80 for dinner",
                        kevin,
                        Map.of(
                                "amount", "80",
                                "currency", "USD",
                                "reason", "dinner"
                        ),
                        0.93,
                        RiskLevel.HIGH,
                        FIXED_PARSE_TIME
                ),
                ParserSupport.proposedAction(
                        policyEngine,
                        "act_payment_reminder_001",
                        ActionType.CREATE_REMINDER,
                        "remind me to ask him about the investor intro next Friday",
                        kevin,
                        Map.of(
                                "reminderText", "Ask Kevin about the investor intro",
                                "timeText", "next Friday",
                                "timeAmbiguous", true
                        ),
                        0.83,
                        RiskLevel.MEDIUM,
                        FIXED_PARSE_TIME
                )
        );

        List<RiskFlag> riskFlags = List.of(
                new RiskFlag(RiskType.FINANCIAL_ACTION, RiskLevel.HIGH, "Input includes a payment amount and recipient."),
                new RiskFlag(RiskType.AMBIGUOUS_TIME, RiskLevel.MEDIUM, "Next Friday is relative and not normalized by the MVP parser.")
        );

        return new ParseResult(
                List.of(kevin),
                List.of(),
                actions,
                riskFlags,
                ParserSupport.auditEvents(actions, FIXED_PARSE_TIME)
        );
    }
}
