package com.aiagent.tools;

import com.aiagent.core.message.ToolDefinition;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class FileTool extends BaseTool {

    private final String baseDirectory;

    public FileTool(String baseDirectory) {
        this.baseDirectory = baseDirectory != null ? baseDirectory : System.getProperty("user.dir");
    }

    public FileTool() {
        this(null);
    }

    @Override
    public String getName() {
        return "file_operation";
    }

    @Override
    public String getDescription() {
        return "Perform file operations: read, write, list, delete";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> properties = new HashMap<>();
        properties.put("operation", createProperty("string", "Operation type: READ, WRITE, LIST, DELETE"));
        properties.put("path", createProperty("string", "File or directory path"));
        properties.put("content", createProperty("string", "Content to write (for WRITE operation)"));
        properties.put("append", createProperty("boolean", "Whether to append content (for WRITE operation)"));

        return createFunctionDefinition(getName(), getDescription(), 
                createParameters(properties, "operation", "path"));
    }

    @Override
    public Object execute(Map<String, Object> arguments) {
        String operation = (String) arguments.get("operation");
        String path = (String) arguments.get("path");

        Path fullPath = Paths.get(baseDirectory, path);
        log.info("File operation: {} on {}", operation, fullPath);

        Map<String, Object> result = new HashMap<>();

        try {
            switch (operation.toUpperCase()) {
                case "READ":
                    result = readFile(fullPath);
                    break;
                case "WRITE":
                    String content = (String) arguments.get("content");
                    Boolean append = (Boolean) arguments.get("append");
                    result = writeFile(fullPath, content, append != null && append);
                    break;
                case "LIST":
                    result = listDirectory(fullPath);
                    break;
                case "DELETE":
                    result = deleteFile(fullPath);
                    break;
                default:
                    result.put("success", false);
                    result.put("error", "Unknown operation: " + operation);
            }
        } catch (Exception e) {
            log.error("File operation failed", e);
            result.put("success", false);
            result.put("error", e.getMessage());
        }

        return result;
    }

    private Map<String, Object> readFile(Path path) throws IOException {
        Map<String, Object> result = new HashMap<>();
        if (Files.exists(path)) {
            String content = Files.readString(path);
            result.put("success", true);
            result.put("content", content);
            result.put("size", Files.size(path));
            result.put("lastModified", Files.getLastModifiedTime(path).toString());
        } else {
            result.put("success", false);
            result.put("error", "File not found: " + path);
        }
        return result;
    }

    private Map<String, Object> writeFile(Path path, String content, boolean append) throws IOException {
        Map<String, Object> result = new HashMap<>();
        Files.createDirectories(path.getParent());
        if (append) {
            Files.writeString(path, content, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } else {
            Files.writeString(path, content, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        }
        result.put("success", true);
        result.put("path", path.toString());
        result.put("size", Files.size(path));
        return result;
    }

    private Map<String, Object> listDirectory(Path path) throws IOException {
        Map<String, Object> result = new HashMap<>();
        if (Files.exists(path) && Files.isDirectory(path)) {
            List<Map<String, Object>> files = new java.util.ArrayList<>();
            Files.list(path).forEach(p -> {
                Map<String, Object> fileInfo = new HashMap<>();
                fileInfo.put("name", p.getFileName().toString());
                fileInfo.put("isDirectory", Files.isDirectory(p));
                try {
                    fileInfo.put("size", Files.isRegularFile(p) ? Files.size(p) : 0);
                } catch (IOException e) {
                    fileInfo.put("size", 0);
                }
                files.add(fileInfo);
            });
            result.put("success", true);
            result.put("files", files);
            result.put("count", files.size());
        } else {
            result.put("success", false);
            result.put("error", "Directory not found: " + path);
        }
        return result;
    }

    private Map<String, Object> deleteFile(Path path) throws IOException {
        Map<String, Object> result = new HashMap<>();
        if (Files.exists(path)) {
            Files.delete(path);
            result.put("success", true);
            result.put("message", "Deleted: " + path);
        } else {
            result.put("success", false);
            result.put("error", "File not found: " + path);
        }
        return result;
    }
}
