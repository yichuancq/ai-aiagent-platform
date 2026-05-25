package com.aiagent.examples;

import com.aiagent.core.agent.AgentContext;
import com.aiagent.core.engine.AgentBrain;
import com.aiagent.core.engine.TaskPlan;
import com.aiagent.core.engine.ThoughtProcess;
import com.aiagent.core.infrastructure.AgentConfig;
import com.aiagent.core.infrastructure.AgentMonitor;
import com.aiagent.core.infrastructure.EnhancedMemoryManager;
import com.aiagent.core.infrastructure.MemoryStore;
import com.aiagent.core.llm.LLMProvider;
import com.aiagent.core.tool.Tool;
import com.aiagent.llm.openai.OpenAIProvider;
import com.aiagent.tools.CalculatorTool;
import com.aiagent.tools.FileTool;
import com.aiagent.tools.HttpApiTool;
import com.aiagent.tools.WebSearchTool;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class AgentBrainExample {
    
    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("  🧠 Agent Brain - Intelligent Assistant");
        System.out.println("========================================");
        System.out.println();
        
        String apiKey = System.getenv("OPENAI_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("⚠️  OPENAI_API_KEY not set, running in demo mode");
            System.err.println("   Set the environment variable to enable full LLM features");
            System.out.println();
        }
        
        try {
            LLMProvider llmProvider = apiKey != null ? 
                    new OpenAIProvider(apiKey) : null;
            
            Map<String, Tool> tools = new HashMap<>();
            tools.put("calculator", new CalculatorTool());
            tools.put("websearch", new WebSearchTool());
            tools.put("file", new FileTool());
            tools.put("httpapi", HttpApiTool.builder()
                    .baseUrl("https://jsonplaceholder.typicode.com")
                    .build());
            
            MemoryStore memoryStore = new MemoryStore();
            EnhancedMemoryManager enhancedMemory = new EnhancedMemoryManager(50, 200);
            AgentMonitor monitor = new AgentMonitor();
            
            AgentConfig config = AgentConfig.builder()
                    .agentName("SuperAssistant")
                    .model("gpt-4")
                    .temperature(0.7)
                    .maxTokens(2000)
                    .maxIterations(15)
                    .systemPrompt("You are an advanced AI assistant with powerful reasoning capabilities. " +
                            "You can analyze complex problems, plan tasks, and execute them step by step.")
                    .enableMemory(true)
                    .enableTools(true)
                    .build();
            
            AgentBrain brain = AgentBrain.builder()
                    .agentId("brain-001")
                    .config(config)
                    .llmProvider(llmProvider)
                    .tools(tools)
                    .memoryStore(memoryStore)
                    .monitor(monitor)
                    .build();
            
            if (args.length > 0 && args[0].equals("--interactive")) {
                runInteractiveMode(brain, memoryStore, enhancedMemory, monitor);
            } else {
                runDemoQueries(brain, memoryStore, enhancedMemory, monitor);
            }
            
        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void runDemoQueries(AgentBrain brain, MemoryStore memoryStore,
                                       EnhancedMemoryManager enhancedMemory, AgentMonitor monitor) {
        
        String sessionId = "demo-session";
        AgentContext context = AgentContext.builder().sessionId(sessionId).build();
        
        String[] demoQueries = {
            "What is 25 multiplied by 4 plus 10?",
            "Search for information about artificial intelligence",
            "Help me create a simple to-do list",
            "Analyze the previous conversation and summarize what we've done"
        };
        
        for (int i = 0; i < demoQueries.length; i++) {
            System.out.println("\n" + "=".repeat(60));
            System.out.println("📝 Query " + (i + 1) + ": " + demoQueries[i]);
            System.out.println("=".repeat(60));
            
            try {
                AgentBrain.BrainExecutionResult result = brain.execute(demoQueries[i], context);
                
                System.out.println("\n✅ Final Answer:");
                System.out.println(result.getFinalAnswer());
                
                System.out.println("\n📊 Statistics:");
                System.out.println("  - Success: " + result.isSuccess());
                System.out.println("  - Iterations: " + result.getIterations());
                
                if (result.getTaskPlan() != null) {
                    System.out.println("  - Tasks planned: " + result.getTaskPlan().getSubTasks().size());
                    long completed = result.getTaskPlan().getSubTasks().stream()
                            .filter(t -> t.getStatus() == TaskPlan.SubTask.TaskStatus.COMPLETED)
                            .count();
                    System.out.println("  - Tasks completed: " + completed);
                }
                
                if (result.getThoughtProcess() != null) {
                    System.out.println("\n💭 Thought Process (" + result.getThoughtProcess().getSteps().size() + " steps):");
                    int stepNum = 1;
                    for (ThoughtProcess.ThoughtStep step : result.getThoughtProcess().getSteps()) {
                        System.out.printf("  %d. [%s]%n", stepNum++, step.getType());
                        if (step.getObservation() != null) {
                            System.out.printf("     Observation: %s%n", step.getObservation());
                        }
                        if (step.getReasoning() != null) {
                            System.out.printf("     Reasoning: %s%n", step.getReasoning());
                        }
                        if (step.getAction() != null) {
                            System.out.printf("     Action: %s%n", step.getAction());
                        }
                        if (step.getResult() != null) {
                            System.out.printf("     Result: %s%n", step.getResult());
                        }
                    }
                }
                
                EnhancedMemoryManager.MemoryItem memoryItem = EnhancedMemoryManager.MemoryItem.create(
                        "query", 
                        demoQueries[i], 
                        0.8
                );
                enhancedMemory.addShortTermMemory(sessionId, memoryItem);
                
            } catch (Exception e) {
                System.err.println("❌ Error processing query: " + e.getMessage());
            }
        }
        
        System.out.println("\n" + "=".repeat(60));
        System.out.println("📈 Session Summary");
        System.out.println("=".repeat(60));
        
        AgentMonitor.AgentMetrics metrics = monitor.getMetrics("brain-001");
        if (metrics != null) {
            System.out.println("Total executions: " + metrics.getTotalExecutions());
            System.out.println("Success rate: " + String.format("%.1f%%", metrics.getSuccessRate() * 100));
            System.out.println("Average time: " + String.format("%.2fms", metrics.getAverageExecutionTime()));
        }
        
        System.out.println("\nShort-term memories: " + enhancedMemory.getSessionStats(sessionId));
    }
    
    private static void runInteractiveMode(AgentBrain brain, MemoryStore memoryStore,
                                           EnhancedMemoryManager enhancedMemory, AgentMonitor monitor) {
        
        Scanner scanner = new Scanner(System.in);
        String sessionId = "interactive-session";
        AgentContext context = AgentContext.builder().sessionId(sessionId).build();
        
        System.out.println("\n🎮 Interactive Mode Started!");
        System.out.println("Type your queries, or 'quit' to exit, 'stats' for statistics");
        System.out.println();
        
        while (true) {
            System.out.print("\n👤 You: ");
            String input = scanner.nextLine().trim();
            
            if (input.equalsIgnoreCase("quit") || input.equalsIgnoreCase("exit")) {
                System.out.println("\n👋 Goodbye!");
                break;
            }
            
            if (input.equalsIgnoreCase("stats")) {
                printStats(monitor, enhancedMemory, sessionId);
                continue;
            }
            
            if (input.equalsIgnoreCase("memory")) {
                printMemory(enhancedMemory, sessionId);
                continue;
            }
            
            if (input.isEmpty()) {
                continue;
            }
            
            try {
                System.out.println("\n🤖 Thinking...");
                long startTime = System.currentTimeMillis();
                
                AgentBrain.BrainExecutionResult result = brain.execute(input, context);
                
                long endTime = System.currentTimeMillis();
                System.out.println("   (took " + (endTime - startTime) + "ms)");
                
                System.out.println("\n🤖 Assistant:");
                System.out.println(result.getFinalAnswer());
                
                EnhancedMemoryManager.MemoryItem memoryItem = EnhancedMemoryManager.MemoryItem.create(
                        "conversation", 
                        input, 
                        0.7
                );
                enhancedMemory.addShortTermMemory(sessionId, memoryItem);
                
            } catch (Exception e) {
                System.err.println("\n❌ Error: " + e.getMessage());
            }
        }
        
        scanner.close();
    }
    
    private static void printStats(AgentMonitor monitor, EnhancedMemoryManager memory, String sessionId) {
        System.out.println("\n📊 Session Statistics:");
        
        AgentMonitor.AgentMetrics metrics = monitor.getMetrics("brain-001");
        if (metrics != null) {
            System.out.println("  - Total executions: " + metrics.getTotalExecutions());
            System.out.println("  - Successful: " + metrics.getSuccessfulExecutions());
            System.out.println("  - Success rate: " + String.format("%.1f%%", metrics.getSuccessRate() * 100));
            System.out.println("  - Average time: " + String.format("%.2fms", metrics.getAverageExecutionTime()));
        }
        
        Map<String, Object> memoryStats = memory.getSessionStats(sessionId);
        System.out.println("  - Short-term memories: " + memoryStats.get("shortTermCount"));
        System.out.println("  - Long-term memories: " + memoryStats.get("longTermCount"));
    }
    
    private static void printMemory(EnhancedMemoryManager memory, String sessionId) {
        System.out.println("\n🧠 Recent Memories:");
        
        List<EnhancedMemoryManager.MemoryItem> shortTerm = memory.recallShortTerm(sessionId, "", 10);
        System.out.println("\n📝 Short-term Memory (" + shortTerm.size() + " items):");
        
        for (EnhancedMemoryManager.MemoryItem item : shortTerm) {
            System.out.printf("  [%s] (importance: %.2f) - %s%n", 
                    item.getType(), item.getImportance(), 
                    item.getContent().length() > 50 ? item.getContent().substring(0, 50) + "..." : item.getContent());
        }
        
        List<EnhancedMemoryManager.MemoryItem> longTerm = memory.recallLongTerm(sessionId, "", 5);
        System.out.println("\n📚 Long-term Memory (" + longTerm.size() + " items):");
        
        for (EnhancedMemoryManager.MemoryItem item : longTerm) {
            System.out.printf("  [%s] (importance: %.2f) - %s%n", 
                    item.getType(), item.getImportance(), 
                    item.getContent().length() > 50 ? item.getContent().substring(0, 50) + "..." : item.getContent());
        }
    }
}