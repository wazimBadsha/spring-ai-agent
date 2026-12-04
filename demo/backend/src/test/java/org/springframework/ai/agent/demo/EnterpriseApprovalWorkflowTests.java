package org.springframework.ai.agent.demo;

import java.nio.file.Path;

import io.spring.streamsource.Source;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.AgentEvent;
import org.springframework.ai.agent.AgentRun;
import org.springframework.ai.agent.RunEvent.RunCompletedEvent;
import org.springframework.ai.agent.RunEvent.RunInterruptedEvent;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.test.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;

class EnterpriseApprovalWorkflowTests {

    @TempDir
    Path checkpoints;

    @Test
    void interruptsAndResumesTheSameRunFromItsCheckpoint() throws Exception {
        ScriptedChatModel chatModel = new ScriptedChatModel().reply("Restart the payments service after confirming its health.");
        AgentConfiguration configuration = new AgentConfiguration();
        Agent<String, DemoOutcome> agent = configuration.enterpriseAgent(
                chatModel,
                new DemoTools(),
                new DemoOperationService(),
                configuration.demoSessionService(),
                this.checkpoints.toString());

        RunInterruptedEvent interruption = null;
        try (AgentRun<DemoOutcome> run = agent.run("Prepare a safe payments service restart plan")) {
            Source<AgentEvent> events = run.events();
            while (events.receiveNext()) {
                AgentEvent event = events.next();
                if (event instanceof RunInterruptedEvent interrupted) {
                    interruption = interrupted;
                }
            }
        }

        assertThat(interruption).isNotNull();
        assertThat(interruption.payload()).isInstanceOf(ApprovalRequest.class);
        ApprovalRequest request = (ApprovalRequest) interruption.payload();

        DemoOutcome outcome = null;
        try (AgentRun<DemoOutcome> resumed = agent.resumeRun(
                interruption.runId(),
                new ApprovalDecision(request.approvalId(), true, "Approved for demo", request.description()))) {
            Source<AgentEvent> events = resumed.events();
            while (events.receiveNext()) {
                AgentEvent event = events.next();
                if (event instanceof RunCompletedEvent completed) {
                    outcome = (DemoOutcome) completed.output();
                }
            }
        }

        assertThat(outcome).isNotNull();
        assertThat(outcome.status()).isEqualTo("SIMULATED_APPLIED");
        assertThat(outcome.message()).contains("No external system was changed");
        assertThat(chatModel.getPrompts()).hasSize(1);
    }
}