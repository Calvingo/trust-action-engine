package com.trustactionengine.demo;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.trustactionengine.domain.ParseResult;
import com.trustactionengine.parser.ParserRouter;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DemoRunner implements ApplicationRunner {

    private static final List<DemoScenario> SCENARIOS = List.of(
            new DemoScenario(
                    "sales_followup_zh",
                    "林女士说预算38万可以接受，但如果加柜体和软装可能到45万。她觉得儿童房收纳方案不错，但还要和老公商量。她提到朋友推荐了另一家公司，报价更低。已经4天没回复了，周五下午提醒我跟进，语气不要太急。"
            ),
            new DemoScenario(
                    "payment_intent_en",
                    "Pay Kevin $80 for dinner and remind me to ask him about the investor intro next Friday."
            ),
            new DemoScenario(
                    "creator_subscription_issue",
                    "A creator says her subscribers were charged twice after upgrading tiers. Draft a reply, flag it for support, and don't refund until I approve."
            )
    );

    private final ApplicationContext applicationContext;
    private final ObjectMapper objectMapper;
    private final ParserRouter parserRouter;

    public DemoRunner(ApplicationContext applicationContext, ObjectMapper objectMapper, ParserRouter parserRouter) {
        this.applicationContext = applicationContext;
        this.objectMapper = objectMapper.copy().enable(SerializationFeature.INDENT_OUTPUT);
        this.parserRouter = parserRouter;
    }

    @Override
    public void run(ApplicationArguments args) throws JsonProcessingException {
        if (!args.containsOption("demo")) {
            return;
        }

        for (DemoScenario scenario : SCENARIOS) {
            ParseResult result = parserRouter.parse(scenario.scenario(), scenario.text());
            System.out.println("## " + scenario.scenario());
            System.out.println(objectMapper.writeValueAsString(Map.of(
                    "request", Map.of(
                            "scenario", scenario.scenario(),
                            "text", scenario.text()
                    ),
                    "response", result
            )));
            System.out.println();
        }

        SpringApplication.exit(applicationContext, () -> 0);
    }

    private record DemoScenario(String scenario, String text) {
    }
}
