package com.aiagent.core.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class McpClient implements AutoCloseable {
    private final Process process;
    private final BufferedReader reader;
    private final OutputStreamWriter writer;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AtomicInteger requestId = new AtomicInteger(0);
    private final Map<String, McpMessage> pendingRequests = new ConcurrentHashMap<>();
    private final List<McpTool> registeredTools = new ArrayList<>();
    private final Map<String, McpResource> resources = new ConcurrentHashMap<>();

    public McpClient(String command, String[] args) throws Exception {
        ProcessBuilder pb = new ProcessBuilder();
        pb.command(command);
        if (args != null) {
            pb.command().addAll(Arrays.asList(args));
        }
        this.process = pb.start();
        this.reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        this.writer = new OutputStreamWriter(process.getOutputStream());

        startMessageListener();
        initializeClient();
    }

    private void startMessageListener() {
        new Thread(() -> {
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    processMessage(line);
                }
            } catch (Exception e) {
                log.error("Error reading MCP messages", e);
            }
        }).start();
    }

    private void initializeClient() throws Exception {
        sendRequest("initialize", Map.of(
            "protocolVersion", "2024-11-05",
            "capabilities", Map.of(),
            "clientInfo", Map.of(
                "name", "ai-agent-platform",
                "version", "1.0.0"
            )
        ));

        ListToolsResponse toolsResp = (ListToolsResponse) sendRequest("tools/list", Map.of());
        if (toolsResp != null && toolsResp.tools != null) {
            registeredTools.addAll(toolsResp.tools);
        }
    }

    public Object sendRequest(String method, Map<String, Object> params) throws Exception {
        String id = String.valueOf(requestId.incrementAndGet());
        McpMessage req = McpMessage.builder()
            .jsonrpc("2.0")
            .id(id)
            .method(method)
            .params(params)
            .build();
        
        String json = objectMapper.writeValueAsString(req);
        writer.write(json + "\n");
        writer.flush();
        
        synchronized (pendingRequests) {
            long timeout = System.currentTimeMillis() + 30000;
            while (!pendingRequests.containsKey(id) && System.currentTimeMillis() < timeout) {
                pendingRequests.wait(100);
            }
        }
        
        McpMessage resp = pendingRequests.remove(id);
        if (resp == null) {
            throw new RuntimeException("Request timeout");
        }
        if (resp.getError() != null) {
            throw new RuntimeException("MCP error: " + resp.getError().getMessage());
        }
        return resp.getResult();
    }

    private void processMessage(String line) {
        try {
            McpMessage msg = objectMapper.readValue(line, McpMessage.class);
            if (msg.getId() != null && pendingRequests.containsKey(msg.getId())) {
                synchronized (pendingRequests) {
                    pendingRequests.put(msg.getId(), msg);
                    pendingRequests.notifyAll();
                }
            }
        } catch (Exception e) {
            log.error("Error processing MCP message: {}", line, e);
        }
    }

    public List<McpTool> getTools() {
        return new ArrayList<>(registeredTools);
    }

    public Object callTool(String name, Map<String, Object> arguments) throws Exception {
        Map<String, Object> params = Map.of(
            "name", name,
            "arguments", arguments
        );
        return sendRequest("tools/call", params);
    }

    @Override
    public void close() {
        try {
            if (process != null) {
                process.destroy();
            }
            if (reader != null) {
                reader.close();
            }
            if (writer != null) {
                writer.close();
            }
        } catch (Exception e) {
            log.error("Error closing MCP client", e);
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ListToolsResponse {
        private List<McpTool> tools;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class McpResource {
        private String uri;
        private String name;
        private String description;
        private String mimeType;
    }
}
