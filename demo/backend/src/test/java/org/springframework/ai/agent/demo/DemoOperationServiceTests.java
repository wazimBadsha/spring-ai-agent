package org.springframework.ai.agent.demo;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DemoOperationServiceTests {

    private final DemoOperationService operations = new DemoOperationService();

    @Test
    void approvalRecordsOnlyASimulatedOutcome() {
        DemoOutcome outcome = this.operations.apply(
                new ApprovalDecision("approval-1", true, "Proceed", "Restart the payments service"));

        assertThat(outcome.status()).isEqualTo("SIMULATED_APPLIED");
        assertThat(outcome.message()).contains("No external system was changed");
        assertThat(outcome.operationId()).isNotBlank();
    }

    @Test
    void rejectionDoesNotExecuteTheProposedOperation() {
        DemoOutcome outcome = this.operations.apply(
                new ApprovalDecision("approval-2", false, "Not approved", "Restart the payments service"));

        assertThat(outcome.status()).isEqualTo("REJECTED");
        assertThat(outcome.message()).contains("No action was executed");
    }
}