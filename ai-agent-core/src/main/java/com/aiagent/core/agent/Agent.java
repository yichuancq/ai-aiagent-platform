package com.aiagent.core.agent;

import com.aiagent.core.message.Message;

import java.util.List;

public interface Agent {

    String getName();

    String getSystemPrompt();

    AgentResponse execute(AgentContext context, List<Message> messages);

    interface AgentResponse {
        String getContent();
        List<Message> getMessages();
        boolean isComplete();
    }
}
