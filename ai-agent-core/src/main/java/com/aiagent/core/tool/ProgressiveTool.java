package com.aiagent.core.tool;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProgressiveTool {
    private String id;
    private String name;
    private String description;
    private String category;
    @Builder.Default
    private List<ToolFeature> features = new ArrayList<>();
    private Map<String, Object> metadata;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ToolFeature {
        private String name;
        private String description;
        private boolean experimental;
        private int priority;
        private Map<String, Object> config;
    }
}
