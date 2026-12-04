package com.querypilot.llm;

import com.querypilot.dto.ColumnMeta;
import com.querypilot.dto.QueryRows;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 不依赖大模型的结果解读。它会从结果里找“标签列 + 数值列”，
 * 给出可复核的最高/最低结论，作为真实模型不可用时的兜底，也避免模型编造数据。
 */
@Component
public class ResultNarrator {

    private static final Map<String, String> LABELS = Map.ofEntries(
            Map.entry("gmv", "GMV"),
            Map.entry("orders", "订单数"),
            Map.entry("avg_order_value", "客单价"),
            Map.entry("refund_rate_pct", "退款率"),
            Map.entry("payments", "支付笔数"),
            Map.entry("refunds", "退款笔数"),
            Map.entry("product", "商品"),
            Map.entry("revenue", "销售额"),
            Map.entry("units_sold", "销量"),
            Map.entry("stock", "库存"),
            Map.entry("price", "价格"),
            Map.entry("pay_method", "支付方式"),
            Map.entry("day", "日期"),
            Map.entry("stat_day", "日期"),
            Map.entry("paid_orders", "支付订单数"),
            Map.entry("paid_amount", "支付金额"),
            Map.entry("new_customers", "新增客户"),
            Map.entry("category", "品类"),
            Map.entry("revenue_share_pct", "销售额占比"),
            Map.entry("status", "状态"),
            Map.entry("customer", "客户"),
            Map.entry("total_spent", "消费金额"),
            Map.entry("phone", "手机号"),
            Map.entry("city", "城市"),
            Map.entry("amount", "金额"),
            Map.entry("total_orders", "订单总数"),
            Map.entry("avg_amount", "平均金额"),
            Map.entry("channel", "渠道")
    );

    public String narrate(String question, QueryRows rows) {
        if (rows == null || rows.rows().isEmpty()) {
            return "没有查到符合条件的数据。可以放宽时间范围、调整筛选条件，或者换一个问法再试。";
        }

        if (rows.rows().size() == 1) {
            Map<String, Object> row = rows.rows().get(0);
            String details = rows.columns().stream()
                    .limit(4)
                    .map(column -> human(column.name()) + " = " + display(row.get(column.name())))
                    .collect(Collectors.joining("，"));
            return "本次查询返回 1 行：" + details + "。数据来自只读连接" + maskSuffix(rows) + "。";
        }

        ColumnMeta labelColumn = firstTextColumn(rows.columns());
        ColumnMeta numericColumn = firstNumericColumn(rows.columns());
        if (labelColumn != null && numericColumn != null) {
            Map<String, Object> maxRow = null;
            Map<String, Object> minRow = null;
            double max = -Double.MAX_VALUE;
            double min = Double.MAX_VALUE;

            for (Map<String, Object> row : rows.rows()) {
                Double value = toDouble(row.get(numericColumn.name()));
                if (value == null) {
                    continue;
                }
                if (value > max) {
                    max = value;
                    maxRow = row;
                }
                if (value < min) {
                    min = value;
                    minRow = row;
                }
            }

            if (maxRow != null && minRow != null) {
                return "本次查询返回 " + rows.rowCount() + " 行。按 " + human(numericColumn.name()) + " 看，"
                        + display(maxRow.get(labelColumn.name())) + " 最高（"
                        + display(maxRow.get(numericColumn.name())) + "），"
                        + display(minRow.get(labelColumn.name())) + " 最低（"
                        + display(minRow.get(numericColumn.name())) + "）。"
                        + "数据来自只读连接" + maskSuffix(rows) + "。";
            }
        }

        List<String> columnNames = rows.columns().stream()
                .limit(5)
                .map(column -> human(column.name()))
                .toList();
        return "本次查询返回 " + rows.rowCount() + " 行，列为："
                + String.join("、", columnNames) + "。数据来自只读连接" + maskSuffix(rows) + "。";
    }

    private String maskSuffix(QueryRows rows) {
        if (rows.maskedCells() <= 0) {
            return "";
        }
        return "，并对 " + rows.maskedCells() + " 个敏感单元格做了脱敏";
    }

    private ColumnMeta firstTextColumn(List<ColumnMeta> columns) {
        for (ColumnMeta column : columns) {
            String type = column.type() == null ? "" : column.type().toUpperCase(Locale.ROOT);
            if (type.contains("CHAR") || type.contains("STRING") || type.contains("TEXT")) {
                if (!column.name().contains("phone") && !column.name().contains("email")
                        && !column.name().contains("id_card")) {
                    return column;
                }
            }
        }
        return null;
    }

    private ColumnMeta firstNumericColumn(List<ColumnMeta> columns) {
        // 有金额/比率列时优先讲金额，不要因为 COUNT(*) 排在前面就只讲行数。
        List<String> preferred = List.of(
                "gmv", "revenue", "total_spent", "paid_amount", "amount",
                "avg_order_value", "refund_rate_pct", "stock", "units_sold",
                "orders", "new_customers");
        for (String name : preferred) {
            for (ColumnMeta column : columns) {
                if (column.name().equals(name) && isNumeric(column)) {
                    return column;
                }
            }
        }
        for (ColumnMeta column : columns) {
            if (isNumeric(column)) {
                return column;
            }
        }
        return null;
    }

    private boolean isNumeric(ColumnMeta column) {
        String type = column.type() == null ? "" : column.type().toUpperCase(Locale.ROOT);
        return type.contains("INT") || type.contains("DECIMAL") || type.contains("NUMERIC")
                || type.contains("DOUBLE") || type.contains("REAL") || type.contains("FLOAT")
                || type.contains("NUMBER");
    }

    private Double toDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof String text) {
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String display(Object value) {
        if (value == null) {
            return "NULL";
        }
        String text;
        if (value instanceof BigDecimal decimal) {
            text = new java.text.DecimalFormat("#,##0.00").format(decimal);
        } else {
            text = String.valueOf(value);
        }
        return text.length() <= 32 ? text : text.substring(0, 32) + "…";
    }

    private String human(String name) {
        String label = LABELS.get(name);
        return label == null ? name : label;
    }
}
