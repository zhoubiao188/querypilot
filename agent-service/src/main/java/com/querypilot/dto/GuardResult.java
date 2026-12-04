package com.querypilot.dto;

import java.util.List;

public record GuardResult(
        boolean allowed,
        boolean hardBlock,
        String sql,
        String originalSql,
        List<String> tables,
        int appliedLimit,
        List<GuardCheck> checks,
        List<String> violations
) {
}
