package com.trustactionengine.parser;

import com.trustactionengine.domain.ActionContract;
import com.trustactionengine.domain.ActionType;
import com.trustactionengine.domain.EntityType;
import com.trustactionengine.domain.MemoryUpdate;
import com.trustactionengine.domain.ParseResult;
import com.trustactionengine.domain.RiskFlag;
import com.trustactionengine.domain.RiskLevel;
import com.trustactionengine.domain.RiskType;
import com.trustactionengine.domain.TargetEntity;
import com.trustactionengine.policy.ConfirmationDecision;
import com.trustactionengine.policy.ConfirmationPolicyEngine;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class SalesFollowupZhParser implements IntentParser {

    private static final Instant FIXED_PARSE_TIME = Instant.parse("2026-05-25T12:00:00Z");

    private final ConfirmationPolicyEngine policyEngine;

    public SalesFollowupZhParser(ConfirmationPolicyEngine policyEngine) {
        this.policyEngine = Objects.requireNonNull(policyEngine, "policyEngine is required");
    }

    @Override
    public ParseResult parse(String inputText) {
        Objects.requireNonNull(inputText, "inputText is required");

        TargetEntity contact = new TargetEntity(EntityType.CONTACT, "contact_lin_lady", "林女士", 0.93);
        MemoryUpdate budgetRange = confirmedMemoryUpdate(new MemoryUpdate(
                "budget_range",
                null,
                "CNY 380000-450000",
                "预算38万可以接受，但如果加柜体和软装可能到45万",
                0.91,
                true
        ));
        MemoryUpdate decisionFactor = confirmedMemoryUpdate(new MemoryUpdate(
                "decision_factor",
                null,
                "needs to discuss with husband; comparing lower quote",
                "还要和老公商量。她提到朋友推荐了另一家公司，报价更低",
                0.88,
                true
        ));

        List<ActionContract> actions = List.of(
                ParserSupport.proposedAction(
                        policyEngine,
                        "act_sales_reminder_001",
                        ActionType.CREATE_REMINDER,
                        "周五下午提醒我跟进",
                        contact,
                        Map.of(
                                "reminderText", "Follow up with 林女士",
                                "timeText", "周五下午",
                                "timeAmbiguous", true
                        ),
                        0.82,
                        RiskLevel.MEDIUM,
                        FIXED_PARSE_TIME
                ),
                ParserSupport.proposedAction(
                        policyEngine,
                        "act_sales_draft_001",
                        ActionType.DRAFT_MESSAGE,
                        "语气不要太急",
                        contact,
                        Map.of(
                                "tone", "low-pressure",
                                "draftGoal", "follow up on storage plan and decision timeline"
                        ),
                        0.90,
                        RiskLevel.LOW,
                        FIXED_PARSE_TIME
                )
        );

        List<RiskFlag> riskFlags = List.of(
                new RiskFlag(RiskType.COMPETITIVE_RISK, RiskLevel.HIGH, "Customer is comparing a lower quote from another company."),
                new RiskFlag(RiskType.AMBIGUOUS_TIME, RiskLevel.MEDIUM, "Friday afternoon is not normalized to an exact timestamp.")
        );

        return new ParseResult(
                List.of(contact),
                List.of(budgetRange, decisionFactor),
                actions,
                riskFlags,
                ParserSupport.auditEvents(actions, FIXED_PARSE_TIME)
        );
    }

    private MemoryUpdate confirmedMemoryUpdate(MemoryUpdate memoryUpdate) {
        ConfirmationDecision decision = policyEngine.evaluate(memoryUpdate);
        return new MemoryUpdate(
                memoryUpdate.field(),
                memoryUpdate.oldValue(),
                memoryUpdate.newValue(),
                memoryUpdate.evidenceTextSpan(),
                memoryUpdate.confidence(),
                decision.requiresConfirmation()
        );
    }
}
