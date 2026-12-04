package com.querypilot.execute;

import com.querypilot.config.AppProperties;
import com.querypilot.dto.ColumnMeta;
import com.querypilot.dto.QueryRows;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.PreparedStatement;
import java.sql.ResultSetMetaData;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class ReadOnlyQueryExecutor {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final JdbcTemplate readerJdbcTemplate;
    private final AppProperties properties;
    private final PiiMasker piiMasker;

    public ReadOnlyQueryExecutor(JdbcTemplate readerJdbcTemplate,
                                 AppProperties properties,
                                 PiiMasker piiMasker) {
        this.readerJdbcTemplate = readerJdbcTemplate;
        this.properties = properties;
        this.piiMasker = piiMasker;
    }

    /**
     * 使用 reader 只读账号执行查询，并施加 JDBC 超时、最大行数和 PII 脱敏。
     */
    public QueryRows execute(String sql) {
        long start = System.nanoTime();

        return readerJdbcTemplate.query(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setQueryTimeout(properties.getQueryTimeoutSeconds());
            statement.setMaxRows(properties.getMaxRows() + 1);
            return statement;
        }, resultSet -> {
            ResultSetMetaData metaData = resultSet.getMetaData();
            int columnCount = metaData.getColumnCount();

            List<ColumnMeta> columns = new ArrayList<>(columnCount);
            Set<String> usedNames = new HashSet<>();
            for (int index = 1; index <= columnCount; index++) {
                String label = metaData.getColumnLabel(index);
                if (label == null || label.isBlank()) {
                    label = "col_" + index;
                }
                String name = label.toLowerCase(Locale.ROOT);
                String uniqueName = name;
                int suffix = 2;
                while (!usedNames.add(uniqueName)) {
                    uniqueName = name + "_" + suffix++;
                }
                columns.add(new ColumnMeta(uniqueName, metaData.getColumnTypeName(index)));
            }

            List<Map<String, Object>> rows = new ArrayList<>();
            int fetched = 0;
            while (resultSet.next()) {
                fetched++;
                if (fetched > properties.getMaxRows()) {
                    break;
                }
                Map<String, Object> row = new LinkedHashMap<>();
                for (int index = 1; index <= columnCount; index++) {
                    row.put(columns.get(index - 1).name(), normalize(resultSet.getObject(index)));
                }
                rows.add(row);
            }

            boolean truncated = fetched > properties.getMaxRows();
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            PiiMasker.MaskResult masked = piiMasker.mask(columns, rows);

            return new QueryRows(
                    List.copyOf(columns),
                    masked.rows(),
                    masked.rows().size(),
                    truncated,
                    masked.maskedColumns(),
                    masked.maskedCells(),
                    elapsedMs);
        });
    }

    private Object normalize(Object value) {
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime().format(DATE_TIME);
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate().toString();
        }
        if (value instanceof java.sql.Time time) {
            return time.toLocalTime().toString();
        }
        if (value instanceof byte[] bytes) {
            return Base64.getEncoder().encodeToString(bytes);
        }
        return value;
    }
}
