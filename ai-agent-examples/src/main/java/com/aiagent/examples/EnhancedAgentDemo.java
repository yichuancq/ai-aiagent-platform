package com.aiagent.examples;

import com.aiagent.core.agent.AgentContext;
import com.aiagent.core.engine.AgentBrain;
import com.aiagent.core.infrastructure.AgentConfig;
import com.aiagent.core.infrastructure.DecisionLog;
import com.aiagent.core.infrastructure.EnhancedAgentMonitor;
import com.aiagent.core.infrastructure.MemoryStore;
import com.aiagent.core.security.PermissionManager;
import com.aiagent.core.security.PermissionMode;
import com.aiagent.core.security.ToolPermissionRule;
import com.aiagent.core.tool.Tool;
import com.aiagent.tools.CalculatorTool;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

@Slf4j
public class EnhancedAgentDemo {

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("  Enhanced Agent Brain Demo");
        System.out.println("  (with Security & Observability)");
        System.out.println("========================================");
        System.out.println();

        try {
            EnhancedAgentMonitor monitor = new EnhancedAgentMonitor();
            PermissionManager permissionManager = new PermissionManager(PermissionMode.AUTO);

            ToolPermissionRule calculatorRule = ToolPermissionRule.builder()
                    .toolName("calculator")
                    .enabled(true)
                    .requireExplicitApproval(false)
                    .build();
            permissionManager.registerRule(calculatorRule);
            System.out.println("✅ Permission rules registered");

            Map<String, Tool> tools = new HashMap<>();
            tools.put("calculator", new CalculatorTool());
            System.out.println("✅ Tools registered");

            AgentConfig config = AgentConfig.builder()
                    .agentName("Enhanced-Demo-Agent")
                    .model("gpt-4")
                    .temperature(0.7)
                    .maxTokens(2000)
                    .maxIterations(5)
                    .enableMemory(true)
                    .enableTools(true)
                    .build();

            AgentBrain brain = AgentBrain.builder()
                    .agentId("enhanced-demo-agent-001")
                    .config(config)
                    .llmProvider(null)
                    .tools(tools)
                    .memoryStore(new MemoryStore())
                    .enhancedMonitor(monitor)
                    .permissionManager(permissionManager)
                    .build();
            System.out.println("✅ AgentBrain initialized with enhanced features");
            System.out.println();

            System.out.println("--- Running Demo Query ---");
            String query = "Calculate 15 multiplied by 3, then add 10";
            System.out.println("Query: " + query);

            AgentContext context = AgentContext.builder()
                    .sessionId("demo-session-123")
                    .build();

            long startTime = System.currentTimeMillis();
            AgentBrain.BrainExecutionResult result = brain.execute(query, context);
            long duration = System.currentTimeMillis() - startTime;

            System.out.println();
            System.out.println("--- Demo Result ---");
            System.out.println("Success: " + result.isSuccess());
            System.out.println("Final Answer: " + result.getFinalAnswer());
            System.out.println("Execution Time: " + duration + "ms");

            System.out.println();
            System.out.println("--- Enhanced Metrics ---");
            EnhancedAgentMonitor.EnhancedMetrics metrics = brain.getEnhancedMonitor()
                    .getEnhancedMetrics("enhanced-demo-agent-001");

            if (metrics.getBasicMetrics() != null) {
                System.out.println("Total Executions: " + metrics.getBasicMetrics().getTotalExecutions());
                System.out.println("Success Rate: " + metrics.getBasicMetrics().getSuccessRate());
            }
            System.out.println("Decision Count: " + metrics.getDecisionCount());

            System.out.println();
            System.out.println("--- Decision Log ---");
            for (DecisionLog.DecisionEntry entry : brain.getDecisionLog().getDecisions("enhanced-demo-agent-001")) {
                System.out.printf("[%s] %s - %s%n", 
                        entry.getStep(), 
                        entry.getStatus(), 
                        entry.getReasoning() != null ? entry.getReasoning() : entry.getAction());
            }

            System.out.println();
            System.out.println("========================================");
            System.out.println("  Demo Complete!");
            System.out.println("========================================");

        } catch (Exception e) {
            System.err.println("Error in demo: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
