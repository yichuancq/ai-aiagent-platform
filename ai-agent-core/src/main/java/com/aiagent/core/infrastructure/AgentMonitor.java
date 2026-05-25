package com.aiagent.core.infrastructure;

import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
public class AgentMonitor {

    private final ConcurrentHashMap<String, AgentMetrics> metricsMap = new ConcurrentHashMap<>();

    public AgentMetrics getOrCreateMetrics(String agentId) {
        return metricsMap.computeIfAbsent(agentId, id -> new AgentMetrics(id));
    }

    public void recordExecution(String agentId, long durationMs, boolean success) {
        AgentMetrics metrics = getOrCreateMetrics(agentId);
        metrics.recordExecution(durationMs, success);
        log.info("Agent {} executed: duration={}ms, success={}", agentId, durationMs, success);
    }

    public void recordToolCall(String agentId, String toolName, long durationMs, boolean success) {
        AgentMetrics metrics = getOrCreateMetrics(agentId);
        metrics.recordToolCall(toolName, durationMs, success);
        log.info("Agent {} called tool {}: duration={}ms, success={}", agentId, toolName, durationMs, success);
    }

    public void recordLLMCall(String agentId, String model, long durationMs, int tokens, boolean success) {
        AgentMetrics metrics = getOrCreateMetrics(agentId);
        metrics.recordLLMCall(model, durationMs, tokens, success);
        log.info("Agent {} called LLM {}: duration={}ms, tokens={}, success={}", agentId, model, durationMs, tokens, success);
    }

    public AgentMetrics getMetrics(String agentId) {
        return metricsMap.get(agentId);
    }

    @Data
    public static class AgentMetrics {
        private final String agentId;
        private final AtomicLong totalExecutions = new AtomicLong(0);
        private final AtomicLong successfulExecutions = new AtomicLong(0);
        private final AtomicLong failedExecutions = new AtomicLong(0);
        private final AtomicLong totalExecutionTime = new AtomicLong(0);
        private final AtomicLong totalToolCalls = new AtomicLong(0);
        private final AtomicLong totalLLMCalls = new AtomicLong(0);
        private final AtomicLong totalTokens = new AtomicLong(0);
        private final AtomicLong maxExecutionTime = new AtomicLong(0);
        private LocalDateTime lastExecutionTime;
        private final List<ExecutionEvent> recentEvents = new ArrayList<>();

        public AgentMetrics(String agentId) {
            this.agentId = agentId;
        }

        public synchronized void recordExecution(long durationMs, boolean success) {
            totalExecutions.incrementAndGet();
            if (success) {
                successfulExecutions.incrementAndGet();
            } else {
                failedExecutions.incrementAndGet();
            }
            totalExecutionTime.addAndGet(durationMs);
            if (durationMs > maxExecutionTime.get()) {
                maxExecutionTime.set(durationMs);
            }
            lastExecutionTime = LocalDateTime.now();
            addEvent(ExecutionEvent.Type.EXECUTION, success, durationMs);
        }

        public synchronized void recordToolCall(String toolName, long durationMs, boolean success) {
            totalToolCalls.incrementAndGet();
            addEvent(ExecutionEvent.Type.TOOL_CALL, success, durationMs, toolName);
        }

        public synchronized void recordLLMCall(String model, long durationMs, int tokens, boolean success) {
            totalLLMCalls.incrementAndGet();
            totalTokens.addAndGet(tokens);
            addEvent(ExecutionEvent.Type.LLM_CALL, success, durationMs, model);
        }

        private void addEvent(ExecutionEvent.Type type, boolean success, long durationMs, String... metadata) {
            ExecutionEvent event = ExecutionEvent.builder()
                    .type(type)
                    .timestamp(LocalDateTime.now())
                    .success(success)
                    .durationMs(durationMs)
                    .metadata(metadata.length > 0 ? metadata[0] : null)
                    .build();
            recentEvents.add(event);
            if (recentEvents.size() > 100) {
                recentEvents.remove(0);
            }
        }

        public double getAverageExecutionTime() {
            long count = totalExecutions.get();
            return count > 0 ? (double) totalExecutionTime.get() / count : 0;
        }

        public double getSuccessRate() {
            long total = totalExecutions.get();
            return total > 0 ? (double) successfulExecutions.get() / total : 0;
        }
    }

    @Data
    @Builder
    public static class ExecutionEvent {
        public enum Type { EXECUTION, TOOL_CALL, LLM_CALL }
        private Type type;
        private LocalDateTime timestamp;
        private boolean success;
        private long durationMs;
        private String metadata;
    }
}
