-- AI Agent Platform Database Schema
-- MySQL 8.0+

CREATE DATABASE IF NOT EXISTS aiagent DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE aiagent;

-- Agent Execution Log Table
CREATE TABLE IF NOT EXISTS agent_execution_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary Key',
    agent_id VARCHAR(64) NOT NULL COMMENT 'Agent ID',
    session_id VARCHAR(64) COMMENT 'Session ID',
    user_query TEXT COMMENT 'User Query',
    final_answer TEXT COMMENT 'Final Answer',
    success TINYINT(1) DEFAULT 1 COMMENT 'Success Flag',
    duration_ms BIGINT COMMENT 'Execution Duration (ms)',
    token_usage TEXT COMMENT 'Token Usage JSON',
    cost_amount DECIMAL(10, 4) COMMENT 'Cost Amount',
    execution_trace TEXT COMMENT 'Execution Trace JSON',
    decision_steps TEXT COMMENT 'Decision Steps JSON',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT 'Created Time',
    updated_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated Time',
    INDEX idx_agent_id (agent_id),
    INDEX idx_session_id (session_id),
    INDEX idx_created_time (created_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Agent Execution Log';

-- Tool Call Log Table
CREATE TABLE IF NOT EXISTS tool_call_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary Key',
    agent_id VARCHAR(64) NOT NULL COMMENT 'Agent ID',
    session_id VARCHAR(64) COMMENT 'Session ID',
    tool_name VARCHAR(128) NOT NULL COMMENT 'Tool Name',
    params TEXT COMMENT 'Parameters JSON',
    result TEXT COMMENT 'Result JSON',
    success TINYINT(1) DEFAULT 1 COMMENT 'Success Flag',
    error_message TEXT COMMENT 'Error Message',
    duration_ms BIGINT COMMENT 'Duration (ms)',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT 'Created Time',
    INDEX idx_agent_id (agent_id),
    INDEX idx_session_id (session_id),
    INDEX idx_tool_name (tool_name),
    INDEX idx_created_time (created_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Tool Call Log';

-- Decision Log Table
CREATE TABLE IF NOT EXISTS decision_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary Key',
    agent_id VARCHAR(64) NOT NULL COMMENT 'Agent ID',
    session_id VARCHAR(64) COMMENT 'Session ID',
    step VARCHAR(128) COMMENT 'Step Name',
    status VARCHAR(32) COMMENT 'Status',
    reasoning TEXT COMMENT 'Reasoning',
    action TEXT COMMENT 'Action',
    tool_name VARCHAR(128) COMMENT 'Tool Name',
    duration_ms BIGINT COMMENT 'Duration (ms)',
    step_index INT COMMENT 'Step Index',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT 'Created Time',
    INDEX idx_agent_id (agent_id),
    INDEX idx_session_id (session_id),
    INDEX idx_created_time (created_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Decision Log';

-- Vector Memory Table
CREATE TABLE IF NOT EXISTS vector_memory (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'Primary Key',
    memory_id VARCHAR(64) NOT NULL UNIQUE COMMENT 'Memory ID',
    agent_id VARCHAR(64) NOT NULL COMMENT 'Agent ID',
    session_id VARCHAR(64) COMMENT 'Session ID',
    content TEXT COMMENT 'Memory Content',
    embedding TEXT COMMENT 'Embedding Vector JSON',
    memory_type VARCHAR(32) COMMENT 'Memory Type (short/long)',
    importance DOUBLE COMMENT 'Importance Score',
    keywords TEXT COMMENT 'Keywords (comma separated)',
    metadata TEXT COMMENT 'Metadata JSON',
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT 'Created Time',
    updated_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated Time',
    INDEX idx_memory_id (memory_id),
    INDEX idx_agent_id (agent_id),
    INDEX idx_session_id (session_id),
    INDEX idx_memory_type (memory_type),
    INDEX idx_created_time (created_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Vector Memory';
