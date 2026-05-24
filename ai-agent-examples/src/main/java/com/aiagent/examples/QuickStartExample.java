package com.aiagent.examples;

import com.aiagent.core.agent.Agent;
import com.aiagent.core.llm.LLMProvider;
import com.aiagent.llm.openai.OpenAIProvider;
import com.aiagent.runtime.AgentExecutor;
import com.aiagent.runtime.BaseAgent;
import com.aiagent.tools.CalculatorTool;
import com.aiagent.tools.ToolRegistry;
import com.aiagent.tools.WebSearchTool;

public class QuickStartExample {

    public static void main(String[] args) {
        System.out.println("AI Agent Platform - Quick Start Example");
        System.out.println("=======================================");

        String apiKey = System.getenv("OPENAI_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Please set OPENAI_API_KEY environment variable");
            System.err.println("Or modify the code to use another LLM provider");
            return;
        }

        LLMProvider llmProvider = new OpenAIProvider(apiKey);

        ToolRegistry toolRegistry = new ToolRegistry();
        toolRegistry.registerTool(new CalculatorTool());
        toolRegistry.registerTool(new WebSearchTool());

        Agent agent = BaseAgent.builder()
                .name("Assistant")
                .systemPrompt("You are a helpful assistant. Use tools when needed.")
                .llmProvider(llmProvider)
                .model("gpt-3.5-turbo")
                .toolRegistry(toolRegistry)
                .build();

        AgentExecutor executor = new AgentExecutor(agent);

        String[] queries = {
            "What is 25 * 4 + 10?",
            "Search for information about Java programming language",
            "Calculate 100 divided by 4, then add 25"
        };

        for (String query : queries) {
            System.out.println("\nQuery: " + query);
            System.out.println("-------");
            try {
                AgentExecutor.ExecutionResult result = executor.execute(query);
                System.out.println("Response: " + result.getContent());
                System.out.println("Time: " + result.getDurationMs() + "ms");
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
            }
        }
    }
}
