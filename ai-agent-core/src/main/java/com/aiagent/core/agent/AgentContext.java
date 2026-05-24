package com.aiagent.core.agent;

import lombok.Builder;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
@Builder
public class AgentContext {

    @Builder.Default
    private Map<String, Object> variables = new HashMap<>();
    private String sessionId;
    private String userId;

    public void setVariable(String key, Object value) {
        variables.put(key, value);
    }

    @SuppressWarnings("unchecked")
    public <T> T getVariable(String key) {
        return (T) variables.get(key);
    }
}
