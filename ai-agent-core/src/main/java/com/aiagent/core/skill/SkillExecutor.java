package com.aiagent.core.skill;

import java.util.Map;

public interface SkillExecutor {
    Object execute(Skill skill, Map<String, Object> params) throws Exception;
    boolean supports(Skill skill);
    String getType();
}
