package com.querypilot.dto;

public record AgentOutcome(
        boolean success,
        boolean refused,
        String requestId,
        String question,
        String sql,
        GuardResult guard,
        QueryRows rows,
        String insight,
        int attempts,
        long elapsedMs,
        String error
) {
}
