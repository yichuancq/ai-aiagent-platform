package com.aiagent.core.tool;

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
public class ToolVersion {
    private String toolId;
    private int version;
    @Builder.Default
    private List<ProgressiveTool.ToolFeature> features = new ArrayList<>();
    @Builder.Default
    private List<String> enabledFeatures = new ArrayList<>();
    private long createdTime;
}
