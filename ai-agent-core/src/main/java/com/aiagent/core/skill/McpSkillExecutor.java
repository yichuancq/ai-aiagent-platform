package com.aiagent.core.skill;

import com.aiagent.core.mcp.McpClient;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

@Slf4j
public class McpSkillExecutor implements SkillExecutor {

    private McpClient mcpClient;

    public McpSkillExecutor(McpClient mcpClient) {
        this.mcpClient = mcpClient;
    }

    @Override
    public Object execute(Skill skill, Map<String, Object> params) throws Exception {
        String toolName = (String) skill.getMetadata().get("mcpToolName");
        log.info("Executing MCP skill: {} (tool: {})", skill.getId(), toolName);
        return mcpClient.callTool(toolName, params);
    }

    @Override
    public boolean supports(Skill skill) {
        return skill.getMetadata() != null && skill.getMetadata().containsKey("mcpToolName");
    }

    @Override
    public String getType() {
        return "mcp";
    }
}
