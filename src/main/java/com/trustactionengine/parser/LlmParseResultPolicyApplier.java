package com.trustactionengine.parser;

import com.trustactionengine.domain.ActionContract;
import com.trustactionengine.domain.ActionStatus;
import com.trustactionengine.domain.MemoryUpdate;
import com.trustactionengine.domain.ParseResult;
import com.trustactionengine.policy.ConfirmationDecision;
import com.trustactionengine.policy.ConfirmationPolicyEngine;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class LlmParseResultPolicyApplier {

    private final ConfirmationPolicyEngine policyEngine;

    public LlmParseResultPolicyApplier(ConfirmationPolicyEngine policyEngine) {
        this.policyEngine = Objects.requireNonNull(policyEngine, "policyEngine is required");
    }

    public ParseResult apply(ParseResult llmProposal) {
        Objects.requireNonNull(llmProposal, "llmProposal is required");

        List<ActionContract> actions = llmProposal.proposedActions().stream()
                .map(this::applyPolicy)
                .toList();
        List<MemoryUpdate> memoryUpdates = llmProposal.memoryUpdates().stream()
                .map(this::applyPolicy)
                .toList();
        Instant auditTimestamp = actions.stream()
                .map(ActionContract::createdAt)
                .findFirst()
                .orElse(Instant.now());

        return new ParseResult(
                llmProposal.entities(),
                memoryUpdates,
                actions,
                llmProposal.riskFlags(),
                ParserSupport.auditEvents(actions, auditTimestamp)
        );
    }

    private ActionContract applyPolicy(ActionContract action) {
        ConfirmationDecision decision = policyEngine.evaluate(action);
        return new ActionContract(
                action.actionId(),
                action.type(),
                action.sourceTextSpan(),
                action.targetEntity(),
                withPolicyDetails(action.payload(), decision),
                action.confidence(),
                action.riskLevel(),
                decision.requiresConfirmation(),
                decision.blocked() ? ActionStatus.BLOCKED : ActionStatus.PROPOSED,
                action.createdAt()
        );
    }

    private MemoryUpdate applyPolicy(MemoryUpdate memoryUpdate) {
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

    private Map<String, Object> withPolicyDetails(Map<String, Object> payload, ConfirmationDecision decision) {
        LinkedHashMap<String, Object> updated = new LinkedHashMap<>(payload);
        updated.put("policyReason", decision.reason());
        updated.put("allowedNextStatus", decision.allowedNextStatus().name());
        return Map.copyOf(updated);
    }
}
