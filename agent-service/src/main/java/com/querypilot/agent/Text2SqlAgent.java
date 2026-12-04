package com.querypilot.agent;

import com.querypilot.audit.AuditRepository;
import com.querypilot.config.AppProperties;
import com.querypilot.dto.AgentOutcome;
import com.querypilot.dto.AskEvent;
import com.querypilot.dto.GuardResult;
import com.querypilot.dto.QueryRows;
import com.querypilot.dto.SchemaCatalog;
import com.querypilot.execute.ReadOnlyQueryExecutor;
import com.querypilot.guard.SqlGuard;
import com.querypilot.llm.DemoInsightWriter;
import com.querypilot.llm.DemoSqlGenerator;
import com.querypilot.llm.InsightWriter;
import com.querypilot.llm.SqlDraft;
import com.querypilot.llm.SqlGenerator;
import com.querypilot.llm.SpringAiInsightWriter;
import com.querypilot.llm.SpringAiSqlGenerator;
import com.querypilot.schema.SchemaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Agent 主循环：读 Schema -> 生成 SQL -> AST 门禁 -> 只读执行 -> 出错回喂 -> 解读结果。
 *
 * <p>这里刻意没有使用 Spring AI 的自动 Tool Calling，而是把每一步显式写出来：
 * 因为 Text-to-SQL 的关键不是“让模型自己跑”，而是让每次生成、每次拒绝、每次重试都能被审计。</p>
 */
@Service
public class Text2SqlAgent {

    private static final Logger log = LoggerFactory.getLogger(Text2SqlAgent.class);

    private final SchemaService schemaService;
    private final SqlGuard sqlGuard;
    private final ReadOnlyQueryExecutor queryExecutor;
    private final AuditRepository auditRepository;
    private final AppProperties properties;
    private final DemoSqlGenerator demoSqlGenerator;
    private final SpringAiSqlGenerator springAiSqlGenerator;
    private final DemoInsightWriter demoInsightWriter;
    private final SpringAiInsightWriter springAiInsightWriter;
    private final String model;

    public Text2SqlAgent(SchemaService schemaService,
                         SqlGuard sqlGuard,
                         ReadOnlyQueryExecutor queryExecutor,
                         AuditRepository auditRepository,
                         AppProperties properties,
                         DemoSqlGenerator demoSqlGenerator,
                         SpringAiSqlGenerator springAiSqlGenerator,
                         DemoInsightWriter demoInsightWriter,
                         SpringAiInsightWriter springAiInsightWriter,
                         @Value("${spring.ai.openai.chat.options.model:unknown}") String model) {
        this.schemaService = schemaService;
        this.sqlGuard = sqlGuard;
        this.queryExecutor = queryExecutor;
        this.auditRepository = auditRepository;
        this.properties = properties;
        this.demoSqlGenerator = demoSqlGenerator;
        this.springAiSqlGenerator = springAiSqlGenerator;
        this.demoInsightWriter = demoInsightWriter;
        this.springAiInsightWriter = springAiInsightWriter;
        this.model = model;
    }

    public AgentOutcome run(String question, Consumer<AskEvent> emit) {
        long start = System.currentTimeMillis();
        String requestId = UUID.randomUUID().toString();
        String mode = properties.isDemoMode() ? "demo" : "live";
        emit.accept(AskEvent.meta(requestId, Map.of(
                "mode", mode,
                "model", properties.isDemoMode() ? "demo-script" : model,
                "maxRows", properties.getMaxRows(),
                "maxAttempts", properties.getMaxAttempts())));

        String sql = "";
        GuardResult lastGuard = null;
        int attempts = 0;
        String lastError = null;

        try {
            emit.accept(AskEvent.step(requestId, "schema", "running", "读取 Schema", "只加载白名单表的元数据"));
            SchemaCatalog catalog = schemaService.catalog();
            String schemaPrompt = schemaService.renderPrompt(catalog);
            long totalRows = catalog.tables().stream().mapToLong(SchemaCatalog.TableSchema::rowCount).sum();
            emit.accept(AskEvent.step(requestId, "schema", "done", "读取 Schema",
                    catalog.tables().size() + " 张表 · " + totalRows + " 行样本 · 已裁剪 Prompt"));

            SqlGenerator generator = properties.isDemoMode() ? demoSqlGenerator : springAiSqlGenerator;
            InsightWriter insightWriter = properties.isDemoMode() ? demoInsightWriter : springAiInsightWriter;
            int maxAttempts = Math.max(1, properties.getMaxAttempts());
            String previousError = null;

            for (int attempt = 1; attempt <= maxAttempts; attempt++) {
                attempts = attempt;
                if (Thread.currentThread().isInterrupted()) {
                    lastError = "请求已取消";
                    break;
                }

                String generateStep = "generate-" + attempt;
                emit.accept(AskEvent.step(requestId, generateStep, "running",
                        "生成 SQL", "第 " + attempt + " 次尝试"));

                SqlDraft draft;
                try {
                    draft = generator.generate(question, schemaPrompt, previousError, attempt);
                } catch (Exception ex) {
                    lastError = friendlyAiError(ex);
                    emit.accept(AskEvent.step(requestId, generateStep, "failed", "生成 SQL", lastError));
                    break;
                }

                sql = draft.sql() == null ? "" : draft.sql().trim();
                emit.accept(AskEvent.sql(requestId, attempt, sql, draft.note(),
                        0, previousError == null ? "" : previousError));
                emit.accept(AskEvent.step(requestId, generateStep, "done", "生成 SQL",
                        "第 " + attempt + " 次 · " + (draft.note() == null ? "已生成" : draft.note())));

                String guardStep = "guard-" + attempt;
                emit.accept(AskEvent.step(requestId, guardStep, "running", "AST 安全门禁",
                        "检查语句类型、表白名单、LIMIT 与危险函数"));
                GuardResult guard = sqlGuard.check(sql);
                lastGuard = guard;
                emit.accept(AskEvent.guard(requestId, guard));

                if (!guard.allowed()) {
                    String reason = String.join("；", guard.violations());
                    if (guard.hardBlock()) {
                        lastError = "只读门禁拒绝了这条 SQL：" + reason;
                        emit.accept(AskEvent.step(requestId, guardStep, "failed", "AST 安全门禁", reason));
                        emit.accept(AskEvent.error(requestId, lastError));
                        long elapsedMs = System.currentTimeMillis() - start;
                        auditRepository.save(question, sql, false, attempts, 0, elapsedMs, 0, lastError);
                        emit.accept(AskEvent.done(requestId, Map.of(
                                "success", false, "refused", true, "attempts", attempts,
                                "elapsedMs", elapsedMs, "rowCount", 0)));
                        return new AgentOutcome(false, true, requestId, question, sql, guard,
                                null, null, attempts, elapsedMs, lastError);
                    }

                    previousError = "安全门禁要求修正：" + reason;
                    emit.accept(AskEvent.step(requestId, guardStep, "failed", "AST 安全门禁", reason));
                    emit.accept(AskEvent.step(requestId, "repair-" + attempt, "done",
                            "自动纠错", "把门禁原因回喂给生成器"));
                    continue;
                }

                emit.accept(AskEvent.step(requestId, guardStep, "done", "AST 安全门禁",
                        guard.checks().size() + " 项检查通过 · " + String.join(", ", guard.tables())));

                String executeStep = "execute-" + attempt;
                emit.accept(AskEvent.step(requestId, executeStep, "running", "只读执行", "reader 账号 · 3s 超时 · 最多 200 行"));
                try {
                    QueryRows rows = queryExecutor.execute(guard.sql());
                    emit.accept(AskEvent.rows(requestId, rows));
                    emit.accept(AskEvent.step(requestId, executeStep, "done", "只读执行",
                            "返回 " + rows.rowCount() + " 行" + (rows.truncated() ? "（已截断）" : "")
                                    + " · " + rows.elapsedMs() + " ms"));

                    emit.accept(AskEvent.step(requestId, "insight", "running", "解读结果", "只基于真实结果生成结论"));
                    String insight = insightWriter.write(question, rows);
                    emit.accept(AskEvent.insight(requestId, insight));
                    emit.accept(AskEvent.step(requestId, "insight", "done", "解读结果", "已生成结论"));

                    long elapsedMs = System.currentTimeMillis() - start;
                    auditRepository.save(question, sql, true, attempts, rows.rowCount(),
                            elapsedMs, rows.maskedCells(), null);
                    emit.accept(AskEvent.done(requestId, Map.of(
                            "success", true, "refused", false, "attempts", attempts,
                            "elapsedMs", elapsedMs, "rowCount", rows.rowCount())));
                    return new AgentOutcome(true, false, requestId, question, sql, guard,
                            rows, insight, attempts, elapsedMs, null);
                } catch (Exception ex) {
                    lastError = friendlyDbError(ex);
                    emit.accept(AskEvent.step(requestId, executeStep, "failed", "只读执行", lastError));
                    previousError = lastError;
                    if (attempt < maxAttempts) {
                        emit.accept(AskEvent.step(requestId, "repair-" + attempt, "done",
                                "自动纠错", "根据数据库报错重试：" + lastError));
                    }
                }
            }

            long elapsedMs = System.currentTimeMillis() - start;
            String message = lastError == null ? "未能生成可执行的 SQL" : lastError;
            emit.accept(AskEvent.error(requestId, message));
            emit.accept(AskEvent.done(requestId, Map.of(
                    "success", false, "refused", false, "attempts", attempts,
                    "elapsedMs", elapsedMs, "rowCount", 0)));
            auditRepository.save(question, sql, false, attempts, 0, elapsedMs, 0, message);
            return new AgentOutcome(false, false, requestId, question, sql, lastGuard,
                    null, null, attempts, elapsedMs, message);
        } catch (Exception ex) {
            log.warn("Agent 执行异常, requestId={}", requestId, ex);
            long elapsedMs = System.currentTimeMillis() - start;
            String message = "Agent 执行异常：" + shorten(ex.getMessage(), 200);
            emit.accept(AskEvent.error(requestId, message));
            emit.accept(AskEvent.done(requestId, Map.of(
                    "success", false, "refused", false, "attempts", attempts,
                    "elapsedMs", elapsedMs, "rowCount", 0)));
            auditRepository.save(question, sql, false, attempts, 0, elapsedMs, 0, message);
            return new AgentOutcome(false, false, requestId, question, sql, lastGuard,
                    null, null, attempts, elapsedMs, message);
        }
    }

    private String friendlyDbError(Throwable ex) {
        Throwable root = ex;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage() == null ? root.getClass().getSimpleName() : root.getMessage();
        if (message.toLowerCase(Locale.ROOT).contains("timeout")
                || message.toLowerCase(Locale.ROOT).contains("timed out")) {
            return "查询超时（超过 " + properties.getQueryTimeoutSeconds() + " 秒），请缩小时间范围或增加过滤条件";
        }
        return "数据库执行失败：" + shorten(message, 280);
    }

    private String friendlyAiError(Throwable ex) {
        String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
        String lower = message.toLowerCase(Locale.ROOT);
        if (lower.contains("401") || lower.contains("unauthorized")
                || lower.contains("api key") || lower.contains("invalid api key")) {
            return "AI 鉴权失败：请检查 AI_API_KEY 是否为有效的模型 Key";
        }
        if (lower.contains("429") || lower.contains("rate limit")) {
            return "AI 服务触发限流，请稍后再试";
        }
        if (lower.contains("timeout") || lower.contains("timed out")) {
            return "AI 服务响应超时，请稍后再试";
        }
        return "AI 服务调用失败：" + shorten(message, 180);
    }

    private static String shorten(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        String singleLine = text.replace('\n', ' ').replace('\r', ' ').trim();
        return singleLine.length() <= maxLength ? singleLine : singleLine.substring(0, maxLength) + "…";
    }
}
