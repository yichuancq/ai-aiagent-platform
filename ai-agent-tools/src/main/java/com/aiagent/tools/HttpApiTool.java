package com.aiagent.tools;

import com.aiagent.core.message.ToolDefinition;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Builder;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
public class HttpApiTool extends BaseTool {

    private static final MediaType JSON_TYPE = MediaType.get("application/json; charset=utf-8");
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private final Map<String, String> defaultHeaders;

    @Builder
    public HttpApiTool(String baseUrl, Map<String, String> defaultHeaders) {
        this.baseUrl = baseUrl;
        this.defaultHeaders = defaultHeaders != null ? defaultHeaders : new HashMap<>();
        this.objectMapper = new ObjectMapper();
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    @Override
    public String getName() {
        return "http_api";
    }

    @Override
    public String getDescription() {
        return "Make HTTP API calls to external services";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> properties = new HashMap<>();
        properties.put("method", createProperty("string", "HTTP method (GET, POST, PUT, DELETE)"));
        properties.put("path", createProperty("string", "API path (will be appended to base URL)"));
        properties.put("body", createProperty("string", "Request body (JSON)"));
        properties.put("headers", createProperty("object", "Additional headers"));
        properties.put("queryParams", createProperty("object", "Query parameters"));

        return createFunctionDefinition(getName(), getDescription(), 
                createParameters(properties, "method", "path"));
    }

    @Override
    public Object execute(Map<String, Object> arguments) {
        try {
            String method = (String) arguments.get("method");
            String path = (String) arguments.get("path");
            String body = (String) arguments.get("body");
            Map<String, Object> headers = (Map<String, Object>) arguments.get("headers");
            Map<String, Object> queryParams = (Map<String, Object>) arguments.get("queryParams");

            String url = buildUrl(path, queryParams);
            Request request = buildRequest(method, url, body, headers);

            log.info("Making HTTP request: {} {}", method, url);

            try (Response response = httpClient.newCall(request).execute()) {
                String responseBody = response.body() != null ? response.body().string() : "";

                Map<String, Object> result = new HashMap<>();
                result.put("success", response.isSuccessful());
                result.put("statusCode", response.code());
                result.put("body", responseBody);
                result.put("headers", extractHeaders(response));

                return result;
            }
        } catch (Exception e) {
            log.error("HTTP API call failed", e);
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return error;
        }
    }

    private String buildUrl(String path, Map<String, Object> queryParams) {
        StringBuilder url = new StringBuilder(baseUrl != null ? baseUrl : "");
        
        // 构建路径
        if (path != null && !path.isEmpty()) {
            // 确保正确的路径分隔符
            if (!path.startsWith("/") && url.length() > 0 && !url.toString().endsWith("/")) {
                url.append("/");
            }
            url.append(path);
        }

        // 构建查询参数
        if (queryParams != null && !queryParams.isEmpty()) {
            url.append("?");
            boolean first = true;
            for (Map.Entry<String, Object> entry : queryParams.entrySet()) {
                if (!first) {
                    url.append("&");
                }
                try {
                    String key = URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8.name());
                    String value = entry.getValue() != null ? 
                        URLEncoder.encode(String.valueOf(entry.getValue()), StandardCharsets.UTF_8.name()) : "";
                    url.append(key).append("=").append(value);
                } catch (UnsupportedEncodingException e) {
                    // 不应该发生，UTF-8 是标准编码
                    log.warn("Failed to encode URL parameter", e);
                    url.append(entry.getKey()).append("=").append(entry.getValue());
                }
                first = false;
            }
        }

        return url.toString();
    }

    private Request buildRequest(String method, String url, String body, Map<String, Object> headers) {
        Request.Builder builder = new Request.Builder().url(url);

        // 添加请求头
        Map<String, String> allHeaders = new HashMap<>(defaultHeaders != null ? defaultHeaders : new HashMap<>());
        if (headers != null) {
            for (Map.Entry<String, Object> entry : headers.entrySet()) {
                String value = entry.getValue() != null ? String.valueOf(entry.getValue()) : "";
                allHeaders.put(entry.getKey(), value);
            }
        }
        for (Map.Entry<String, String> entry : allHeaders.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                builder.addHeader(entry.getKey(), entry.getValue());
            }
        }

        // 构建请求体
        RequestBody requestBody = null;
        if (body != null && !body.isEmpty()) {
            requestBody = RequestBody.create(body, JSON_TYPE);
        }

        // 根据 HTTP 方法构建请求
        String httpMethod = method != null ? method.toUpperCase() : "GET";
        switch (httpMethod) {
            case "POST":
                builder.post(requestBody != null ? requestBody : RequestBody.create("", JSON_TYPE));
                break;
            case "PUT":
                builder.put(requestBody != null ? requestBody : RequestBody.create("", JSON_TYPE));
                break;
            case "DELETE":
                if (requestBody != null) {
                    builder.delete(requestBody);
                } else {
                    builder.delete();
                }
                break;
            case "PATCH":
                builder.patch(requestBody != null ? requestBody : RequestBody.create("", JSON_TYPE));
                break;
            case "HEAD":
                builder.head();
                break;
            case "GET":
            default:
                builder.get();
                break;
        }

        return builder.build();
    }

    private Map<String, String> extractHeaders(Response response) {
        Map<String, String> headers = new HashMap<>();
        for (String name : response.headers().names()) {
            headers.put(name, response.headers().get(name));
        }
        return headers;
    }
}
