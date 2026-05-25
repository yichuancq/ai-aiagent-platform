package com.aiagent.llm.wenxin;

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
public class WenxinProvider implements LLMProvider {

    private static final String DEFAULT_BASE_URL = "https://aip.baidubce.com/rpc/2.0/ai_custom/v1/wenxinworkshop";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final String apiKey;
    private final String secretKey;
    private final String baseUrl;
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private String accessToken;
    private long tokenExpireTime;

    public WenxinProvider(String apiKey, String secretKey) {
        this(apiKey, secretKey, DEFAULT_BASE_URL);
    }

    public WenxinProvider(String apiKey, String secretKey, String baseUrl) {
        this.apiKey = apiKey;
        this.secretKey = secretKey;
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
        return "Wenxin";
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        try {
            ensureAccessToken();

            WenxinChatRequest wenxinRequest = convertToWenxinRequest(request);
            String jsonBody = objectMapper.writeValueAsString(wenxinRequest);

            Request httpRequest = new Request.Builder()
                    .url(baseUrl + "/chat/" + request.getModel() + "?access_token=" + accessToken)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(jsonBody, JSON))
                    .build();

            try (Response response = httpClient.newCall(httpRequest).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "";
                    throw new IOException("Unexpected code " + response + ", body: " + errorBody);
                }
                String responseBody = response.body().string();
                WenxinChatResponse wenxinResponse = objectMapper.readValue(responseBody, WenxinChatResponse.class);
                return convertToChatResponse(wenxinResponse, request.getModel());
            }
        } catch (Exception e) {
            log.error("Wenxin chat request failed", e);
            throw new RuntimeException("Wenxin chat request failed", e);
        }
    }

    private void ensureAccessToken() throws IOException {
        if (accessToken == null || System.currentTimeMillis() > tokenExpireTime) {
            refreshAccessToken();
        }
    }

    private void refreshAccessToken() throws IOException {
        Request request = new Request.Builder()
                .url("https://aip.baidubce.com/oauth/2.0/token?grant_type=client_credentials&client_id=" + apiKey + "&client_secret=" + secretKey)
                .get()
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Failed to get access token");
            }
            String responseBody = response.body().string();
            TokenResponse tokenResponse = objectMapper.readValue(responseBody, TokenResponse.class);
            this.accessToken = tokenResponse.getAccessToken();
            this.tokenExpireTime = System.currentTimeMillis() + (tokenResponse.getExpiresIn() - 300) * 1000L;
        }
    }

    private WenxinChatRequest convertToWenxinRequest(ChatRequest request) {
        List<WenxinChatRequest.Message> messages = new ArrayList<>();
        for (Message msg : request.getMessages()) {
            if (msg.getRole() == Message.Role.SYSTEM) {
                continue;
            }
            messages.add(convertMessage(msg));
        }

        WenxinChatRequest.WenxinChatRequestBuilder builder = WenxinChatRequest.builder()
                .messages(messages);

        if (request.getTemperature() != null) {
            builder.temperature(request.getTemperature().floatValue());
        }
        if (request.getTopP() != null) {
            builder.topP(request.getTopP());
        }

        return builder.build();
    }

    private WenxinChatRequest.Message convertMessage(Message msg) {
        return WenxinChatRequest.Message.builder()
                .role(convertRole(msg.getRole()))
                .content(msg.getContent())
                .build();
    }

    private String convertRole(Message.Role role) {
        return switch (role) {
            case USER -> "user";
            case ASSISTANT -> "assistant";
            case TOOL -> "user";
            default -> "user";
        };
    }

    private ChatResponse convertToChatResponse(WenxinChatResponse wenxinResponse, String model) {
        Message message = Message.builder()
                .role(Message.Role.ASSISTANT)
                .content(wenxinResponse.getResult())
                .build();

        ChatResponse.Choice choice = ChatResponse.Choice.builder()
                .index(0)
                .message(message)
                .finishReason(wenxinResponse.getFinishReason())
                .build();

        ChatResponse.Usage usage = ChatResponse.Usage.builder()
                .promptTokens(wenxinResponse.getUsage().getPromptTokens())
                .completionTokens(wenxinResponse.getUsage().getCompletionTokens())
                .totalTokens(wenxinResponse.getUsage().getTotalTokens())
                .build();

        return ChatResponse.builder()
                .id(wenxinResponse.getId())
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
    private static class WenxinChatRequest {
        private List<Message> messages;
        private Float temperature;
        private Double topP;

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class Message {
            private String role;
            private String content;
        }
    }

    @Data
    @Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    private static class WenxinChatResponse {
        private String id;
        private String object;
        private Long created;
        private String result;
        private String finishReason;
        private Usage usage;

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class Usage {
            private Integer promptTokens;
            private Integer completionTokens;
            private Integer totalTokens;
        }
    }

    @Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    private static class TokenResponse {
        private String accessToken;
        private Integer expiresIn;
    }
}
