package com.aiagent.examples.console;

import com.aiagent.core.agent.AgentContext;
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
import java.util.Scanner;

@Slf4j
public class ConsoleAgent {

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("     Enterprise AI Agent Console");
        System.out.println("========================================");
        System.out.println();

        Scanner scanner = new Scanner(System.in);

        try {
            System.out.print("Enter your OpenAI API key (or set OPENAI_API_KEY env var): ");
            String apiKey = scanner.nextLine().trim();
            if (apiKey.isEmpty()) {
                apiKey = System.getenv("OPENAI_API_KEY");
            }

            if (apiKey == null || apiKey.isEmpty()) {
                System.err.println("API key is required!");
                return;
            }

            LLMProvider llmProvider = new OpenAIProvider(apiKey);

            ToolRegistry toolRegistry = new ToolRegistry();
            toolRegistry.registerTool(new CalculatorTool());
            toolRegistry.registerTool(new WebSearchTool());
            toolRegistry.registerTool(new FileTool());

            AgentEngine agent = AgentEngine.builder()
                    .agentId("console-agent")
                    .llmProvider(llmProvider)
                    .toolRegistry(toolRegistry)
                    .build();

            AgentExecutor executor = new AgentExecutor(agent);

            System.out.println();
            System.out.println("Agent ready! Type 'exit' to quit, 'help' for commands.");
            System.out.println("----------------------------------------");
            System.out.println();

            String sessionId = java.util.UUID.randomUUID().toString();
            List<Message> conversationHistory = new ArrayList<>();

            while (true) {
                System.out.print("You: ");
                String input = scanner.nextLine().trim();

                if (input.equalsIgnoreCase("exit")) {
                    System.out.println("Goodbye!");
                    break;
                }

                if (input.equalsIgnoreCase("help")) {
                    printHelp();
                    continue;
                }

                if (input.equalsIgnoreCase("clear")) {
                    conversationHistory.clear();
                    sessionId = java.util.UUID.randomUUID().toString();
                    System.out.println("Conversation cleared.");
                    continue;
                }

                if (input.isEmpty()) {
                    continue;
                }

                try {
                    System.out.println("Agent is thinking...");

                    Message userMessage = Message.builder()
                            .role(Message.Role.USER)
                            .content(input)
                            .build();
                    conversationHistory.add(userMessage);

                    AgentContext context = AgentContext.builder()
                            .sessionId(sessionId)
                            .build();

                    AgentExecutor.ExecutionResult result = executor.execute(input, context);

                    System.out.println();
                    System.out.println("Agent: " + result.getContent());
                    System.out.println();
                    System.out.println("(Execution time: " + result.getDurationMs() + "ms)");
                    System.out.println("----------------------------------------");

                } catch (Exception e) {
                    System.err.println("Error: " + e.getMessage());
                    log.error("Agent execution error", e);
                }
            }

        } catch (Exception e) {
            System.err.println("Fatal error: " + e.getMessage());
            log.error("Fatal error", e);
        } finally {
            scanner.close();
        }
    }

    private static void printHelp() {
        System.out.println();
        System.out.println("Available commands:");
        System.out.println("  exit  - Quit the application");
        System.out.println("  help  - Show this help message");
        System.out.println("  clear - Clear the conversation history");
        System.out.println();
        System.out.println("Available tools:");
        System.out.println("  calculator - Perform calculations");
        System.out.println("  web_search - Search the web");
        System.out.println("  file_operation - Read/write files");
        System.out.println();
    }
}
