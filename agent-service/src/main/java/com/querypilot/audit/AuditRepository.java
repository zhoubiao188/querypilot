package com.querypilot.audit;

import com.querypilot.dto.AuditEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
public class AuditRepository {

    private static final Logger log = LoggerFactory.getLogger(AuditRepository.class);

    private final JdbcTemplate adminJdbcTemplate;

    public AuditRepository(JdbcTemplate adminJdbcTemplate) {
        this.adminJdbcTemplate = adminJdbcTemplate;
    }

    /**
     * 审计写入失败不能影响用户查询，所以这里兜住异常只记日志。
     */
    public void save(String question, String sql, boolean allowed, int attempts,
                     int rowCount, long elapsedMs, int maskedCells, String error) {
        try {
            adminJdbcTemplate.update("""
                            INSERT INTO query_audit
                            (question, sql_text, allowed, attempts, row_count, elapsed_ms, masked_cells, error_text, created_at)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """,
                    question, sql == null ? "" : sql, allowed, attempts, rowCount, elapsedMs,
                    maskedCells, error, Timestamp.from(Instant.now()));
        } catch (Exception ex) {
            log.warn("审计写入失败: {}", ex.getMessage());
        }
    }

    public List<AuditEntry> recent(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return adminJdbcTemplate.query("""
                        SELECT id, question, sql_text, allowed, attempts, row_count,
                               elapsed_ms, masked_cells, error_text, created_at
                        FROM query_audit
                        ORDER BY id DESC
                        LIMIT %d
                        """.formatted(safeLimit),
                (rs, rowNum) -> new AuditEntry(
                        rs.getLong("id"),
                        rs.getString("question"),
                        rs.getString("sql_text"),
                        rs.getBoolean("allowed"),
                        rs.getInt("attempts"),
                        rs.getInt("row_count"),
                        rs.getLong("elapsed_ms"),
                        rs.getInt("masked_cells"),
                        rs.getString("error_text"),
                        rs.getTimestamp("created_at").toInstant()));
    }
}
