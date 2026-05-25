package com.aiagent.core.engine;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ThoughtProcess {
    
    private String thoughtId;
    private String sessionId;
    
    @Builder.Default
    private List<ThoughtStep> steps = new ArrayList<>();
    
    private int currentStep;
    private boolean isComplete;
    private String finalConclusion;
    private long startTime;
    private long endTime;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ThoughtStep {
        private int stepNumber;
        private StepType type;
        private String observation;
        private String reasoning;
        private String action;
        private String result;
        private long timestamp;
        private double confidence;
        
        public enum StepType {
            OBSERVATION,
            REASONING,
            DECISION,
            ACTION,
            REFLECTION,
            CONCLUSION
        }
    }
}