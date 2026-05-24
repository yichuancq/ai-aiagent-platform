package com.aiagent.examples;

import com.aiagent.core.agent.Agent;
import com.aiagent.core.llm.LLMProvider;
import com.aiagent.llm.openai.OpenAIProvider;
import com.aiagent.llm.qwen.QwenProvider;
import com.aiagent.llm.wenxin.WenxinProvider;
import com.aiagent.llm.zhipu.ZhipuProvider;
import com.aiagent.runtime.AgentExecutor;
import com.aiagent.runtime.BaseAgent;
import com.aiagent.tools.CalculatorTool;
import com.aiagent.tools.ToolRegistry;
import com.aiagent.tools.WebSearchTool;
import lombok.extern.slf4j.Slf4j;

import java.util.Scanner;

@Slf4j
public class AgentApplication {

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("  AI Agent Platform - Enterprise Demo");
        System.out.println("========================================");
        System.out.println();

        Scanner scanner = new Scanner(System.in);

        LLMProvider llmProvider = selectLLMProvider(scanner);
        if (llmProvider == null) {
            System.out.println("No valid LLM provider selected. Exiting.");
            return;
        }

        String model = selectModel(scanner, llmProvider.getProviderName());

        ToolRegistry toolRegistry = new ToolRegistry();
        toolRegistry.registerTool(new CalculatorTool());
        toolRegistry.registerTool(new WebSearchTool());

        Agent agent = BaseAgent.builder()
                .name("Enterprise Assistant")
                .systemPrompt("You are a helpful enterprise assistant. You can help with calculations and web searches. " +
                        "Use the available tools when needed. Be clear and concise in your responses.")
                .llmProvider(llmProvider)
                .model(model)
                .toolRegistry(toolRegistry)
                .maxIterations(5)
                .build();

        AgentExecutor executor = new AgentExecutor(agent);

        System.out.println();
        System.out.println("Agent ready! Type 'exit' to quit.");
        System.out.println("----------------------------------------");

        while (true) {
            System.out.print("You: ");
            String input = scanner.nextLine().trim();

            if ("exit".equalsIgnoreCase(input)) {
                System.out.println("Goodbye!");
                break;
            }

            if (input.isEmpty()) {
                continue;
            }

            try {
                System.out.println("Agent is thinking...");
                AgentExecutor.ExecutionResult result = executor.execute(input);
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

        scanner.close();
    }

    private static LLMProvider selectLLMProvider(Scanner scanner) {
        System.out.println("Select LLM Provider:");
        System.out.println("1. OpenAI");
        System.out.println("2. Qwen (阿里云通义千问)");
        System.out.println("3. Wenxin (百度文心一言)");
        System.out.println("4. Zhipu (智谱AI)");
        System.out.print("Enter choice (1-4): ");

        String choice = scanner.nextLine().trim();

        try {
            return switch (choice) {
                case "1" -> {
                    System.out.print("Enter OpenAI API Key: ");
                    String apiKey = scanner.nextLine().trim();
                    System.out.print("Use custom base URL? (y/N): ");
                    String useCustom = scanner.nextLine().trim();
                    if ("y".equalsIgnoreCase(useCustom)) {
                        System.out.print("Enter base URL: ");
                        String baseUrl = scanner.nextLine().trim();
                        yield new OpenAIProvider(apiKey, baseUrl);
                    }
                    yield new OpenAIProvider(apiKey);
                }
                case "2" -> {
                    System.out.print("Enter Qwen API Key: ");
                    String apiKey = scanner.nextLine().trim();
                    yield new QwenProvider(apiKey);
                }
                case "3" -> {
                    System.out.print("Enter Wenxin API Key: ");
                    String apiKey = scanner.nextLine().trim();
                    System.out.print("Enter Wenxin Secret Key: ");
                    String secretKey = scanner.nextLine().trim();
                    yield new WenxinProvider(apiKey, secretKey);
                }
                case "4" -> {
                    System.out.print("Enter Zhipu API Key: ");
                    String apiKey = scanner.nextLine().trim();
                    yield new ZhipuProvider(apiKey);
                }
                default -> null;
            };
        } catch (Exception e) {
            System.err.println("Error creating LLM provider: " + e.getMessage());
            return null;
        }
    }

    private static String selectModel(Scanner scanner, String providerName) {
        System.out.println();
        System.out.println("Select model for " + providerName + ":");

        return switch (providerName) {
            case "OpenAI" -> {
                System.out.println("1. gpt-4 (default)");
                System.out.println("2. gpt-4-turbo-preview");
                System.out.println("3. gpt-3.5-turbo");
                System.out.println("4. Custom");
                System.out.print("Enter choice (1-4): ");
                String choice = scanner.nextLine().trim();
                yield switch (choice) {
                    case "1" -> "gpt-4";
                    case "2" -> "gpt-4-turbo-preview";
                    case "3" -> "gpt-3.5-turbo";
                    case "4" -> {
                        System.out.print("Enter model name: ");
                        yield scanner.nextLine().trim();
                    }
                    default -> "gpt-4";
                };
            }
            case "Qwen" -> {
                System.out.println("1. qwen-turbo (default)");
                System.out.println("2. qwen-plus");
                System.out.println("3. qwen-max");
                System.out.println("4. Custom");
                System.out.print("Enter choice (1-4): ");
                String choice = scanner.nextLine().trim();
                yield switch (choice) {
                    case "1" -> "qwen-turbo";
                    case "2" -> "qwen-plus";
                    case "3" -> "qwen-max";
                    case "4" -> {
                        System.out.print("Enter model name: ");
                        yield scanner.nextLine().trim();
                    }
                    default -> "qwen-turbo";
                };
            }
            case "Wenxin" -> {
                System.out.println("1. ernie-4.0 (default)");
                System.out.println("2. ernie-3.5");
                System.out.println("3. Custom");
                System.out.print("Enter choice (1-3): ");
                String choice = scanner.nextLine().trim();
                yield switch (choice) {
                    case "1" -> "ernie-4.0";
                    case "2" -> "ernie-3.5";
                    case "3" -> {
                        System.out.print("Enter model name: ");
                        yield scanner.nextLine().trim();
                    }
                    default -> "ernie-4.0";
                };
            }
            case "Zhipu" -> {
                System.out.println("1. glm-4 (default)");
                System.out.println("2. glm-3-turbo");
                System.out.println("3. Custom");
                System.out.print("Enter choice (1-3): ");
                String choice = scanner.nextLine().trim();
                yield switch (choice) {
                    case "1" -> "glm-4";
                    case "2" -> "glm-3-turbo";
                    case "3" -> {
                        System.out.print("Enter model name: ");
                        yield scanner.nextLine().trim();
                    }
                    default -> "glm-4";
                };
            }
            default -> {
                System.out.print("Enter model name: ");
                yield scanner.nextLine().trim();
            }
        };
    }
}
