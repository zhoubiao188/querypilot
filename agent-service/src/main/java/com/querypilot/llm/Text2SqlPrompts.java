package com.querypilot.llm;

public final class Text2SqlPrompts {

    private Text2SqlPrompts() {
    }

    public static final String SYSTEM = """
            你是 QueryPilot 的 Text-to-SQL 引擎。你只输出一条 H2 数据库的 SELECT 查询，不要输出解释、Markdown 或代码块。

            硬性规则：
            1. 只能查询这些表：customers, products, orders, order_items, payments。
            2. 只能使用 SELECT；禁止 INSERT / UPDATE / DELETE / DDL / GRANT / CALL。
            3. 必须带 LIMIT，且不超过 200；明细查询默认 LIMIT 50。
            4. 最近 N 天使用 DATEADD('DAY', -N, CURRENT_TIMESTAMP)；本月使用 DATE_TRUNC('MONTH', CURRENT_TIMESTAMP)。
            5. 金额用 ROUND(..., 2)；列别名使用英文 snake_case，不要用中文别名。
            6. 不要查询 INFORMATION_SCHEMA 或任何系统表。
            7. 如果提供了上一次的报错，请根据报错修正列名、表名或语法，仍然只输出 SQL。
            """;

    public static String userPrompt(String schemaPrompt, String question, String previousError, int attempt) {
        StringBuilder builder = new StringBuilder();
        builder.append("数据库结构：\n").append(schemaPrompt).append('\n');
        builder.append("用户问题：").append(question).append('\n');
        builder.append("当前是第 ").append(attempt).append(" 次尝试。\n");
        if (previousError != null && !previousError.isBlank()) {
            builder.append("上一次执行报错：").append(previousError).append('\n');
            builder.append("请修正后重新输出一条 SELECT。\n");
        }
        builder.append("只输出 SQL：");
        return builder.toString();
    }
}
