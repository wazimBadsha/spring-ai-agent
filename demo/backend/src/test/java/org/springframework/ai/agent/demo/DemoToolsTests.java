package org.springframework.ai.agent.demo;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DemoToolsTests {

    private final DemoTools tools = new DemoTools();

    @Test
    void looksUpOnlyTheDemonstrationRegistry() {
        assertThat(this.tools.lookupServiceStatus("catalog"))
                .contains("DEGRADED", "sample registry", "no live production check");
    }

    @Test
    void handlesUnknownServicesWithoutClaimingLiveStatus() {
        assertThat(this.tools.lookupServiceStatus("unknown-service"))
                .contains("UNKNOWN", "demonstration registry");
    }
}