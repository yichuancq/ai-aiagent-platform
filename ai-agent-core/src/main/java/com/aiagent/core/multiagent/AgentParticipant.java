package com.aiagent.core.multiagent;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
public abstract class AgentParticipant {
    private String id;
    private String name;
    private String description;
    private List<String> capabilities = new ArrayList<>();
    private double performanceScore;
    private Map<String, Object> metadata;

    public AgentParticipant() {}
    
    public AgentParticipant(String id, String name, String description, List<String> capabilities, 
                            double performanceScore, Map<String, Object> metadata) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.capabilities = capabilities != null ? capabilities : new ArrayList<>();
        this.performanceScore = performanceScore;
        this.metadata = metadata;
    }

    public abstract void onMessage(AgentMessage message);
    
    public abstract void onTaskAssigned(TaskAssignment assignment);
    
    public void updatePerformance(double score) {
        this.performanceScore = (this.performanceScore * 0.9) + (score * 0.1);
    }
}
