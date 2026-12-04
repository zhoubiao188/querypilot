package com.querypilot.guard;

import com.querypilot.config.AppProperties;
import com.querypilot.dto.GuardCheck;
import com.querypilot.dto.GuardResult;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.Limit;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.WithItem;
import net.sf.jsqlparser.util.TablesNamesFinder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * SQL 安全门禁。
 *
 * <p>第一层不靠正则“猜”SQL 想干什么，而是先用 JSqlParser 把 SQL 解析成 AST，再基于 AST 做判断：
 * 语句类型、表白名单、LIMIT 上限、系统 schema、危险函数、FOR UPDATE 等。
 * 解析失败或出现写操作时直接硬拒绝；表名拼错这类问题则允许 Agent 带着错误信息重试一次。</p>
 */
@Component
public class SqlGuard {

    private static final Set<String> ALLOWED_TABLES = Set.of(
            "customers", "products", "orders", "order_items", "payments");

    private static final Pattern DANGEROUS_FUNCTION = Pattern.compile(
            "(?i)\\b(CSVREAD|CSVWRITE|FILE_READ|FILE_WRITE|LINK_SCHEMA|RUNSCRIPT|SCRIPT|LOAD_FILE|SLEEP|BENCHMARK)\\s*\\(");

    private final AppProperties properties;

    public SqlGuard(AppProperties properties) {
        this.properties = properties;
    }

    public GuardResult check(String rawSql) {
        List<GuardCheck> checks = new ArrayList<>();
        String original = rawSql == null ? "" : rawSql.trim();

        if (original.isEmpty()) {
            checks.add(new GuardCheck("非空检查", false, "SQL 为空"));
            return deny(original, true, checks, List.of("SQL 为空"));
        }
        checks.add(new GuardCheck("非空检查", true, "已收到 SQL"));

        if (original.contains("--") || original.contains("/*") || original.contains("*/")) {
            checks.add(new GuardCheck("注释检查", false, "SQL 中包含注释"));
            return deny(original, true, checks, List.of("禁止在 SQL 中使用注释"));
        }
        checks.add(new GuardCheck("注释检查", true, "未检测到注释"));

        String candidate = stripTrailingSemicolon(original);
        if (candidate.contains(";")) {
            checks.add(new GuardCheck("单条语句", false, "检测到多条 SQL"));
            return deny(original, true, checks, List.of("一次只允许执行一条 SELECT"));
        }
        checks.add(new GuardCheck("单条语句", true, "只包含一条语句"));

        Statement statement;
        try {
            statement = CCJSqlParserUtil.parse(candidate);
        } catch (Exception ex) {
            checks.add(new GuardCheck("语法解析", false, "SQL 解析失败"));
            String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            return deny(original, false, checks, List.of("SQL 解析失败：" + shorten(message)));
        }
        checks.add(new GuardCheck("语法解析", true, "JSqlParser 解析通过"));

        if (!(statement instanceof Select select)) {
            checks.add(new GuardCheck("语句类型", false, "只允许 SELECT"));
            return deny(original, true, checks, List.of(
                    "只允许 SELECT 查询，拒绝执行 " + statement.getClass().getSimpleName()));
        }
        checks.add(new GuardCheck("语句类型", true, "SELECT"));

        if (DANGEROUS_FUNCTION.matcher(candidate).find()) {
            checks.add(new GuardCheck("危险函数", false, "引用了文件/系统函数"));
            return deny(original, true, checks, List.of("禁止调用文件或系统级函数"));
        }
        checks.add(new GuardCheck("危险函数", true, "未调用文件/系统函数"));

        List<String> violations = new ArrayList<>();
        boolean hardBlock = false;

        if (select.getForClause() != null) {
            violations.add("禁止使用 FOR UPDATE 锁定数据");
            hardBlock = true;
        }
        if (select instanceof PlainSelect plainSelect
                && (plainSelect.getForMode() != null || plainSelect.isSkipLocked())) {
            violations.add("禁止使用 FOR UPDATE / SKIP LOCKED 锁定数据");
            hardBlock = true;
        }
        if (select.getFetch() != null) {
            violations.add("不支持 FETCH FIRST，请使用 LIMIT");
            hardBlock = true;
        }
        if (select instanceof PlainSelect plainSelect
                && plainSelect.getIntoTables() != null
                && !plainSelect.getIntoTables().isEmpty()) {
            violations.add("禁止使用 SELECT ... INTO 写入新表");
            hardBlock = true;
        }

        Set<String> cteNames = new LinkedHashSet<>();
        if (select.getWithItemsList() != null) {
            for (WithItem withItem : select.getWithItemsList()) {
                if (withItem.getAlias() != null && withItem.getAlias().getName() != null) {
                    cteNames.add(withItem.getAlias().getName().toLowerCase(Locale.ROOT));
                }
            }
        }

        LinkedHashSet<String> tables = new LinkedHashSet<>();
        List<String> rawTables = new TablesNamesFinder().getTableList(statement);
        for (String rawTable : rawTables) {
            String table = normalizeTable(rawTable);
            if (table == null) {
                violations.add("不允许访问系统表或非 PUBLIC schema：" + rawTable);
                hardBlock = true;
                continue;
            }
            if (cteNames.contains(table)) {
                tables.add(table);
                continue;
            }
            if (!ALLOWED_TABLES.contains(table)) {
                violations.add("不允许访问表：" + rawTable);
                continue;
            }
            tables.add(table);
        }
        if (violations.isEmpty()) {
            checks.add(new GuardCheck("表白名单", true,
                    tables.isEmpty() ? "未访问任何表" : String.join(", ", tables)));
        } else {
            checks.add(new GuardCheck("表白名单", false, String.join("；", violations)));
        }

        int maxRows = Math.max(1, properties.getMaxRows());
        int appliedLimit = maxRows;
        Limit limit = select.getLimit();

        if (limit == null) {
            select.setLimit(new Limit().withRowCount(new LongValue(maxRows)));
            checks.add(new GuardCheck("LIMIT 上限", true, "未设置 LIMIT，已自动追加 " + maxRows));
        } else if (limit.isLimitAll()) {
            limit.setLimitAll(false);
            limit.setRowCount(new LongValue(maxRows));
            checks.add(new GuardCheck("LIMIT 上限", true, "LIMIT ALL 已收紧为 " + maxRows));
        } else if (limit.getRowCount() == null) {
            limit.setRowCount(new LongValue(maxRows));
            checks.add(new GuardCheck("LIMIT 上限", true, "LIMIT 未指定行数，已设为 " + maxRows));
        } else if (limit.getRowCount() instanceof LongValue longValue) {
            long requested = longValue.getValue();
            if (requested <= 0) {
                limit.setRowCount(new LongValue(maxRows));
                checks.add(new GuardCheck("LIMIT 上限", true, "LIMIT 非法，已设为 " + maxRows));
            } else if (requested > maxRows) {
                limit.setRowCount(new LongValue(maxRows));
                checks.add(new GuardCheck("LIMIT 上限", true,
                        "原 LIMIT " + requested + " 超过上限，已收紧为 " + maxRows));
            } else {
                appliedLimit = (int) requested;
                checks.add(new GuardCheck("LIMIT 上限", true, "保留 LIMIT " + requested));
            }
        } else {
            violations.add("LIMIT 必须是常量整数");
            checks.add(new GuardCheck("LIMIT 上限", false, "LIMIT 不是常量整数"));
        }

        if (!violations.isEmpty()) {
            return new GuardResult(false, hardBlock, original, original,
                    List.copyOf(tables), 0, List.copyOf(checks), List.copyOf(violations));
        }

        String normalized = select.toString();
        checks.add(new GuardCheck("只读执行", true, "将使用仅有 SELECT 权限的 reader 账号执行"));
        return new GuardResult(true, false, normalized, original,
                List.copyOf(tables), appliedLimit, List.copyOf(checks), List.of());
    }

    private GuardResult deny(String sql, boolean hardBlock, List<GuardCheck> checks, List<String> violations) {
        return new GuardResult(false, hardBlock, sql, sql, List.of(), 0,
                List.copyOf(checks), List.copyOf(violations));
    }

    private String stripTrailingSemicolon(String sql) {
        String candidate = sql.trim();
        while (candidate.endsWith(";")) {
            candidate = candidate.substring(0, candidate.length() - 1).trim();
        }
        return candidate;
    }

    /**
     * 只允许 PUBLIC schema 下的白名单表。返回 null 表示这个表名本身就不允许访问。
     */
    private String normalizeTable(String rawTable) {
        if (rawTable == null) {
            return null;
        }
        String cleaned = rawTable.replace("\"", "").replace("`", "").trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        String[] parts = cleaned.split("\\.");
        if (parts.length == 1) {
            return parts[0].toLowerCase(Locale.ROOT);
        }
        if (parts.length == 2 && "PUBLIC".equalsIgnoreCase(parts[0])) {
            return parts[1].toLowerCase(Locale.ROOT);
        }
        return null;
    }

    private static String shorten(String text) {
        String singleLine = text.replace('\n', ' ').replace('\r', ' ').trim();
        return singleLine.length() <= 180 ? singleLine : singleLine.substring(0, 180) + "…";
    }
}
