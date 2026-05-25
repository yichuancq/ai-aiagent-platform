package com.aiagent.runtime;

import com.aiagent.core.agent.Agent;
import com.aiagent.core.agent.AgentContext;
import com.aiagent.core.llm.LLMProvider;
import com.aiagent.core.message.ChatRequest;
import com.aiagent.core.message.ChatResponse;
import com.aiagent.core.message.Message;
import com.aiagent.tools.ToolRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
public class BaseAgent implements Agent {

    private final String name;
    private final String systemPrompt;
    private final LLMProvider llmProvider;
    private final String model;
    private final ToolRegistry toolRegistry;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final int maxIterations;

    @Builder
    public BaseAgent(String name, String systemPrompt, LLMProvider llmProvider, String model, 
                     ToolRegistry toolRegistry, Integer maxIterations) {
        this.name = name;
        this.systemPrompt = systemPrompt;
        this.llmProvider = llmProvider;
        this.model = model;
        this.toolRegistry = toolRegistry;
        this.maxIterations = maxIterations != null ? maxIterations : 10;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getSystemPrompt() {
        return systemPrompt;
    }

    @Override
    public AgentResponse execute(AgentContext context, List<Message> messages) {
        List<Message> conversation = new ArrayList<>();
        
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            conversation.add(Message.builder()
                    .role(Message.Role.SYSTEM)
                    .content(systemPrompt)
                    .build());
        }
        conversation.addAll(messages);

        List<Message> allMessages = new ArrayList<>(conversation);
        int iteration = 0;

        while (iteration < maxIterations) {
            iteration++;
            log.debug("Agent iteration: {}", iteration);

            ChatRequest request = ChatRequest.builder()
                    .model(model)
                    .messages(new ArrayList<>(allMessages))
                    .temperature(0.7)
                    .tools(toolRegistry != null ? toolRegistry.getAllToolDefinitions() : null)
                    .build();

            ChatResponse response = llmProvider.chat(request);
            ChatResponse.Choice choice = response.getChoices().get(0);
            allMessages.add(choice.getMessage());

            if (choice.getFinishReason() != null && "tool_calls".equals(choice.getFinishReason())) {
                List<Message.ToolCall> toolCalls = choice.getMessage().getToolCalls();
                if (toolCalls != null && !toolCalls.isEmpty()) {
                    for (Message.ToolCall toolCall : toolCalls) {
                        Message toolResult = executeToolCall(toolCall);
                        allMessages.add(toolResult);
                    }
                    continue;
                }
            }

            return new DefaultAgentResponse(choice.getMessage().getContent(), allMessages, true);
        }

        return new DefaultAgentResponse(
                "Max iterations reached. The agent was unable to complete the task.",
                allMessages,
                true
        );
    }

    private Message executeToolCall(Message.ToolCall toolCall) {
        String toolName = toolCall.getFunction().getName();
        String argumentsJson = toolCall.getFunction().getArguments();

        try {
            Map<String, Object> arguments = objectMapper.readValue(argumentsJson, Map.class);
            Object result = toolRegistry.executeTool(toolName, arguments);
            String resultJson = objectMapper.writeValueAsString(result);

            return Message.builder()
                    .role(Message.Role.TOOL)
                    .toolCallId(toolCall.getId())
                    .content(resultJson)
                    .name(toolName)
                    .build();
        } catch (Exception e) {
            log.error("Error executing tool: {}", toolName, e);
            return Message.builder()
                    .role(Message.Role.TOOL)
                    .toolCallId(toolCall.getId())
                    .content("Error: " + e.getMessage())
                    .name(toolName)
                    .build();
        }
    }

    @Data
    @AllArgsConstructor
    private static class DefaultAgentResponse implements AgentResponse {
        private final String content;
        private final List<Message> messages;
        private final boolean complete;
    }
}
