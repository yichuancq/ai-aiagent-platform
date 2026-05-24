package com.aiagent.tools;

import com.aiagent.core.message.ToolDefinition;

import java.util.HashMap;
import java.util.Map;

public class WebSearchTool extends BaseTool {

    @Override
    public String getName() {
        return "web_search";
    }

    @Override
    public String getDescription() {
        return "Search the web for information on a given query";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> properties = new HashMap<>();
        properties.put("query", createProperty("string", "The search query"));
        properties.put("num_results", createProperty("integer", "Number of results to return (default: 5)"));
        return createFunctionDefinition(getName(), getDescription(), createParameters(properties, "query"));
    }

    @Override
    public Object execute(Map<String, Object> arguments) {
        String query = (String) arguments.get("query");
        Integer numResults = arguments.get("num_results") != null ? 
            ((Number) arguments.get("num_results")).intValue() : 5;
        
        Map<String, Object> result = new HashMap<>();
        result.put("query", query);
        result.put("results", generateMockResults(query, numResults));
        result.put("note", "This is a mock web search tool. In production, integrate with a real search API.");
        
        return result;
    }

    private java.util.List<Map<String, String>> generateMockResults(String query, int numResults) {
        java.util.List<Map<String, String>> results = new java.util.ArrayList<>();
        for (int i = 1; i <= numResults; i++) {
            Map<String, String> item = new HashMap<>();
            item.put("title", "Search Result " + i + " for: " + query);
            item.put("url", "https://example.com/result" + i);
            item.put("snippet", "This is a mock snippet about " + query + 
                ". In production, this would contain real search result content.");
            results.add(item);
        }
        return results;
    }
}
