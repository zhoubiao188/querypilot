package com.querypilot.execute;

import com.querypilot.dto.ColumnMeta;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 结果集脱敏。除了按列名识别，还会按值的形态兜底识别手机号、邮箱和身份证，
 * 避免模型把敏感字段起了个奇怪别名就绕过去。
 */
@Component
public class PiiMasker {

    private static final Pattern PHONE = Pattern.compile("(?<!\\d)(1[3-9]\\d{9})(?!\\d)");
    private static final Pattern EMAIL = Pattern.compile(
            "([A-Za-z0-9._%+-])[A-Za-z0-9._%+-]*@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})");
    private static final Pattern ID_CARD = Pattern.compile(
            "(?<!\\d)(\\d{6})\\d{8}(\\d{3}[0-9Xx])(?!\\d)");

    public MaskResult mask(List<ColumnMeta> columns, List<Map<String, Object>> rows) {
        Set<String> maskedColumns = new LinkedHashSet<>();
        int maskedCells = 0;

        for (Map<String, Object> row : rows) {
            for (ColumnMeta column : columns) {
                Object value = row.get(column.name());
                if (!(value instanceof String text) || text.isBlank()) {
                    continue;
                }
                String masked = maskValue(column.name(), text);
                if (!masked.equals(text)) {
                    row.put(column.name(), masked);
                    maskedColumns.add(column.name());
                    maskedCells++;
                }
            }
        }
        return new MaskResult(rows, List.copyOf(maskedColumns), maskedCells);
    }

    private String maskValue(String label, String value) {
        String lower = label.toLowerCase(Locale.ROOT);
        if (lower.contains("phone") || lower.contains("mobile") || lower.contains("tel")) {
            return maskPhone(value);
        }
        if (lower.contains("email") || lower.contains("mail")) {
            return maskEmail(value);
        }
        if (lower.contains("id_card") || lower.contains("idcard") || lower.contains("id_no")) {
            return maskIdCard(value);
        }
        if (lower.contains("address")) {
            return maskAddress(value);
        }

        // 列名不可信时，按值的形态兜底。
        String masked = maskPhone(value);
        if (!masked.equals(value)) {
            return masked;
        }
        masked = maskEmail(value);
        if (!masked.equals(value)) {
            return masked;
        }
        return maskIdCard(value);
    }

    private String maskPhone(String value) {
        return PHONE.matcher(value).replaceAll(match ->
                match.group(1).substring(0, 3) + "****" + match.group(1).substring(7));
    }

    private String maskEmail(String value) {
        return EMAIL.matcher(value).replaceAll(match ->
                match.group(1) + "***@" + match.group(2));
    }

    private String maskIdCard(String value) {
        return ID_CARD.matcher(value).replaceAll(match ->
                match.group(1) + "********" + match.group(2));
    }

    private String maskAddress(String value) {
        if (value.length() <= 6) {
            return "******";
        }
        return value.substring(0, 6) + "****";
    }

    public record MaskResult(
            List<Map<String, Object>> rows,
            List<String> maskedColumns,
            int maskedCells
    ) {
    }
}
