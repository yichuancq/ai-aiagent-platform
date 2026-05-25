package com.aiagent.core.engine;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskPlan {
    
    private String planId;
    private String originalQuery;
    private String overallGoal;
    
    @Builder.Default
    private List<SubTask> subTasks = new ArrayList<>();
    
    @Builder.Default
    private Map<String, Object> context = new HashMap<>();
    
    private int currentTaskIndex;
    private boolean isComplete;
    private String completionReason;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubTask {
        private String taskId;
        private String description;
        private String goal;
        private TaskType type;
        private TaskStatus status;
        private int priority;
        private Map<String, Object> parameters;
        private String result;
        private String error;
        private long startTime;
        private long endTime;
        
        public enum TaskType {
            INFORMATION_GATHERING,
            COMPUTATION,
            TOOL_CALL,
            REASONING,
            VERIFICATION,
            SYNTHESIS
        }
        
        public enum TaskStatus {
            PENDING,
            IN_PROGRESS,
            COMPLETED,
            FAILED,
            SKIPPED
        }
    }
}