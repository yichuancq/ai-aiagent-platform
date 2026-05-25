package com.aiagent.llm.openai;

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
public class OpenAIProvider implements LLMProvider {

    private static final String DEFAULT_BASE_URL = "https://api.openai.com/v1";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final String apiKey;
    private final String baseUrl;
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OpenAIProvider(String apiKey) {
        this(apiKey, DEFAULT_BASE_URL);
    }

    public OpenAIProvider(String apiKey, String baseUrl) {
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
        return "OpenAI";
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        try {
            OpenAIChatRequest openAIRequest = convertToOpenAIRequest(request);
            String jsonBody = objectMapper.writeValueAsString(openAIRequest);

            Request httpRequest = new Request.Builder()
                    .url(baseUrl + "/chat/completions")
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(jsonBody, JSON))
                    .build();

            try (Response response = httpClient.newCall(httpRequest).execute()) {
                if (!response.isSuccessful()) {
                    throw new IOException("Unexpected code " + response);
                }
                String responseBody = response.body().string();
                OpenAIChatResponse openAIResponse = objectMapper.readValue(responseBody, OpenAIChatResponse.class);
                return convertToChatResponse(openAIResponse);
            }
        } catch (Exception e) {
            log.error("OpenAI chat request failed", e);
            throw new RuntimeException("OpenAI chat request failed", e);
        }
    }

    private OpenAIChatRequest convertToOpenAIRequest(ChatRequest request) {
        List<OpenAIChatRequest.Message> messages = new ArrayList<>();
        for (Message msg : request.getMessages()) {
            messages.add(convertMessage(msg));
        }

        List<OpenAIChatRequest.Tool> tools = null;
        if (request.getTools() != null && !request.getTools().isEmpty()) {
            tools = new ArrayList<>();
            for (ToolDefinition tool : request.getTools()) {
                tools.add(convertTool(tool));
            }
        }

        return OpenAIChatRequest.builder()
                .model(request.getModel())
                .messages(messages)
                .temperature(request.getTemperature())
                .topP(request.getTopP())
                .maxTokens(request.getMaxTokens())
                .tools(tools)
                .toolChoice(request.getToolChoice())
                .stream(request.getStream())
                .build();
    }

    private OpenAIChatRequest.Message convertMessage(Message msg) {
        OpenAIChatRequest.Message.MessageBuilder builder = OpenAIChatRequest.Message.builder()
                .role(msg.getRole().name().toLowerCase());

        if (msg.getContent() != null) {
            builder.content(msg.getContent());
        }

        if (msg.getToolCalls() != null && !msg.getToolCalls().isEmpty()) {
            List<OpenAIChatRequest.ToolCall> toolCalls = new ArrayList<>();
            for (Message.ToolCall tc : msg.getToolCalls()) {
                toolCalls.add(OpenAIChatRequest.ToolCall.builder()
                        .id(tc.getId())
                        .type(tc.getType())
                        .function(OpenAIChatRequest.FunctionCall.builder()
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

        if (msg.getName() != null) {
            builder.name(msg.getName());
        }

        return builder.build();
    }

    private OpenAIChatRequest.Tool convertTool(ToolDefinition tool) {
        return OpenAIChatRequest.Tool.builder()
                .type(tool.getType())
                .function(OpenAIChatRequest.Function.builder()
                        .name(tool.getFunction().getName())
                        .description(tool.getFunction().getDescription())
                        .parameters(tool.getFunction().getParameters())
                        .build())
                .build();
    }

    private ChatResponse convertToChatResponse(OpenAIChatResponse openAIResponse) {
        List<ChatResponse.Choice> choices = new ArrayList<>();
        for (OpenAIChatResponse.Choice oc : openAIResponse.getChoices()) {
            Message msg = convertOpenAIMessage(oc.getMessage());
            choices.add(ChatResponse.Choice.builder()
                    .index(oc.getIndex())
                    .message(msg)
                    .finishReason(oc.getFinishReason())
                    .build());
        }

        ChatResponse.Usage usage = ChatResponse.Usage.builder()
                .promptTokens(openAIResponse.getUsage().getPromptTokens())
                .completionTokens(openAIResponse.getUsage().getCompletionTokens())
                .totalTokens(openAIResponse.getUsage().getTotalTokens())
                .build();

        return ChatResponse.builder()
                .id(openAIResponse.getId())
                .object(openAIResponse.getObject())
                .created(openAIResponse.getCreated())
                .model(openAIResponse.getModel())
                .choices(choices)
                .usage(usage)
                .build();
    }

    private Message convertOpenAIMessage(OpenAIChatResponse.Message om) {
        List<Message.ToolCall> toolCalls = null;
        if (om.getToolCalls() != null && !om.getToolCalls().isEmpty()) {
            toolCalls = new ArrayList<>();
            for (OpenAIChatResponse.ToolCall otc : om.getToolCalls()) {
                toolCalls.add(Message.ToolCall.builder()
                        .id(otc.getId())
                        .type(otc.getType())
                        .function(Message.FunctionCall.builder()
                                .name(otc.getFunction().getName())
                                .arguments(otc.getFunction().getArguments())
                                .build())
                        .build());
            }
        }

        return Message.builder()
                .role(Message.Role.valueOf(om.getRole().toUpperCase()))
                .content(om.getContent())
                .toolCalls(toolCalls)
                .build();
    }

    @Data
    @Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    private static class OpenAIChatRequest {
        private String model;
        private List<Message> messages;
        private Double temperature;
        private Double topP;
        private Integer maxTokens;
        private List<Tool> tools;
        private Object toolChoice;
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
            private String name;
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
    private static class OpenAIChatResponse {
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
