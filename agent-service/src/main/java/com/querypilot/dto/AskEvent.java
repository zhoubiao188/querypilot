package com.querypilot.dto;

import java.util.Map;

/**
 * SSE 事件协议。前端只需要识别 8 种 type：
 * meta / step / sql / guard / rows / insight / error / done。
 */
public record AskEvent(
        String type,
        String requestId,
        String step,
        String status,
        String title,
        String detail,
        Object data
) {

    public static AskEvent meta(String requestId, Map<String, Object> data) {
        return new AskEvent("meta", requestId, null, null, null, null, data);
    }

    public static AskEvent step(String requestId, String step, String status, String title, String detail) {
        return new AskEvent("step", requestId, step, status, title, detail, null);
    }

    public static AskEvent sql(String requestId, int attempt, String sql, String source, long latencyMs, String note) {
        return new AskEvent("sql", requestId, null, null, null, null, Map.of(
                "attempt", attempt,
                "sql", sql,
                "source", source,
                "latencyMs", latencyMs,
                "note", note == null ? "" : note
        ));
    }

    public static AskEvent guard(String requestId, GuardResult guard) {
        return new AskEvent("guard", requestId, null, null, null, null, guard);
    }

    public static AskEvent rows(String requestId, QueryRows rows) {
        return new AskEvent("rows", requestId, null, null, null, null, rows);
    }

    public static AskEvent insight(String requestId, String text) {
        return new AskEvent("insight", requestId, null, null, null, null, Map.of("text", text));
    }

    public static AskEvent error(String requestId, String message) {
        return new AskEvent("error", requestId, null, null, null, message, null);
    }

    public static AskEvent done(String requestId, Map<String, Object> data) {
        return new AskEvent("done", requestId, null, null, null, null, data);
    }
}
