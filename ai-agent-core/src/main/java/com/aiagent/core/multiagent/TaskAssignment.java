package com.aiagent.core.multiagent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskAssignment {
    private String taskId;
    private String agentId;
    private String description;
    private String status;
    private long assignedTime;
    private long completedTime;
    private Object result;
    private String error;
    private Map<String, Object> metadata;
}
