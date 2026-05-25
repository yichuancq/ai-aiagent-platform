package com.aiagent.runtime;

import com.aiagent.core.agent.Agent;
import com.aiagent.core.agent.AgentContext;
import com.aiagent.core.engine.IntentUnderstanding;
import com.aiagent.core.engine.Task;
import com.aiagent.core.engine.TaskOrchestrator;
import com.aiagent.core.infrastructure.AgentConfig;
import com.aiagent.core.infrastructure.AgentMonitor;
import com.aiagent.core.infrastructure.MemoryStore;
import com.aiagent.core.llm.LLMProvider;
import com.aiagent.core.message.Message;
import com.aiagent.tools.ToolRegistry;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
public class AgentEngine implements Agent {

    private final String agentId;
    private final AgentConfig config;
    private final LLMProvider llmProvider;
    private final ToolRegistry toolRegistry;
    private final MemoryStore memoryStore;
    private final AgentMonitor monitor;
    private final TaskOrchestrator taskOrchestrator;
    private final IntentUnderstanding intentUnderstanding;

    @Builder
    public AgentEngine(String agentId, AgentConfig config, LLMProvider llmProvider, 
                        ToolRegistry toolRegistry, MemoryStore memoryStore,
                        AgentMonitor monitor, TaskOrchestrator taskOrchestrator,
                        IntentUnderstanding intentUnderstanding) {
        this.agentId = agentId != null ? agentId : UUID.randomUUID().toString();
        this.config = config != null ? config : AgentConfig.defaultConfig();
        this.llmProvider = llmProvider;
        this.toolRegistry = toolRegistry;
        this.memoryStore = memoryStore != null ? memoryStore : new MemoryStore();
        this.monitor = monitor != null ? monitor : new AgentMonitor();
        this.taskOrchestrator = taskOrchestrator != null ? taskOrchestrator : new TaskOrchestrator();
        this.intentUnderstanding = intentUnderstanding != null ? intentUnderstanding : new IntentUnderstanding();
    }

    @Override
    public String getName() {
        return config.getAgentName();
    }

    @Override
    public String getSystemPrompt() {
        return config.getSystemPrompt();
    }

    @Override
    public AgentResponse execute(AgentContext context, List<Message> messages) {
        String sessionId = context.getSessionId() != null ? context.getSessionId() : UUID.randomUUID().toString();
        long startTime = System.currentTimeMillis();

        try {
            log.info("Agent {} processing request for session {}", getName(), sessionId);

            MemoryStore.SessionMemory sessionMemory = memoryStore.getOrCreateSession(sessionId);

            IntentUnderstanding.IntentAnalysis intentAnalysis = null;
            if (messages != null && !messages.isEmpty()) {
                Message lastMessage = messages.get(messages.size() - 1);
                if (lastMessage.getContent() != null) {
                    intentAnalysis = intentUnderstanding.analyze(lastMessage.getContent());
                    log.info("Detected intent: {} (confidence: {})", intentAnalysis.getDetectedIntent(), 
                             intentAnalysis.getConfidence());
                }
            }

            if (config.isEnableMemory()) {
                for (Message msg : messages) {
                    sessionMemory.addMessage(msg);
                }
            }

            List<Message> fullContext = buildContext(sessionMemory);
            BaseAgent baseAgent = BaseAgent.builder()
                    .name(getName())
                    .systemPrompt(config.getSystemPrompt())
                    .llmProvider(llmProvider)
                    .model(config.getModel())
                    .toolRegistry(config.isEnableTools() ? toolRegistry : null)
                    .maxIterations(config.getMaxIterations())
                    .build();

            Agent.AgentResponse response = baseAgent.execute(context, fullContext);

            if (config.isEnableMemory()) {
                sessionMemory.addMessage(Message.builder()
                        .role(Message.Role.ASSISTANT)
                        .content(response.getContent())
                        .build());
            }

            monitor.recordExecution(agentId, System.currentTimeMillis() - startTime, true);

            return new EngineAgentResponse(
                    response.getContent(),
                    response.getMessages(),
                    response.isComplete(),
                    intentAnalysis
            );

        } catch (Exception e) {
            log.error("Agent execution failed", e);
            monitor.recordExecution(agentId, System.currentTimeMillis() - startTime, false);
            throw new RuntimeException("Agent execution failed: " + e.getMessage(), e);
        }
    }

    private List<Message> buildContext(MemoryStore.SessionMemory sessionMemory) {
        List<Message> context = new ArrayList<>();

        if (config.getSystemPrompt() != null && !config.getSystemPrompt().isEmpty()) {
            context.add(Message.builder()
                    .role(Message.Role.SYSTEM)
                    .content(config.getSystemPrompt())
                    .build());
        }

        List<Message> recentMessages = sessionMemory.getRecentMessages(20);
        context.addAll(recentMessages);

        return context;
    }

    public String submitTask(Task task) {
        return taskOrchestrator.submitTask(task);
    }

    public Task getTask(String taskId) {
        return taskOrchestrator.getTask(taskId);
    }

    public AgentMonitor.AgentMetrics getMetrics() {
        return monitor.getMetrics(agentId);
    }

    public MemoryStore.SessionMemory getSessionMemory(String sessionId) {
        return memoryStore.getOrCreateSession(sessionId);
    }

    @Data
    @lombok.AllArgsConstructor
    public static class EngineAgentResponse implements AgentResponse {
        private final String content;
        private final List<Message> messages;
        private final boolean complete;
        private final IntentUnderstanding.IntentAnalysis intentAnalysis;
    }
}
