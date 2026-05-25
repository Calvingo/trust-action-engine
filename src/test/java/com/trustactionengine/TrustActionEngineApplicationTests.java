package com.trustactionengine;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;

class TrustActionEngineApplicationTests {

    @Test
    void demoModeUsesNonWebApplicationType() {
        assertThat(TrustActionEngineApplication.applicationFor(new String[]{"--demo"}).getWebApplicationType())
                .isEqualTo(WebApplicationType.NONE);
    }

    @Test
    void defaultModeUsesServletApplicationType() {
        assertThat(TrustActionEngineApplication.applicationFor(new String[]{}).getWebApplicationType())
                .isEqualTo(WebApplicationType.SERVLET);
    }
}
