package com.querypilot.dto;

import java.time.Instant;

public record AuditEntry(
        long id,
        String question,
        String sql,
        boolean allowed,
        int attempts,
        int rowCount,
        long elapsedMs,
        int maskedCells,
        String error,
        Instant createdAt
) {
}
