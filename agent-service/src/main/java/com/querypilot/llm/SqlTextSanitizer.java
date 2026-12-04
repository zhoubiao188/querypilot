package com.querypilot.llm;

import java.util.Locale;

/**
 * 模型有时会把 SQL 包在 Markdown 代码块里，或者在前面加一句“这是 SQL”。
 * 这里做一次最小化清洗，真正的安全判断仍然交给 SqlGuard。
 */
public final class SqlTextSanitizer {

    private SqlTextSanitizer() {
    }

    public static String clean(String raw) {
        if (raw == null) {
            return "";
        }
        String text = raw.trim();

        int fenceStart = text.indexOf("```");
        if (fenceStart >= 0) {
            text = text.substring(fenceStart + 3).trim();
            if (text.toLowerCase(Locale.ROOT).startsWith("sql")) {
                text = text.substring(3).trim();
            }
            int fenceEnd = text.indexOf("```");
            if (fenceEnd >= 0) {
                text = text.substring(0, fenceEnd).trim();
            }
        }

        int select = text.toLowerCase(Locale.ROOT).indexOf("select");
        int with = text.toLowerCase(Locale.ROOT).indexOf("with");
        int start = firstPositive(select, with);
        if (start > 0) {
            text = text.substring(start);
        }

        text = text.trim();
        while (text.endsWith(";")) {
            text = text.substring(0, text.length() - 1).trim();
        }
        return text;
    }

    private static int firstPositive(int first, int second) {
        if (first < 0) {
            return second;
        }
        if (second < 0) {
            return first;
        }
        return Math.min(first, second);
    }
}
