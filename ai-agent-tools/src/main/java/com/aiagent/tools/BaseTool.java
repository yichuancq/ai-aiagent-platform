package com.aiagent.tools;

import com.aiagent.core.message.ToolDefinition;
import com.aiagent.core.tool.Tool;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;

public abstract class BaseTool implements Tool {

    protected final ObjectMapper objectMapper = new ObjectMapper();

    protected ToolDefinition createFunctionDefinition(String name, String description, Map<String, Object> parameters) {
        return ToolDefinition.builder()
                .type("function")
                .function(ToolDefinition.Function.builder()
                        .name(name)
                        .description(description)
                        .parameters(parameters)
                        .build())
                .build();
    }

    protected Map<String, Object> createProperty(String type, String description) {
        Map<String, Object> property = new HashMap<>();
        property.put("type", type);
        property.put("description", description);
        return property;
    }

    protected Map<String, Object> createParameters(Map<String, Object> properties, String... required) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", properties);
        parameters.put("required", required);
        return parameters;
    }
}
