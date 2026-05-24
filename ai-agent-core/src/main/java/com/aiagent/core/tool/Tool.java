package com.aiagent.core.tool;

import com.aiagent.core.message.ToolDefinition;

import java.util.Map;

public interface Tool {

    String getName();

    String getDescription();

    ToolDefinition getDefinition();

    Object execute(Map<String, Object> arguments);
}
