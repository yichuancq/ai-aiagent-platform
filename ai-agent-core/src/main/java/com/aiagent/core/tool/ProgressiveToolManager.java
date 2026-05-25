package com.aiagent.core.tool;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class ProgressiveToolManager {
    private final Map<String, ProgressiveTool> tools = new ConcurrentHashMap<>();
    private final Map<String, ToolVersion> versions = new ConcurrentHashMap<>();
    private final AtomicInteger versionCounter = new AtomicInteger(1);

    public void registerProgressiveTool(ProgressiveTool tool) {
        tools.put(tool.getId(), tool);
        ToolVersion version = ToolVersion.builder()
            .toolId(tool.getId())
            .version(1)
            .features(tool.getFeatures())
            .enabledFeatures(new ArrayList<>())
            .createdTime(System.currentTimeMillis())
            .build();
        versions.put(tool.getId(), version);
        log.info("Registered progressive tool: {} v1", tool.getId());
    }

    public void enableFeature(String toolId, String featureName) {
        ToolVersion version = versions.get(toolId);
        if (version != null) {
            if (version.getEnabledFeatures().add(featureName)) {
                log.info("Enabled feature '{}' for tool: {}", featureName, toolId);
            }
        }
    }

    public void disableFeature(String toolId, String featureName) {
        ToolVersion version = versions.get(toolId);
        if (version != null) {
            version.getEnabledFeatures().remove(featureName);
            log.info("Disabled feature '{}' for tool: {}", featureName, toolId);
        }
    }

    public ProgressiveTool getTool(String toolId) {
        return tools.get(toolId);
    }

    public ToolVersion getVersion(String toolId) {
        return versions.get(toolId);
    }

    public List<ProgressiveTool> getAllTools() {
        return new ArrayList<>(tools.values());
    }

    public void upgradeTool(String toolId) {
        ToolVersion oldVersion = versions.get(toolId);
        if (oldVersion != null) {
            int newVersionNum = oldVersion.getVersion() + 1;
            ToolVersion newVersion = ToolVersion.builder()
                .toolId(toolId)
                .version(newVersionNum)
                .features(new ArrayList<>(oldVersion.getFeatures()))
                .enabledFeatures(new ArrayList<>(oldVersion.getEnabledFeatures()))
                .createdTime(System.currentTimeMillis())
                .build();
            versions.put(toolId, newVersion);
            log.info("Upgraded tool: {} to v{}", toolId, newVersionNum);
        }
    }

    public void addFeature(String toolId, ProgressiveTool.ToolFeature feature) {
        ProgressiveTool tool = tools.get(toolId);
        if (tool != null) {
            tool.getFeatures().add(feature);
            log.info("Added new feature '{}' to tool: {}", feature.getName(), toolId);
        }
    }

    public void updateTool(String toolId, ProgressiveTool updatedTool) {
        if (tools.containsKey(toolId)) {
            tools.put(toolId, updatedTool);
            ToolVersion oldVersion = versions.get(toolId);
            if (oldVersion != null) {
                ToolVersion newVersion = ToolVersion.builder()
                    .toolId(toolId)
                    .version(oldVersion.getVersion() + 1)
                    .features(updatedTool.getFeatures())
                    .enabledFeatures(oldVersion.getEnabledFeatures())
                    .createdTime(System.currentTimeMillis())
                    .build();
                versions.put(toolId, newVersion);
                log.info("Updated tool: {} to v{}", toolId, newVersion.getVersion());
            }
        }
    }
}
