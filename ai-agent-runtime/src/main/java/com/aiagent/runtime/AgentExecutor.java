package com.aiagent.runtime;

import com.aiagent.core.agent.Agent;
import com.aiagent.core.agent.AgentContext;
import com.aiagent.core.message.Message;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
public class AgentExecutor {

    private final Agent agent;

    public AgentExecutor(Agent agent) {
        this.agent = agent;
    }

    public ExecutionResult execute(String userInput) {
        return execute(userInput, null);
    }

    public ExecutionResult execute(String userInput, AgentContext context) {
        if (context == null) {
            context = AgentContext.builder()
                    .sessionId(UUID.randomUUID().toString())
                    .build();
        }

        List<Message> messages = new ArrayList<>();
        messages.add(Message.builder()
                .role(Message.Role.USER)
                .content(userInput)
                .build());

        log.info("Executing agent: {} with input: {}", agent.getName(), userInput);
        long startTime = System.currentTimeMillis();

        Agent.AgentResponse response = agent.execute(context, messages);

        long duration = System.currentTimeMillis() - startTime;
        log.info("Agent execution completed in {}ms", duration);

        return ExecutionResult.builder()
                .agentName(agent.getName())
                .content(response.getContent())
                .messages(response.getMessages())
                .sessionId(context.getSessionId())
                .durationMs(duration)
                .build();
    }

    @Data
    @Builder
    public static class ExecutionResult {
        private String agentName;
        private String content;
        private List<Message> messages;
        private String sessionId;
        private long durationMs;
    }
}
