package com.aiagent.core.llm;

import com.aiagent.core.message.ChatRequest;
import com.aiagent.core.message.ChatResponse;

public interface LLMProvider {

    String getProviderName();

    ChatResponse chat(ChatRequest request);

    default void streamChat(ChatRequest request, StreamCallback callback) {
        throw new UnsupportedOperationException("Streaming not supported");
    }

    interface StreamCallback {
        void onChunk(ChatResponse chunk);
        void onComplete(ChatResponse response);
        void onError(Throwable error);
    }
}
