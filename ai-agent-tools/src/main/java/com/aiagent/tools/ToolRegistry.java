package com.aiagent.tools;

import com.aiagent.core.message.ToolDefinition;
import com.aiagent.core.tool.Tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ToolRegistry {

    private final Map<String, Tool> tools = new ConcurrentHashMap<>();

    public void registerTool(Tool tool) {
        tools.put(tool.getName(), tool);
    }

    public void unregisterTool(String toolName) {
        tools.remove(toolName);
    }

    public Tool getTool(String toolName) {
        return tools.get(toolName);
    }

    public List<ToolDefinition> getAllToolDefinitions() {
        List<ToolDefinition> definitions = new ArrayList<>();
        for (Tool tool : tools.values()) {
            definitions.add(tool.getDefinition());
        }
        return definitions;
    }

    public List<Tool> getAllTools() {
        return new ArrayList<>(tools.values());
    }

    public Object executeTool(String toolName, Map<String, Object> arguments) {
        Tool tool = tools.get(toolName);
        if (tool == null) {
            throw new IllegalArgumentException("Tool not found: " + toolName);
        }
        return tool.execute(arguments);
    }
}
