package com.aiagent.core.engine;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class IntentUnderstanding {

    private final List<IntentPattern> patterns = new ArrayList<>();

    public void registerPattern(IntentPattern pattern) {
        patterns.add(pattern);
    }

    public IntentAnalysis analyze(String input) {
        IntentAnalysis analysis = new IntentAnalysis();
        analysis.setOriginalInput(input);

        for (IntentPattern pattern : patterns) {
            if (pattern.matches(input)) {
                analysis.setDetectedIntent(pattern.getIntent());
                analysis.setConfidence(pattern.getConfidence(input));
                analysis.setExtractedEntities(pattern.extractEntities(input));
                analysis.setMatchedPattern(pattern);
                break;
            }
        }

        if (analysis.getDetectedIntent() == null) {
            analysis.setDetectedIntent("UNKNOWN");
            analysis.setConfidence(0.0);
        }

        analysis.setInputType(classifyInputType(input));
        return analysis;
    }

    private InputType classifyInputType(String input) {
        String lowerInput = input.toLowerCase();

        if (lowerInput.matches(".*\\b(help|how|what|why|when|where)\\b.*")) {
            return InputType.QUESTION;
        } else if (lowerInput.matches(".*\\b(please|can you|could you|do you)\\b.*")) {
            return InputType.REQUEST;
        } else if (lowerInput.matches(".*\\b(do|execute|run|perform|start|stop)\\b.*")) {
            return InputType.COMMAND;
        } else if (lowerInput.matches(".*\\b(think|feel|believe|opinion)\\b.*")) {
            return InputType.OPINION;
        } else {
            return InputType.STATEMENT;
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IntentPattern {
        private String intent;
        private List<String> keywords;
        private List<Pattern> regexPatterns;
        private double baseConfidence;
        private List<String> entityPatterns;

        public boolean matches(String input) {
            String lowerInput = input.toLowerCase();

            if (keywords != null) {
                for (String keyword : keywords) {
                    if (lowerInput.contains(keyword.toLowerCase())) {
                        return true;
                    }
                }
            }

            if (regexPatterns != null) {
                for (Pattern pattern : regexPatterns) {
                    if (pattern.matcher(input).find()) {
                        return true;
                    }
                }
            }

            return false;
        }

        public double getConfidence(String input) {
            double confidence = baseConfidence;
            String lowerInput = input.toLowerCase();

            if (keywords != null) {
                for (String keyword : keywords) {
                    if (lowerInput.contains(keyword.toLowerCase())) {
                        confidence += 0.1;
                    }
                }
            }

            return Math.min(confidence, 1.0);
        }

        public Map<String, String> extractEntities(String input) {
            Map<String, String> entities = new HashMap<>();
            if (entityPatterns != null) {
                for (String entityPattern : entityPatterns) {
                    String[] parts = entityPattern.split(":", 2);
                    if (parts.length == 2) {
                        String entityName = parts[0];
                        Pattern pattern = Pattern.compile(parts[1], Pattern.CASE_INSENSITIVE);
                        java.util.regex.Matcher matcher = pattern.matcher(input);
                        if (matcher.find()) {
                            entities.put(entityName, matcher.group(1));
                        }
                    }
                }
            }
            return entities;
        }
    }

    @Data
    public static class IntentAnalysis {
        private String originalInput;
        private String detectedIntent;
        private double confidence;
        private Map<String, String> extractedEntities;
        private IntentPattern matchedPattern;
        private InputType inputType;
    }

    public enum InputType {
        QUESTION,
        REQUEST,
        COMMAND,
        OPINION,
        STATEMENT
    }
}
