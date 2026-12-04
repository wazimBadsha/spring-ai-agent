package org.springframework.ai.agent.demo;

import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.chatclient.ChatClientAgent;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AgentConfiguration {

    @Bean
    Agent<String, String> enterpriseAgent(ChatClient.Builder chatClientBuilder) {
        return ChatClientAgent.of(chatClientBuilder.build());
    }
}