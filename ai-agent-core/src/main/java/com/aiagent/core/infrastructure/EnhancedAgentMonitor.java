package com.aiagent.core.infrastructure;

import com.aiagent.core.tool.Tool;
import com.aiagent.core.tool.ToolExecutionHook;
import com.aiagent.core.tool.ToolHookRegistry;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

@Slf4j
public class EnhancedAgentMonitor implements ToolExecutionHook {
    private final AgentMonitor basicMonitor;
    private final TokenUsageTracker tokenTracker;
    private final CostAnalyzer costAnalyzer;
    private final DecisionLog decisionLog;

    public EnhancedAgentMonitor() {
        this.basicMonitor = new AgentMonitor();
        this.tokenTracker = new TokenUsageTracker();
        this.costAnalyzer = new CostAnalyzer(tokenTracker);
        this.decisionLog = new DecisionLog();
        log.info("EnhancedAgentMonitor initialized");
    }

    public void registerHooks(ToolHookRegistry registry) {
        registry.registerHook(this);
    }

    public void recordTokenUsage(String agentId, int promptTokens, int completionTokens) {
        tokenTracker.recordUsage(agentId, promptTokens, completionTokens);
    }

    public void recordCost(String agentId, String model, int promptTokens, int completionTokens) {
        costAnalyzer.recordCost(agentId, model, promptTokens, completionTokens);
    }

    public void recordDecision(String agentId, DecisionLog.DecisionEntry entry) {
        decisionLog.logDecision(agentId, entry);
    }

    public EnhancedMetrics getEnhancedMetrics(String agentId) {
        AgentMonitor.AgentMetrics basicMetrics = basicMonitor.getMetrics(agentId);
        TokenUsageTracker.TokenUsage tokenUsage = tokenTracker.getUsage(agentId);
        CostAnalyzer.CostRecord costRecord = costAnalyzer.getCost(agentId);
        int decisionCount = decisionLog.getDecisions(agentId).size();

        return EnhancedMetrics.builder()
                .basicMetrics(basicMetrics)
                .tokenUsage(tokenUsage)
                .costRecord(costRecord)
                .decisionCount(decisionCount)
                .build();
    }

    @Override
    public void beforeToolUse(Tool tool, Map<String, Object> params) {
        log.debug("Tool {} about to be used with params: {}", tool.getName(), params);
    }

    @Override
    public void afterToolUse(Tool tool, Object result, long durationMs) {
        log.debug("Tool {} completed in {}ms with result: {}", tool.getName(), durationMs, result);
    }

    @Override
    public void onToolError(Tool tool, Exception e) {
        log.error("Tool {} encountered error: {}", tool.getName(), e.getMessage());
    }

    public TokenUsageTracker getTokenTracker() {
        return tokenTracker;
    }

    public CostAnalyzer getCostAnalyzer() {
        return costAnalyzer;
    }

    public DecisionLog getDecisionLog() {
        return decisionLog;
    }

    public AgentMonitor getBasicMonitor() {
        return basicMonitor;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class EnhancedMetrics {
        private AgentMonitor.AgentMetrics basicMetrics;
        private TokenUsageTracker.TokenUsage tokenUsage;
        private CostAnalyzer.CostRecord costRecord;
        private int decisionCount;
    }
}
