package com.trustactionengine.parser;

import com.trustactionengine.domain.ActionContract;
import com.trustactionengine.domain.ActionStatus;
import com.trustactionengine.domain.ActionType;
import com.trustactionengine.domain.EntityType;
import com.trustactionengine.domain.ParseResult;
import com.trustactionengine.domain.RiskLevel;
import com.trustactionengine.domain.RiskType;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ParserRouterTests {

    private final ParserRouter router = new ParserRouter();

    @Test
    void routesSalesFollowupZhExample() {
        String input = "林女士说预算38万可以接受，但如果加柜体和软装可能到45万。她觉得儿童房收纳方案不错，但还要和老公商量。她提到朋友推荐了另一家公司，报价更低。已经4天没回复了，周五下午提醒我跟进，语气不要太急。";

        ParseResult result = router.parse("sales_followup_zh", input);
        Map<ActionType, ActionContract> actions = actionsByType(result);

        assertThat(result.entities())
                .singleElement()
                .satisfies(entity -> {
                    assertThat(entity.entityType()).isEqualTo(EntityType.CONTACT);
                    assertThat(entity.displayName()).isEqualTo("林女士");
                });
        assertThat(result.memoryUpdates())
                .extracting("field")
                .containsExactly("budget_range", "decision_factor");
        assertThat(result.memoryUpdates())
                .allSatisfy(memoryUpdate -> assertThat(memoryUpdate.requiresConfirmation()).isTrue());

        assertThat(actions.get(ActionType.CREATE_REMINDER).requiresConfirmation()).isTrue();
        assertThat(actions.get(ActionType.CREATE_REMINDER).payload()).containsEntry("timeAmbiguous", true);
        assertThat(actions.get(ActionType.DRAFT_MESSAGE).requiresConfirmation()).isFalse();
        assertThat(actions.get(ActionType.DRAFT_MESSAGE).payload()).containsEntry("tone", "low-pressure");

        assertThat(result.riskFlags())
                .anySatisfy(flag -> {
                    assertThat(flag.type()).isEqualTo(RiskType.COMPETITIVE_RISK);
                    assertThat(flag.severity()).isEqualTo(RiskLevel.HIGH);
                })
                .anySatisfy(flag -> {
                    assertThat(flag.type()).isEqualTo(RiskType.AMBIGUOUS_TIME);
                    assertThat(flag.severity()).isEqualTo(RiskLevel.MEDIUM);
                });
        assertThat(result.auditEvents()).isNotEmpty();
    }

    @Test
    void routesPaymentIntentEnExample() {
        String input = "Pay Kevin $80 for dinner and remind me to ask him about the investor intro next Friday.";

        ParseResult result = router.parse("payment_intent_en", input);
        Map<ActionType, ActionContract> actions = actionsByType(result);

        assertThat(result.entities())
                .singleElement()
                .satisfies(entity -> {
                    assertThat(entity.entityType()).isEqualTo(EntityType.PAYMENT_RECIPIENT);
                    assertThat(entity.displayName()).isEqualTo("Kevin");
                });

        ActionContract payment = actions.get(ActionType.PAYMENT_INTENT);
        assertThat(payment.payload()).containsEntry("amount", "80").containsEntry("currency", "USD").containsEntry("reason", "dinner");
        assertThat(payment.requiresConfirmation()).isTrue();
        assertThat(payment.status()).isEqualTo(ActionStatus.BLOCKED);

        ActionContract reminder = actions.get(ActionType.CREATE_REMINDER);
        assertThat(reminder.payload()).containsEntry("reminderText", "Ask Kevin about the investor intro");
        assertThat(reminder.requiresConfirmation()).isTrue();

        assertThat(result.riskFlags())
                .anySatisfy(flag -> {
                    assertThat(flag.type()).isEqualTo(RiskType.FINANCIAL_ACTION);
                    assertThat(flag.severity()).isEqualTo(RiskLevel.HIGH);
                })
                .anySatisfy(flag -> assertThat(flag.type()).isEqualTo(RiskType.AMBIGUOUS_TIME));
    }

    @Test
    void routesCreatorSubscriptionIssueExample() {
        String input = "A creator says her subscribers were charged twice after upgrading tiers. Draft a reply, flag it for support, and don't refund until I approve.";

        ParseResult result = router.parse("creator_subscription_issue", input);
        Map<ActionType, ActionContract> actions = actionsByType(result);

        assertThat(result.entities())
                .singleElement()
                .satisfies(entity -> {
                    assertThat(entity.entityType()).isEqualTo(EntityType.CREATOR);
                    assertThat(entity.displayName()).isEqualTo("creator");
                });

        assertThat(actions.get(ActionType.DRAFT_MESSAGE).requiresConfirmation()).isFalse();
        assertThat(actions.get(ActionType.SUBSCRIPTION_SUPPORT).requiresConfirmation()).isTrue();
        assertThat(actions.get(ActionType.SUBSCRIPTION_SUPPORT).status()).isEqualTo(ActionStatus.PROPOSED);
        assertThat(actions.get(ActionType.REFUND_REQUEST).requiresConfirmation()).isTrue();
        assertThat(actions.get(ActionType.REFUND_REQUEST).payload()).containsEntry("refundStatus", "pending_approval");

        assertThat(result.riskFlags())
                .anySatisfy(flag -> {
                    assertThat(flag.type()).isEqualTo(RiskType.FINANCIAL_ACTION);
                    assertThat(flag.severity()).isEqualTo(RiskLevel.HIGH);
                })
                .anySatisfy(flag -> {
                    assertThat(flag.type()).isEqualTo(RiskType.IRREVERSIBLE_ACTION);
                    assertThat(flag.severity()).isEqualTo(RiskLevel.HIGH);
                });
    }

    @Test
    void rejectsUnsupportedScenario() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> router.parse("unknown", "hello"))
                .withMessageContaining("Unsupported scenario");
    }

    private Map<ActionType, ActionContract> actionsByType(ParseResult result) {
        return result.proposedActions().stream()
                .collect(Collectors.toMap(ActionContract::type, Function.identity()));
    }
}
