package com.aiagent.llm.zhipu;

import com.aiagent.core.llm.LLMProvider;
import com.aiagent.core.message.ChatRequest;
import com.aiagent.core.message.ChatResponse;
import com.aiagent.core.message.Message;
import com.aiagent.core.message.ToolDefinition;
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
public class ZhipuProvider implements LLMProvider {

    private static final String DEFAULT_BASE_URL = "https://open.bigmodel.cn/api/paas/v4";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final String apiKey;
    private final String baseUrl;
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public ZhipuProvider(String apiKey) {
        this(apiKey, DEFAULT_BASE_URL);
    }

    public ZhipuProvider(String apiKey, String baseUrl) {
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
        return "Zhipu";
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        try {
            ZhipuChatRequest zhipuRequest = convertToZhipuRequest(request);
            String jsonBody = objectMapper.writeValueAsString(zhipuRequest);

            Request httpRequest = new Request.Builder()
                    .url(baseUrl + "/chat/completions")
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
                ZhipuChatResponse zhipuResponse = objectMapper.readValue(responseBody, ZhipuChatResponse.class);
                return convertToChatResponse(zhipuResponse);
            }
        } catch (Exception e) {
            log.error("Zhipu chat request failed", e);
            throw new RuntimeException("Zhipu chat request failed", e);
        }
    }

    private ZhipuChatRequest convertToZhipuRequest(ChatRequest request) {
        List<ZhipuChatRequest.Message> messages = new ArrayList<>();
        for (Message msg : request.getMessages()) {
            messages.add(convertMessage(msg));
        }

        List<ZhipuChatRequest.Tool> tools = null;
        if (request.getTools() != null && !request.getTools().isEmpty()) {
            tools = new ArrayList<>();
            for (ToolDefinition tool : request.getTools()) {
                tools.add(convertTool(tool));
            }
        }

        return ZhipuChatRequest.builder()
                .model(request.getModel())
                .messages(messages)
                .temperature(request.getTemperature())
                .topP(request.getTopP())
                .maxTokens(request.getMaxTokens())
                .tools(tools)
                .stream(request.getStream())
                .build();
    }

    private ZhipuChatRequest.Message convertMessage(Message msg) {
        ZhipuChatRequest.Message.MessageBuilder builder = ZhipuChatRequest.Message.builder()
                .role(msg.getRole().name().toLowerCase());

        if (msg.getContent() != null) {
            builder.content(msg.getContent());
        }

        if (msg.getToolCalls() != null && !msg.getToolCalls().isEmpty()) {
            List<ZhipuChatRequest.ToolCall> toolCalls = new ArrayList<>();
            for (Message.ToolCall tc : msg.getToolCalls()) {
                toolCalls.add(ZhipuChatRequest.ToolCall.builder()
                        .id(tc.getId())
                        .type(tc.getType())
                        .function(ZhipuChatRequest.FunctionCall.builder()
                                .name(tc.getFunction().getName())
                                .arguments(tc.getFunction().getArguments())
                                .build())
                        .build());
            }
            builder.toolCalls(toolCalls);
        }

        if (msg.getToolCallId() != null) {
            builder.toolCallId(msg.getToolCallId());
        }

        return builder.build();
    }

    private ZhipuChatRequest.Tool convertTool(ToolDefinition tool) {
        return ZhipuChatRequest.Tool.builder()
                .type(tool.getType())
                .function(ZhipuChatRequest.Function.builder()
                        .name(tool.getFunction().getName())
                        .description(tool.getFunction().getDescription())
                        .parameters(tool.getFunction().getParameters())
                        .build())
                .build();
    }

    private ChatResponse convertToChatResponse(ZhipuChatResponse zhipuResponse) {
        List<ChatResponse.Choice> choices = new ArrayList<>();
        for (ZhipuChatResponse.Choice zc : zhipuResponse.getChoices()) {
            Message msg = convertZhipuMessage(zc.getMessage());
            choices.add(ChatResponse.Choice.builder()
                    .index(zc.getIndex())
                    .message(msg)
                    .finishReason(zc.getFinishReason())
                    .build());
        }

        ChatResponse.Usage usage = ChatResponse.Usage.builder()
                .promptTokens(zhipuResponse.getUsage().getPromptTokens())
                .completionTokens(zhipuResponse.getUsage().getCompletionTokens())
                .totalTokens(zhipuResponse.getUsage().getTotalTokens())
                .build();

        return ChatResponse.builder()
                .id(zhipuResponse.getId())
                .object(zhipuResponse.getObject())
                .created(zhipuResponse.getCreated())
                .model(zhipuResponse.getModel())
                .choices(choices)
                .usage(usage)
                .build();
    }

    private Message convertZhipuMessage(ZhipuChatResponse.Message zm) {
        List<Message.ToolCall> toolCalls = null;
        if (zm.getToolCalls() != null && !zm.getToolCalls().isEmpty()) {
            toolCalls = new ArrayList<>();
            for (ZhipuChatResponse.ToolCall ztc : zm.getToolCalls()) {
                toolCalls.add(Message.ToolCall.builder()
                        .id(ztc.getId())
                        .type(ztc.getType())
                        .function(Message.FunctionCall.builder()
                                .name(ztc.getFunction().getName())
                                .arguments(ztc.getFunction().getArguments())
                                .build())
                        .build());
            }
        }

        return Message.builder()
                .role(Message.Role.valueOf(zm.getRole().toUpperCase()))
                .content(zm.getContent())
                .toolCalls(toolCalls)
                .build();
    }

    @Data
    @Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    private static class ZhipuChatRequest {
        private String model;
        private List<Message> messages;
        private Double temperature;
        private Double topP;
        private Integer maxTokens;
        private List<Tool> tools;
        private Boolean stream;

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class Message {
            private String role;
            private String content;
            private List<ToolCall> toolCalls;
            private String toolCallId;
        }

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class ToolCall {
            private String id;
            private String type;
            private FunctionCall function;
        }

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class FunctionCall {
            private String name;
            private String arguments;
        }

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class Tool {
            private String type;
            private Function function;
        }

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class Function {
            private String name;
            private String description;
            private Object parameters;
        }
    }

    @Data
    @Builder
    @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
    private static class ZhipuChatResponse {
        private String id;
        private String object;
        private Long created;
        private String model;
        private List<Choice> choices;
        private Usage usage;

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class Choice {
            private Integer index;
            private Message message;
            private String finishReason;
        }

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class Message {
            private String role;
            private String content;
            private List<ToolCall> toolCalls;
        }

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class ToolCall {
            private String id;
            private String type;
            private FunctionCall function;
        }

        @Data
        @Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class FunctionCall {
            private String name;
            private String arguments;
        }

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
}
