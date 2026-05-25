package com.aiagent.core.infrastructure;

import lombok.Builder;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
@Builder
public class AgentConfig {
    private String agentName;
    private String model;
    private Double temperature;
    private Double topP;
    private Integer maxTokens;
    private Integer maxIterations;
    private String systemPrompt;
    private boolean enableMemory;
    private boolean enableTools;
    private Map<String, String> providerConfig;

    public static AgentConfig defaultConfig() {
        return AgentConfig.builder()
                .agentName("enterprise-agent")
                .model("gpt-4")
                .temperature(0.7)
                .topP(0.9)
                .maxTokens(2000)
                .maxIterations(10)
                .systemPrompt("You are a helpful enterprise assistant.")
                .enableMemory(true)
                .enableTools(true)
                .providerConfig(new HashMap<>())
                .build();
    }
}
