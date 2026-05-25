package com.aiagent.core.multiagent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentMessage {
    private String id;
    private String senderId;
    private String receiverId;
    private String type;
    private String content;
    private Map<String, Object> metadata;
    private long timestamp;
    private boolean urgent;

    public static AgentMessage createRequest(String senderId, String receiverId, String content) {
        return AgentMessage.builder()
            .id(generateId())
            .senderId(senderId)
            .receiverId(receiverId)
            .type("request")
            .content(content)
            .timestamp(System.currentTimeMillis())
            .urgent(false)
            .build();
    }

    public static AgentMessage createResponse(String senderId, String receiverId, String content) {
        return AgentMessage.builder()
            .id(generateId())
            .senderId(senderId)
            .receiverId(receiverId)
            .type("response")
            .content(content)
            .timestamp(System.currentTimeMillis())
            .urgent(false)
            .build();
    }

    private static String generateId() {
        return "msg-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }
}
