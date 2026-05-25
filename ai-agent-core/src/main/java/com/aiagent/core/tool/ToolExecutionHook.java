package com.aiagent.core.tool;

import java.util.Map;

public interface ToolExecutionHook {
    void beforeToolUse(Tool tool, Map<String, Object> params);
    void afterToolUse(Tool tool, Object result, long durationMs);
    void onToolError(Tool tool, Exception e);
}
