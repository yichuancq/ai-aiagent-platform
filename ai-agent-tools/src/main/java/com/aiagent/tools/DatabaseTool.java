package com.aiagent.tools;

import com.aiagent.core.message.ToolDefinition;
import lombok.Builder;
import lombok.extern.slf4j.Slf4j;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class DatabaseTool extends BaseTool {

    private final String jdbcUrl;
    private final String username;
    private final String password;

    @Builder
    public DatabaseTool(String jdbcUrl, String username, String password) {
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
    }

    @Override
    public String getName() {
        return "database";
    }

    @Override
    public String getDescription() {
        return "Execute SQL queries and updates on a database";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> properties = new HashMap<>();
        properties.put("operation", createProperty("string", "Operation type: QUERY, UPDATE"));
        properties.put("sql", createProperty("string", "SQL statement to execute"));
        properties.put("params", createProperty("array", "Parameters for the SQL statement"));

        return createFunctionDefinition(getName(), getDescription(), 
                createParameters(properties, "operation", "sql"));
    }

    @Override
    public Object execute(Map<String, Object> arguments) {
        String operation = (String) arguments.get("operation");
        String sql = (String) arguments.get("sql");
        List<Object> params = (List<Object>) arguments.get("params");

        log.info("Database operation: {} with SQL: {}", operation, sql);

        Map<String, Object> result = new HashMap<>();

        try (Connection conn = getConnection()) {
            switch (operation.toUpperCase()) {
                case "QUERY":
                    result = executeQuery(conn, sql, params);
                    break;
                case "UPDATE":
                    result = executeUpdate(conn, sql, params);
                    break;
                default:
                    result.put("success", false);
                    result.put("error", "Unknown operation: " + operation);
            }
        } catch (Exception e) {
            log.error("Database operation failed", e);
            result.put("success", false);
            result.put("error", e.getMessage());
        }

        return result;
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, username, password);
    }

    private Map<String, Object> executeQuery(Connection conn, String sql, List<Object> params) throws SQLException {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> rows = new ArrayList<>();

        try (PreparedStatement stmt = prepareStatement(conn, sql, params);
             ResultSet rs = stmt.executeQuery()) {

            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    row.put(metaData.getColumnName(i), rs.getObject(i));
                }
                rows.add(row);
            }

            result.put("success", true);
            result.put("rows", rows);
            result.put("count", rows.size());
        }

        return result;
    }

    private Map<String, Object> executeUpdate(Connection conn, String sql, List<Object> params) throws SQLException {
        Map<String, Object> result = new HashMap<>();

        try (PreparedStatement stmt = prepareStatement(conn, sql, params)) {
            int affectedRows = stmt.executeUpdate();

            result.put("success", true);
            result.put("affectedRows", affectedRows);
        }

        return result;
    }

    private PreparedStatement prepareStatement(Connection conn, String sql, List<Object> params) throws SQLException {
        PreparedStatement stmt = conn.prepareStatement(sql);
        if (params != null) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
        }
        return stmt;
    }
}
