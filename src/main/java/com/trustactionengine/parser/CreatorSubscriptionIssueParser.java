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

public class CreatorSubscriptionIssueParser implements IntentParser {

    private static final Instant FIXED_PARSE_TIME = Instant.parse("2026-05-25T12:00:00Z");

    private final ConfirmationPolicyEngine policyEngine;

    public CreatorSubscriptionIssueParser(ConfirmationPolicyEngine policyEngine) {
        this.policyEngine = Objects.requireNonNull(policyEngine, "policyEngine is required");
    }

    @Override
    public ParseResult parse(String inputText) {
        Objects.requireNonNull(inputText, "inputText is required");

        TargetEntity creator = new TargetEntity(EntityType.CREATOR, "creator_unknown", "creator", 0.76);
        List<ActionContract> actions = List.of(
                ParserSupport.proposedAction(
                        policyEngine,
                        "act_creator_draft_001",
                        ActionType.DRAFT_MESSAGE,
                        "Draft a reply",
                        creator,
                        Map.of(
                                "draftGoal", "Acknowledge duplicate charges and say support is reviewing it",
                                "tone", "clear and careful"
                        ),
                        0.88,
                        RiskLevel.LOW,
                        FIXED_PARSE_TIME
                ),
                ParserSupport.proposedAction(
                        policyEngine,
                        "act_creator_support_001",
                        ActionType.SUBSCRIPTION_SUPPORT,
                        "flag it for support",
                        creator,
                        Map.of(
                                "issue", "Subscribers were charged twice after upgrading tiers",
                                "externalAction", "support_review"
                        ),
                        0.89,
                        RiskLevel.HIGH,
                        FIXED_PARSE_TIME
                ),
                ParserSupport.proposedAction(
                        policyEngine,
                        "act_creator_refund_001",
                        ActionType.REFUND_REQUEST,
                        "don't refund until I approve",
                        creator,
                        Map.of(
                                "refundStatus", "pending_approval",
                                "issue", "duplicate subscription charge"
                        ),
                        0.90,
                        RiskLevel.HIGH,
                        FIXED_PARSE_TIME
                )
        );

        List<RiskFlag> riskFlags = List.of(
                new RiskFlag(RiskType.FINANCIAL_ACTION, RiskLevel.HIGH, "Duplicate charge issue may lead to refunds or billing changes."),
                new RiskFlag(RiskType.IRREVERSIBLE_ACTION, RiskLevel.HIGH, "Refunds and subscription changes can create irreversible external effects.")
        );

        return new ParseResult(
                List.of(creator),
                List.of(),
                actions,
                riskFlags,
                ParserSupport.auditEvents(actions, FIXED_PARSE_TIME)
        );
    }
}
