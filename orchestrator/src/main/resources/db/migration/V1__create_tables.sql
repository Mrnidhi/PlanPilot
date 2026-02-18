-- V1: core tables for the orchestrator

CREATE TABLE workflows (
    workflow_id     VARCHAR(36) PRIMARY KEY,
    workflow_name   VARCHAR(100) NOT NULL,
    definition_yaml TEXT NOT NULL,
    current_state   ENUM('PENDING','VALIDATING','RUNNING','PAUSED',
                         'FAILED','RETRYING','COMPLETED','CANCELLED') NOT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    completed_at    TIMESTAMP NULL,
    retry_count     INT DEFAULT 0,
    max_retries     INT DEFAULT 3,
    error_message   TEXT NULL,
    INDEX idx_state (current_state),
    INDEX idx_created (created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE workflow_tasks (
    task_id         VARCHAR(36) PRIMARY KEY,
    workflow_id     VARCHAR(36) NOT NULL,
    task_name       VARCHAR(100) NOT NULL,
    agent_type      VARCHAR(50) NOT NULL,
    task_state      ENUM('PENDING','RUNNING','COMPLETED','FAILED','SKIPPED') NOT NULL DEFAULT 'PENDING',
    input_data      JSON,
    output_data     JSON,
    started_at      TIMESTAMP NULL,
    completed_at    TIMESTAMP NULL,
    execution_ms    BIGINT NULL,
    error_message   TEXT NULL,
    depends_on      JSON,
    FOREIGN KEY (workflow_id) REFERENCES workflows(workflow_id) ON DELETE CASCADE,
    INDEX idx_workflow_state (workflow_id, task_state),
    INDEX idx_agent_type (agent_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE agent_telemetry (
    telemetry_id    BIGINT AUTO_INCREMENT PRIMARY KEY,
    agent_id        VARCHAR(50) NOT NULL,
    task_id         VARCHAR(36),
    metric_type     VARCHAR(50) NOT NULL,
    metric_value    DOUBLE NOT NULL,
    metadata        JSON,
    recorded_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (task_id) REFERENCES workflow_tasks(task_id) ON DELETE SET NULL,
    INDEX idx_agent_time (agent_id, recorded_at DESC),
    INDEX idx_metric_type (metric_type, recorded_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE workflow_checkpoints (
    checkpoint_id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    workflow_id     VARCHAR(36) NOT NULL,
    checkpoint_data JSON NOT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (workflow_id) REFERENCES workflows(workflow_id) ON DELETE CASCADE,
    INDEX idx_workflow_checkpoint (workflow_id, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
