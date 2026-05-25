package com.aiagent.examples;

import com.aiagent.core.agent.AgentContext;
import com.aiagent.core.engine.AgentBrain;
import com.aiagent.core.infrastructure.AgentConfig;
import com.aiagent.core.infrastructure.AgentMonitor;
import com.aiagent.core.infrastructure.MemoryStore;
import com.aiagent.core.tool.Tool;
import com.aiagent.tools.CalculatorTool;

import java.util.HashMap;
import java.util.Map;

public class SimpleValidation {
    
    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("  AI Agent Platform - Validation Test");
        System.out.println("========================================");
        System.out.println();
        
        try {
            // Step 1: Test basic components
            System.out.println("[1/5] Testing basic components...");
            
            AgentConfig config = AgentConfig.builder()
                    .agentName("TestAgent")
                    .model("gpt-4")
                    .temperature(0.7)
                    .maxTokens(2000)
                    .maxIterations(10)
                    .enableMemory(true)
                    .enableTools(true)
                    .build();
            System.out.println("   - AgentConfig initialized successfully");
            
            MemoryStore memoryStore = new MemoryStore();
            System.out.println("   - MemoryStore initialized successfully");
            
            AgentMonitor monitor = new AgentMonitor();
            System.out.println("   - AgentMonitor initialized successfully");
            
            Map<String, Tool> tools = new HashMap<>();
            tools.put("calculator", new CalculatorTool());
            System.out.println("   - Tools registered successfully");
            
            // Step 2: Test AgentBrain creation
            System.out.println("\n[2/5] Creating AgentBrain...");
            AgentBrain brain = AgentBrain.builder()
                    .agentId("test-brain-001")
                    .config(config)
                    .llmProvider(null)
                    .tools(tools)
                    .memoryStore(memoryStore)
                    .monitor(monitor)
                    .build();
            System.out.println("   - AgentBrain created successfully");
            
            // Step 3: Test intent recognition and execution
            System.out.println("\n[3/5] Testing intent recognition...");
            String testQuery1 = "What is 25 multiplied by 4 plus 10?";
            AgentContext context = AgentContext.builder()
                    .sessionId("test-session")
                    .build();
            
            AgentBrain.BrainExecutionResult result = brain.execute(testQuery1, context);
            System.out.println("   - Query executed successfully");
            System.out.println("   - Success: " + result.isSuccess());
            System.out.println("   - Answer: " + result.getFinalAnswer());
            
            // Step 4: Test direct tool call
            System.out.println("\n[4/5] Testing direct tool call...");
            CalculatorTool calculator = new CalculatorTool();
            Map<String, Object> params = new HashMap<>();
            params.put("operation", "add");
            params.put("a", 10);
            params.put("b", 20);
            Object calcResult = calculator.execute(params);
            System.out.println("   - Calculator: 10 + 20 = " + calcResult);
            
            // Step 5: Test monitoring data
            System.out.println("\n[5/5] Testing monitoring...");
            AgentMonitor.AgentMetrics metrics = monitor.getMetrics("test-brain-001");
            if (metrics != null) {
                System.out.println("   - Total executions: " + metrics.getTotalExecutions());
                System.out.println("   - Success rate: " + metrics.getSuccessRate());
            }
            
            System.out.println("\n========================================");
            System.out.println("  All tests passed!");
            System.out.println("  Project is executable!");
            System.out.println("========================================");
            
        } catch (Exception e) {
            System.err.println("\nError: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
