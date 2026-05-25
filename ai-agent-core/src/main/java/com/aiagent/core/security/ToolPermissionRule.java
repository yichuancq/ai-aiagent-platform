package com.aiagent.core.security;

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
public class ToolPermissionRule {
    private String toolName;
    private boolean enabled;
    
    @Builder.Default
    private List<String> allowedPaths = new ArrayList<>();
    
    @Builder.Default
    private List<String> blockedPaths = new ArrayList<>();
    
    @Builder.Default
    private List<String> allowedCommands = new ArrayList<>();
    
    @Builder.Default
    private List<String> blockedCommands = new ArrayList<>();
    
    private boolean requireExplicitApproval;
}
