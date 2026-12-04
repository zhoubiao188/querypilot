package com.querypilot.dto;

import java.util.List;
import java.util.Map;

public record QueryRows(
        List<ColumnMeta> columns,
        List<Map<String, Object>> rows,
        int rowCount,
        boolean truncated,
        List<String> maskedColumns,
        int maskedCells,
        long elapsedMs
) {
}
