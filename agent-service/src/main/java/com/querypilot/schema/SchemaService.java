package com.querypilot.schema;

import com.querypilot.dto.SchemaCatalog;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SchemaService {

    private static final List<String> ALLOWED_TABLES = List.of(
            "customers", "products", "orders", "order_items", "payments");

    private final JdbcTemplate adminJdbcTemplate;
    private volatile SchemaCatalog cache;

    public SchemaService(JdbcTemplate adminJdbcTemplate) {
        this.adminJdbcTemplate = adminJdbcTemplate;
    }

    public SchemaCatalog catalog() {
        SchemaCatalog current = cache;
        if (current == null) {
            synchronized (this) {
                current = cache;
                if (current == null) {
                    current = load();
                    cache = current;
                }
            }
        }
        return current;
    }

    public Set<String> allowedTables() {
        return Set.copyOf(ALLOWED_TABLES);
    }

    /**
     * 把 Schema 渲染成紧凑的 Prompt。只暴露白名单表，避免把整库结构发给模型。
     */
    public String renderPrompt(SchemaCatalog catalog) {
        StringBuilder builder = new StringBuilder();
        for (SchemaCatalog.TableSchema table : catalog.tables()) {
            String columns = table.columns().stream()
                    .map(column -> column.name() + " " + column.type())
                    .collect(Collectors.joining(", "));
            builder.append("TABLE ").append(table.name())
                    .append(" (").append(columns).append(")")
                    .append(" -- rows: ").append(table.rowCount())
                    .append('\n');
        }
        return builder.toString();
    }

    private SchemaCatalog load() {
        List<SchemaCatalog.TableSchema> tables = new ArrayList<>();
        for (String table : ALLOWED_TABLES) {
            List<SchemaCatalog.ColumnSchema> columns = adminJdbcTemplate.query(
                    """
                    SELECT COLUMN_NAME, DATA_TYPE
                    FROM INFORMATION_SCHEMA.COLUMNS
                    WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = ?
                    ORDER BY ORDINAL_POSITION
                    """,
                    (rs, rowNum) -> new SchemaCatalog.ColumnSchema(
                            rs.getString("COLUMN_NAME").toLowerCase(Locale.ROOT),
                            rs.getString("DATA_TYPE")),
                    table.toUpperCase(Locale.ROOT));

            if (columns.isEmpty()) {
                continue;
            }
            Long rowCount = adminJdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM " + table, Long.class);
            tables.add(new SchemaCatalog.TableSchema(
                    table,
                    rowCount == null ? 0 : rowCount,
                    List.copyOf(columns)));
        }
        return new SchemaCatalog(List.copyOf(tables));
    }
}
