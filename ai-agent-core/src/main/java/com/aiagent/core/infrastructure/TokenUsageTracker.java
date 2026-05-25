package com.aiagent.core.infrastructure;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TokenUsageTracker {
    private final Map<String, TokenUsage> agentUsageMap = new ConcurrentHashMap<>();

    public void recordUsage(String agentId, int promptTokens, int completionTokens) {
        TokenUsage usage = agentUsageMap.computeIfAbsent(agentId, id -> new TokenUsage());
        usage.addUsage(promptTokens, completionTokens);
    }

    public TokenUsage getUsage(String agentId) {
        return agentUsageMap.getOrDefault(agentId, new TokenUsage());
    }

    public Map<String, TokenUsage> getAllUsage() {
        return new HashMap<>(agentUsageMap);
    }

    public void resetUsage(String agentId) {
        agentUsageMap.remove(agentId);
    }

    public void resetAll() {
        agentUsageMap.clear();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TokenUsage {
        @Builder.Default
        private int totalPromptTokens = 0;
        @Builder.Default
        private int totalCompletionTokens = 0;
        @Builder.Default
        private int totalTokens = 0;
        @Builder.Default
        private int requestCount = 0;

        public void addUsage(int promptTokens, int completionTokens) {
            this.totalPromptTokens += promptTokens;
            this.totalCompletionTokens += completionTokens;
            this.totalTokens += promptTokens + completionTokens;
            this.requestCount++;
        }
    }
}
