package com.aiagent.examples;

import com.aiagent.core.agent.AgentContext;
import com.aiagent.core.engine.IntentUnderstanding;
import com.aiagent.core.infrastructure.AgentConfig;
import com.aiagent.core.infrastructure.AgentMonitor;
import com.aiagent.core.infrastructure.MemoryStore;
import com.aiagent.core.llm.LLMProvider;
import com.aiagent.core.message.Message;
import com.aiagent.llm.openai.OpenAIProvider;
import com.aiagent.runtime.AgentEngine;
import com.aiagent.runtime.AgentExecutor;
import com.aiagent.tools.CalculatorTool;
import com.aiagent.tools.FileTool;
import com.aiagent.tools.ToolRegistry;
import com.aiagent.tools.WebSearchTool;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

@Slf4j
public class EnterpriseAgentExample {

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("  Enterprise AI Agent - Complete Example");
        System.out.println("========================================");
        System.out.println();

        String apiKey = System.getenv("OPENAI_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Please set OPENAI_API_KEY environment variable");
            return;
        }

        try {
            LLMProvider llmProvider = new OpenAIProvider(apiKey);

            ToolRegistry toolRegistry = new ToolRegistry();
            toolRegistry.registerTool(new CalculatorTool());
            toolRegistry.registerTool(new WebSearchTool());
            toolRegistry.registerTool(new FileTool());

            IntentUnderstanding intentUnderstanding = setupIntentUnderstanding();

            MemoryStore memoryStore = new MemoryStore();
            AgentMonitor monitor = new AgentMonitor();

            AgentConfig config = AgentConfig.builder()
                    .agentName("enterprise-assistant")
                    .model("gpt-4")
                    .temperature(0.7)
                    .maxTokens(2000)
                    .maxIterations(10)
                    .systemPrompt("You are a helpful enterprise assistant. You can help with calculations, " +
                            "web searches, and file operations. Use the available tools when needed.")
                    .enableMemory(true)
                    .enableTools(true)
                    .build();

            AgentEngine agent = AgentEngine.builder()
                    .agentId("enterprise-agent-001")
                    .config(config)
                    .llmProvider(llmProvider)
                    .toolRegistry(toolRegistry)
                    .memoryStore(memoryStore)
                    .monitor(monitor)
                    .intentUnderstanding(intentUnderstanding)
                    .build();

            AgentExecutor executor = new AgentExecutor(agent);

            String sessionId = "session-001";
            List<Message> messages = new ArrayList<>();

            System.out.println("Example 1: Simple question");
            executeQuery(executor, sessionId, "What is 25 multiplied by 4 plus 10?", messages);

            System.out.println("\nExample 2: Multi-step task");
            executeQuery(executor, sessionId, "Calculate 100 divided by 4, then add 25 to the result", messages);

            System.out.println("\nExample 3: Memory test");
            executeQuery(executor, sessionId, "What was the first calculation I asked you to do?", messages);

            System.out.println("\nExample 4: Tool usage example");
            executeQuery(executor, sessionId, "Search for information about artificial intelligence", messages);

            System.out.println("\n\n=== Agent Metrics ===");
            AgentMonitor.AgentMetrics metrics = monitor.getMetrics("enterprise-agent-001");
            if (metrics != null) {
                System.out.println("Total executions: " + metrics.getTotalExecutions());
                System.out.println("Successful: " + metrics.getSuccessfulExecutions());
                System.out.println("Average time: " + String.format("%.2f", metrics.getAverageExecutionTime()) + "ms");
                System.out.println("Success rate: " + String.format("%.2f%%", metrics.getSuccessRate() * 100));
                System.out.println("Total tool calls: " + metrics.getTotalToolCalls());
                System.out.println("Total LLM calls: " + metrics.getTotalLLMCalls());
                System.out.println("Total tokens: " + metrics.getTotalTokens());
            }

            System.out.println("\n\n=== Session Memory ===");
            List<Message> sessionMessages = memoryStore.getMessages(sessionId);
            if (sessionMessages != null) {
                System.out.println("Messages in session: " + sessionMessages.size());
            }

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void executeQuery(AgentExecutor executor, String sessionId, 
                                    String query, List<Message> messages) {
        System.out.println("\nQuery: " + query);
        System.out.println("-------");
        try {
            AgentContext context = AgentContext.builder()
                    .sessionId(sessionId)
                    .build();
            AgentExecutor.ExecutionResult result = executor.execute(query, context);
            System.out.println("Response: " + result.getContent());
            System.out.println("Time: " + result.getDurationMs() + "ms");
            if (result.getMessages() != null) {
                messages.addAll(result.getMessages());
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static IntentUnderstanding setupIntentUnderstanding() {
        IntentUnderstanding intentUnderstanding = new IntentUnderstanding();

        IntentUnderstanding.IntentPattern calculatePattern = IntentUnderstanding.IntentPattern.builder()
                .intent("CALCULATE")
                .keywords(java.util.Arrays.asList("calculate", "compute", "math", "add", "subtract", 
                        "multiply", "divide", "plus", "minus", "times", "divided"))
                .baseConfidence(0.8)
                .build();
        intentUnderstanding.registerPattern(calculatePattern);

        IntentUnderstanding.IntentPattern searchPattern = IntentUnderstanding.IntentPattern.builder()
                .intent("SEARCH")
                .keywords(java.util.Arrays.asList("search", "find", "look up", "what is", "tell me about"))
                .baseConfidence(0.7)
                .build();
        intentUnderstanding.registerPattern(searchPattern);

        IntentUnderstanding.IntentPattern filePattern = IntentUnderstanding.IntentPattern.builder()
                .intent("FILE_OPERATION")
                .keywords(java.util.Arrays.asList("file", "read", "write", "save", "load", "delete"))
                .baseConfidence(0.8)
                .build();
        intentUnderstanding.registerPattern(filePattern);

        return intentUnderstanding;
    }
}
