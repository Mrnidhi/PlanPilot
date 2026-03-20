package com.soc.orchestrator.persistence;

import com.soc.orchestrator.state.WorkflowState;
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// DAO for workflows and tasks.
// all queries use PreparedStatement -- no string concatenation, no sql injection.
public class WorkflowRepository {
    private static final Logger log = LoggerFactory.getLogger(WorkflowRepository.class);
    private final DataSource dataSource;

    public WorkflowRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void createWorkflow(String workflowId, String name, String definitionYaml) throws SQLException {
        String sql = "INSERT INTO workflows (workflow_id, workflow_name, definition_yaml, current_state) VALUES (?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, workflowId);
            ps.setString(2, name);
            ps.setString(3, definitionYaml);
            ps.setString(4, WorkflowState.PENDING.name());
            ps.executeUpdate();
        }
    }

    public void updateState(String workflowId, WorkflowState state) throws SQLException {
        String sql = "UPDATE workflows SET current_state = ?, updated_at = CURRENT_TIMESTAMP WHERE workflow_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, state.name());
            ps.setString(2, workflowId);
            ps.executeUpdate();
        }
    }

    public void saveCheckpoint(String workflowId, String checkpointJson) throws SQLException {
        // atomic: update state + insert checkpoint in one transaction
        String updateSql = "UPDATE workflows SET updated_at = CURRENT_TIMESTAMP WHERE workflow_id = ?";
        String insertSql = "INSERT INTO workflow_checkpoints (workflow_id, checkpoint_data) VALUES (?, ?)";

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, workflowId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setString(1, workflowId);
                    ps.setString(2, checkpointJson);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    // on startup: find workflows that crashed mid-execution
    // if they haven't been updated in 5+ minutes while still RUNNING,
    // they're probably crash victims
    public List<Map<String, String>> recoverCrashedWorkflows() throws SQLException {
        String sql = """
            SELECT w.workflow_id, w.workflow_name, w.current_state,
                   wc.checkpoint_data
            FROM workflows w
            LEFT JOIN workflow_checkpoints wc ON w.workflow_id = wc.workflow_id
                AND wc.created_at = (
                    SELECT MAX(created_at) FROM workflow_checkpoints
                    WHERE workflow_id = w.workflow_id
                )
            WHERE w.current_state = 'RUNNING'
            AND w.updated_at < NOW() - INTERVAL 5 MINUTE
            """;

        List<Map<String, String>> crashed = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, String> entry = new HashMap<>();
                entry.put("workflow_id", rs.getString("workflow_id"));
                entry.put("workflow_name", rs.getString("workflow_name"));
                entry.put("checkpoint", rs.getString("checkpoint_data"));
                crashed.add(entry);
            }
        }
        return crashed;
    }

    public void recordTaskCompletion(String taskId, String workflowId, String agentType,
                                      long executionMs, String outputJson) throws SQLException {
        String sql = """
            INSERT INTO workflow_tasks (task_id, workflow_id, task_name, agent_type,
                task_state, execution_ms, output_data, started_at, completed_at)
            VALUES (?, ?, ?, ?, 'COMPLETED', ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON DUPLICATE KEY UPDATE
                task_state = 'COMPLETED', execution_ms = ?, output_data = ?,
                completed_at = CURRENT_TIMESTAMP
            """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, taskId);
            ps.setString(2, workflowId);
            ps.setString(3, taskId);
            ps.setString(4, agentType);
            ps.setLong(5, executionMs);
            ps.setString(6, outputJson);
            ps.setLong(7, executionMs);
            ps.setString(8, outputJson);
            ps.executeUpdate();
        }
    }
}
