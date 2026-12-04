package org.springframework.ai.agent.demo;

import java.nio.file.Path;
import java.util.UUID;

import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.checkpoint.CheckpointFeature;
import org.springframework.ai.agent.checkpoint.FileCheckpointStore;
import org.springframework.ai.agent.session.SessionFeature;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.agent.graph.ModelGraphAgent;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.agent.graph.builtins.ToolCallLoop;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AgentConfiguration {

    @Bean
    SessionService demoSessionService() {
        return DefaultSessionService.builder()
                .sessionRepository(InMemorySessionRepository.builder().build())
                .build();
    }

    @Bean
    Agent<String, DemoOutcome> enterpriseAgent(
            ChatModel chatModel,
            DemoTools demoTools,
            DemoOperationService operations,
            SessionService sessionService,
            @Value("${demo.checkpoints.directory:./data/checkpoints}") String checkpointDirectory) {

        Node<String, String> toolLoop = AgentNodes.subgraph("toolLoop", ToolCallLoop.create());
        Node<String, ApprovalDecision> approval = AgentNodes.interrupt(
                "approval",
                String.class,
                ApprovalDecision.class,
                plan -> new ApprovalRequest(
                        UUID.randomUUID().toString(),
                        "Review proposed enterprise operation",
                        plan));
        Node<ApprovalDecision, DemoOutcome> applyDecision = AgentNodes.builder("applyDecision")
                .inputType(ApprovalDecision.class)
                .outputType(DemoOutcome.class)
                .action((decision, context) -> operations.apply(decision))
                .build();

        Graph<String, DemoOutcome> graph = Graph.sequence()
                .inputType(String.class)
                .transform(input -> "Analyze this enterprise operation request. Use the read-only "
                        + "lookupServiceStatus tool for any named service. Produce a concise plan, "
                        + "state assumptions, and do not claim that any change has been executed. "
                        + "Request: " + input)
                .then(toolLoop)
                .then(approval)
                .then(applyDecision)
                .build();

        FileCheckpointStore checkpointStore = new FileCheckpointStore(Path.of(checkpointDirectory).toFile());
        return ModelGraphAgent.builder(graph, chatModel)
                .instructions("You are an enterprise operations planning agent. Use available read-only tools "
                        + "to ground service information. Produce an explicit, cautious plan for human review. "
                        + "Never claim to have changed an external system.")
                .tools(demoTools)
                .enable(new SessionFeature(sessionService))
                .enable(new CheckpointFeature(checkpointStore))
                .build();
    }
}