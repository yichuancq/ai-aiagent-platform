package com.aiagent.core.skill;

import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

@Slf4j
public class PythonScriptExecutor implements SkillExecutor {

    @Override
    public Object execute(Skill skill, Map<String, Object> params) throws Exception {
        String script = (String) skill.getMetadata().get("script");
        StringBuilder command = new StringBuilder("python -c \"");
        command.append(script);
        command.append("\"");
        
        log.info("Executing Python skill: {}", skill.getId());
        
        Process process = Runtime.getRuntime().exec(command.toString());
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
            Map<String, Object> result = new HashMap<>();
            result.put("output", output.toString().trim());
            result.put("success", true);
            return result;
        }
    }

    @Override
    public boolean supports(Skill skill) {
        return "python".equals(skill.getCategory()) || 
               (skill.getMetadata() != null && "python".equals(skill.getMetadata().get("language")));
    }

    @Override
    public String getType() {
        return "python";
    }
}
