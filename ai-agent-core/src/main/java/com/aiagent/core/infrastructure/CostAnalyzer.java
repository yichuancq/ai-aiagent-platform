package com.aiagent.core.infrastructure;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CostAnalyzer {
    private final TokenUsageTracker tokenTracker;
    private final Map<String, ModelPricing> pricingMap;
    private final Map<String, CostRecord> costRecordMap = new ConcurrentHashMap<>();

    public CostAnalyzer(TokenUsageTracker tokenTracker) {
        this.tokenTracker = tokenTracker;
        this.pricingMap = new HashMap<>();
        initDefaultPricing();
    }

    private void initDefaultPricing() {
        pricingMap.put("gpt-4", ModelPricing.builder()
                .promptCostPerMillion(30.0)
                .completionCostPerMillion(60.0)
                .build());
        pricingMap.put("gpt-3.5-turbo", ModelPricing.builder()
                .promptCostPerMillion(0.5)
                .completionCostPerMillion(1.5)
                .build());
        pricingMap.put("qwen-turbo", ModelPricing.builder()
                .promptCostPerMillion(0.8)
                .completionCostPerMillion(2.0)
                .build());
    }

    public void recordCost(String agentId, String model, int promptTokens, int completionTokens) {
        ModelPricing pricing = pricingMap.getOrDefault(model, pricingMap.get("gpt-4"));
        double cost = calculateCost(pricing, promptTokens, completionTokens);
        
        CostRecord record = costRecordMap.computeIfAbsent(agentId, id -> new CostRecord());
        record.addCost(cost, promptTokens + completionTokens);
    }

    private double calculateCost(ModelPricing pricing, int promptTokens, int completionTokens) {
        double promptCost = (promptTokens / 1_000_000.0) * pricing.getPromptCostPerMillion();
        double completionCost = (completionTokens / 1_000_000.0) * pricing.getCompletionCostPerMillion();
        return promptCost + completionCost;
    }

    public CostRecord getCost(String agentId) {
        return costRecordMap.getOrDefault(agentId, new CostRecord());
    }

    public double getTotalCost() {
        return costRecordMap.values().stream()
                .mapToDouble(CostRecord::getTotalCost)
                .sum();
    }

    public void setModelPricing(String model, double promptCostPerMillion, double completionCostPerMillion) {
        pricingMap.put(model, ModelPricing.builder()
                .promptCostPerMillion(promptCostPerMillion)
                .completionCostPerMillion(completionCostPerMillion)
                .build());
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ModelPricing {
        private double promptCostPerMillion;
        private double completionCostPerMillion;
    }

    @Data
    public static class CostRecord {
        private double totalCost = 0.0;
        private int totalTokens = 0;
        private int requestCount = 0;

        public void addCost(double cost, int tokens) {
            this.totalCost += cost;
            this.totalTokens += tokens;
            this.requestCount++;
        }

        public double getAverageCostPerRequest() {
            return requestCount > 0 ? totalCost / requestCount : 0.0;
        }

        public double getCostPerThousandTokens() {
            return totalTokens > 0 ? (totalCost / totalTokens) * 1000 : 0.0;
        }
    }
}
