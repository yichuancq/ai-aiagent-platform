package com.aiagent.core.tool;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
public class ToolHookRegistry {
    private final List<ToolExecutionHook> hooks = new ArrayList<>();

    public void registerHook(ToolExecutionHook hook) {
        hooks.add(hook);
        log.info("Registered tool execution hook: {}", hook.getClass().getSimpleName());
    }

    public void unregisterHook(ToolExecutionHook hook) {
        hooks.remove(hook);
        log.info("Unregistered tool execution hook: {}", hook.getClass().getSimpleName());
    }

    public void notifyBeforeUse(Tool tool, Map<String, Object> params) {
        for (ToolExecutionHook hook : hooks) {
            try {
                hook.beforeToolUse(tool, params);
            } catch (Exception e) {
                log.warn("Hook beforeToolUse failed: {}", e.getMessage());
            }
        }
    }

    public void notifyAfterUse(Tool tool, Object result, long durationMs) {
        for (ToolExecutionHook hook : hooks) {
            try {
                hook.afterToolUse(tool, result, durationMs);
            } catch (Exception e) {
                log.warn("Hook afterToolUse failed: {}", e.getMessage());
            }
        }
    }

    public void notifyError(Tool tool, Exception e) {
        for (ToolExecutionHook hook : hooks) {
            try {
                hook.onToolError(tool, e);
            } catch (Exception ex) {
                log.warn("Hook onToolError failed: {}", ex.getMessage());
            }
        }
    }

    public int getHookCount() {
        return hooks.size();
    }
}
