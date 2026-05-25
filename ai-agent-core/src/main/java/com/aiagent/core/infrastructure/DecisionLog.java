package com.aiagent.core.infrastructure;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DecisionLog {
    private final Map<String, List<DecisionEntry>> decisionMap = new ConcurrentHashMap<>();

    public void logDecision(String agentId, DecisionEntry entry) {
        decisionMap.computeIfAbsent(agentId, id -> new ArrayList<>()).add(entry);
    }

    public List<DecisionEntry> getDecisions(String agentId) {
        return decisionMap.getOrDefault(agentId, new ArrayList<>());
    }

    public void clearDecisions(String agentId) {
        decisionMap.remove(agentId);
    }

    public void clearAll() {
        decisionMap.clear();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DecisionEntry {
        private long timestamp;
        private String step;
        private String reasoning;
        private String action;
        private String toolName;
        private Map<String, Object> params;
        private Object result;
        private long durationMs;
        private DecisionStatus status;

        public static DecisionEntry createThinking(String reasoning) {
            return DecisionEntry.builder()
                    .timestamp(System.currentTimeMillis())
                    .step("THINKING")
                    .reasoning(reasoning)
                    .status(DecisionStatus.INFO)
                    .build();
        }

        public static DecisionEntry createToolSelection(String toolName, Map<String, Object> params, String reasoning) {
            return DecisionEntry.builder()
                    .timestamp(System.currentTimeMillis())
                    .step("TOOL_SELECTION")
                    .reasoning(reasoning)
                    .toolName(toolName)
                    .params(params)
                    .status(DecisionStatus.INFO)
                    .build();
        }

        public static DecisionEntry createToolResult(String toolName, Object result, long durationMs) {
            return DecisionEntry.builder()
                    .timestamp(System.currentTimeMillis())
                    .step("TOOL_RESULT")
                    .toolName(toolName)
                    .result(result)
                    .durationMs(durationMs)
                    .status(DecisionStatus.SUCCESS)
                    .build();
        }

        public static DecisionEntry createError(String message, Exception e) {
            return DecisionEntry.builder()
                    .timestamp(System.currentTimeMillis())
                    .step("ERROR")
                    .reasoning(message)
                    .action(e != null ? e.getMessage() : "Unknown error")
                    .status(DecisionStatus.ERROR)
                    .build();
        }
    }

    public enum DecisionStatus {
        INFO,
        SUCCESS,
        WARNING,
        ERROR
    }
}
