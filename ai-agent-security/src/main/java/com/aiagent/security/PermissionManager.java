package com.aiagent.security;

import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

@Slf4j
public class PermissionManager {
    private PermissionMode permissionMode;
    private Map<String, ToolPermissionRule> ruleMap;
    private Consumer<String> approvalCallback;

    public PermissionManager() {
        this(PermissionMode.DEFAULT);
    }

    public PermissionManager(PermissionMode mode) {
        this.permissionMode = mode;
        this.ruleMap = new HashMap<>();
        log.info("PermissionManager initialized with mode: {}", mode);
    }

    public void setApprovalCallback(Consumer<String> callback) {
        this.approvalCallback = callback;
    }

    public void registerRule(ToolPermissionRule rule) {
        ruleMap.put(rule.getToolName(), rule);
        log.info("Registered permission rule for tool: {}", rule.getToolName());
    }

    public ToolPermissionRule getRule(String toolName) {
        return ruleMap.getOrDefault(toolName, createDefaultRule(toolName));
    }

    public boolean shouldExecute(String toolName, Map<String, Object> params) {
        ToolPermissionRule rule = getRule(toolName);
        if (!rule.isEnabled()) {
            log.warn("Tool {} is disabled by permission rules", toolName);
            return false;
        }

        // 根据权限模式决定
        switch (permissionMode) {
            case AUTO:
                return checkRestrictions(rule, params);
            case PLAN:
                return false; // 只审查，不执行
            case DEFAULT:
            default:
                if (rule.isRequireExplicitApproval()) {
                    return requestApproval(toolName, params);
                }
                return checkRestrictions(rule, params);
        }
    }

    private boolean checkRestrictions(ToolPermissionRule rule, Map<String, Object> params) {
        // 检查路径白名单/黑名单
        Object pathObj = params.get("path");
        if (pathObj != null) {
            String path = pathObj.toString();
            if (!rule.getBlockedPaths().isEmpty()) {
                for (String blocked : rule.getBlockedPaths()) {
                    if (path.contains(blocked)) {
                        log.warn("Path {} is blocked for tool {}", path, rule.getToolName());
                        return false;
                    }
                }
            }
            if (!rule.getAllowedPaths().isEmpty()) {
                boolean allowed = false;
                for (String allowedPath : rule.getAllowedPaths()) {
                    if (path.contains(allowedPath)) {
                        allowed = true;
                        break;
                    }
                }
                if (!allowed) {
                    log.warn("Path {} is not in allowed paths for tool {}", path, rule.getToolName());
                    return false;
                }
            }
        }

        // 检查命令白名单/黑名单
        Object commandObj = params.get("command");
        if (commandObj != null) {
            String command = commandObj.toString();
            if (!rule.getBlockedCommands().isEmpty()) {
                for (String blockedCmd : rule.getBlockedCommands()) {
                    if (command.toLowerCase().contains(blockedCmd.toLowerCase())) {
                        log.warn("Command {} is blocked for tool {}", command, rule.getToolName());
                        return false;
                    }
                }
            }
            if (!rule.getAllowedCommands().isEmpty()) {
                boolean allowed = false;
                for (String allowedCmd : rule.getAllowedCommands()) {
                    if (command.toLowerCase().contains(allowedCmd.toLowerCase())) {
                        allowed = true;
                        break;
                    }
                }
                if (!allowed) {
                    log.warn("Command {} is not in allowed commands for tool {}", command, rule.getToolName());
                    return false;
                }
            }
        }

        return true;
    }

    private boolean requestApproval(String toolName, Map<String, Object> params) {
        String message = String.format("Approval required for tool: %s with params: %s", toolName, params);
        log.info(message);
        
        if (approvalCallback != null) {
            approvalCallback.accept(message);
        }
        
        // 默认返回 false（等待用户批准）
        // 在真实系统中，这里应该有一个等待机制
        return false;
    }

    private ToolPermissionRule createDefaultRule(String toolName) {
        return ToolPermissionRule.builder()
                .toolName(toolName)
                .enabled(true)
                .requireExplicitApproval(false)
                .build();
    }

    public void setPermissionMode(PermissionMode mode) {
        this.permissionMode = mode;
        log.info("Permission mode changed to: {}", mode);
    }

    public PermissionMode getPermissionMode() {
        return permissionMode;
    }
}
