package com.aiagent.llm.qwen;

import com.aiagent.core.llm.LLMProvider;
import com.aiagent.core.message.ChatRequest;
import com.aiagent.core.message.ChatResponse;
import com.aiagent.core.message.Message;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
public class QwenProvider implements LLMProvider {

    private static final String DEFAULT_BASE_URL = "https://dashscope.aliyuncs.com/api/v1";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final String apiKey;
    private final String baseUrl;
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public QwenProvider(String apiKey) {
        this(apiKey, DEFAULT_BASE_URL);
    }

    public QwenProvider(String apiKey, String baseUrl) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String getProviderName() {
        return "Qwen";
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        try {
            QwenChatRequest qwenRequest = convertToQwenRequest(request);
            String jsonBody = objectMapper.writeValueAsString(qwenRequest);

            Request httpRequest = new Request.Builder()
                    .url(baseUrl + "/services/aigc/text-generation/generation")
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(jsonBody, JSON))
                    .build();

            try (Response response = httpClient.newCall(httpRequest).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "";
                    throw new IOException("Unexpected code " + response + ", body: " + errorBody);
                }
                String responseBody = response.body().string();
                QwenChatResponse qwenResponse = objectMapper.readValue(responseBody, QwenChatResponse.class);
                return convertToChatResponse(qwenResponse, request.getModel());
            }
        } catch (Exception e) {
            log.error("Qwen chat request failed", e);
            throw new RuntimeException("Qwen chat request failed", e);
        }
    }

    private QwenChatRequest convertToQwenRequest(ChatRequest request) {
        List<QwenChatRequest.Message> messages = new ArrayList<>();
        for (Message msg : request.getMessages()) {
            messages.add(convertMessage(msg));
        }

        QwenChatRequest.Input input = QwenChatRequest.Input.builder()
                .messages(messages)
                .build();

        QwenChatRequest.Parameters parameters = QwenChatRequest.Parameters.builder()
                .temperature(request.getTemperature())
                .topP(request.getTopP())
                .maxTokens(request.getMaxTokens())
                .build();

        return QwenChatRequest.builder()
                .model(request.getModel())
                .input(input)
                .parameters(parameters)
                .build();
    }

    private QwenChatRequest.Message convertMessage(Message msg) {
        QwenChatRequest.Message.MessageBuilder builder = QwenChatRequest.Message.builder()
                .role(convertRole(msg.getRole()));

        if (msg.getContent() != null) {
            builder.content(msg.getContent());
        }

        return builder.build();
    }

    private String convertRole(Message.Role role) {
        return switch (role) {
            case SYSTEM -> "system";
            case USER -> "user";
            case ASSISTANT -> "assistant";
            case TOOL -> "tool";
        };
    }

    private ChatResponse convertToChatResponse(QwenChatResponse qwenResponse, String model) {
        Message message = Message.builder()
                .role(Message.Role.ASSISTANT)
                .content(qwenResponse.getOutput().getText())
                .build();

        ChatResponse.Choice choice = ChatResponse.Choice.builder()
                .index(0)
                .message(message)
                .finishReason("stop")
                .build();

        ChatResponse.Usage usage = ChatResponse.Usage.builder()
                .promptTokens(qwenResponse.getUsage().getInputTokens())
                .completionTokens(qwenResponse.getUsage().getOutputTokens())
                .totalTokens(qwenResponse.getUsage().getTotalTokens())
                .build();

        return ChatResponse.builder()
                .id(qwenResponse.getRequestId())
                .object("chat.completion")
                .created(System.currentTimeMillis() / 1000)
                .model(model)
                .choices(List.of(choice))
                .usage(usage)
                .build();
    }

    @Data
    @Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    private static class QwenChatRequest {
        private String model;
        private Input input;
        private Parameters parameters;

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class Input {
            private List<Message> messages;
        }

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class Message {
            private String role;
            private String content;
        }

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class Parameters {
            private Double temperature;
            private Double topP;
            private Integer maxTokens;
        }
    }

    @Data
    @Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    private static class QwenChatResponse {
        private String requestId;
        private Output output;
        private Usage usage;

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class Output {
            private String text;
            private String finishReason;
        }

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class Usage {
            private Integer inputTokens;
            private Integer outputTokens;
            private Integer totalTokens;
        }
    }
}
