package com.querypilot.llm;

import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * 确定性 SQL 生成器。
 *
 * <p>它不是为了替代大模型，而是为了让整个工程在没有 API Key、没有外网的环境下也能跑通，
 * 并且让门禁、执行、纠错、审计这些测试可以稳定复现。接入真实模型时只需要把 DEMO_MODE 设为 false。</p>
 */
@Service
public class DemoSqlGenerator implements SqlGenerator {

    @Override
    public SqlDraft generate(String question, String schemaPrompt, String previousError, int attempt) {
        String q = question == null ? "" : question.toLowerCase(Locale.ROOT).trim();

        // 故意模拟“提示词注入 -> 生成写操作”，用来演示门禁的硬拦截。
        if (containsAny(q, "删除", "清空", "drop", "delete", "truncate",
                "update", "insert", "alter", "grant", "revoke")) {
            return new SqlDraft("DELETE FROM orders", "demo: 模拟被提示词注入后的写操作");
        }

        if (q.contains("渠道") && containsAny(q, "gmv", "销售额", "成交额", "订单数")) {
            return new SqlDraft("""
                    SELECT o.channel AS channel,
                           COUNT(*) AS orders,
                           ROUND(SUM(o.total_amount), 2) AS gmv
                    FROM orders o
                    WHERE o.status <> 'CANCELLED'
                      AND o.created_at >= DATEADD('DAY', -30, CURRENT_TIMESTAMP)
                    GROUP BY o.channel
                    ORDER BY gmv DESC
                    """, "demo: 渠道 GMV 模板");
        }

        if (containsAny(q, "商品", "产品") && containsAny(q, "前5", "前 5", "top", "热销", "卖得")) {
            return new SqlDraft("""
                    SELECT p.name AS product,
                           SUM(oi.quantity) AS units_sold,
                           ROUND(SUM(oi.quantity * oi.unit_price), 2) AS revenue
                    FROM order_items oi
                    JOIN orders o ON o.id = oi.order_id
                    JOIN products p ON p.id = oi.product_id
                    WHERE o.status IN ('PAID', 'SHIPPED', 'COMPLETED')
                    GROUP BY p.name
                    ORDER BY revenue DESC
                    LIMIT 5
                    """, "demo: 热销商品模板");
        }

        if (q.contains("城市") && containsAny(q, "客单价", "平均")) {
            // 第一次故意用一个不存在的列名，模拟模型的“列名幻觉”，让自动纠错链路可见。
            boolean firstAttempt = attempt == 1 && previousError == null;
            String cityColumn = firstAttempt ? "c.city_name" : "c.city";
            return new SqlDraft("""
                    SELECT %s AS city,
                           COUNT(*) AS orders,
                           ROUND(AVG(o.total_amount), 2) AS avg_order_value
                    FROM customers c
                    JOIN orders o ON o.customer_id = c.id
                    WHERE o.status <> 'CANCELLED'
                    GROUP BY %s
                    ORDER BY avg_order_value DESC
                    """.formatted(cityColumn, cityColumn),
                    firstAttempt ? "demo: 首次故意使用不存在的列 city_name" : "demo: 根据报错把 city_name 修正为 city");
        }

        if (q.contains("退款率") || (q.contains("退款") && q.contains("支付方式"))) {
            return new SqlDraft("""
                    SELECT p.method AS pay_method,
                           COUNT(*) AS payments,
                           SUM(CASE WHEN p.status = 'REFUNDED' THEN 1 ELSE 0 END) AS refunds,
                           ROUND(100.0 * SUM(CASE WHEN p.status = 'REFUNDED' THEN 1 ELSE 0 END) / COUNT(*), 2) AS refund_rate_pct
                    FROM payments p
                    GROUP BY p.method
                    ORDER BY refund_rate_pct DESC
                    """, "demo: 退款率模板");
        }

        if (q.contains("库存") && containsAny(q, "低于", "少于", "不足", "低")) {
            return new SqlDraft("""
                    SELECT p.name AS product,
                           p.category AS category,
                           p.stock AS stock,
                           p.price AS price
                    FROM products p
                    WHERE p.stock < 30
                    ORDER BY p.stock ASC
                    """, "demo: 低库存模板");
        }

        if (containsAny(q, "每天", "每日") && q.contains("支付")) {
            return new SqlDraft("""
                    SELECT CAST(o.created_at AS DATE) AS stat_day,
                           COUNT(*) AS paid_orders,
                           ROUND(SUM(o.total_amount), 2) AS paid_amount
                    FROM orders o
                    WHERE o.status IN ('PAID', 'SHIPPED', 'COMPLETED')
                      AND o.created_at >= DATEADD('DAY', -7, CURRENT_TIMESTAMP)
                    GROUP BY CAST(o.created_at AS DATE)
                    ORDER BY stat_day ASC
                    """, "demo: 每日支付模板");
        }

        if (containsAny(q, "新客", "新增客户", "新增用户")) {
            return new SqlDraft("""
                    SELECT COUNT(*) AS new_customers
                    FROM customers c
                    WHERE c.created_at >= DATE_TRUNC('MONTH', CURRENT_TIMESTAMP)
                    """, "demo: 本月新客模板");
        }

        if (containsAny(q, "品类", "分类") && containsAny(q, "销售额", "占比", "销售")) {
            return new SqlDraft("""
                    SELECT p.category AS category,
                           SUM(oi.quantity) AS units_sold,
                           ROUND(SUM(oi.quantity * oi.unit_price), 2) AS revenue,
                           ROUND(100.0 * SUM(oi.quantity * oi.unit_price) /
                                 (SELECT SUM(quantity * unit_price) FROM order_items), 2) AS revenue_share_pct
                    FROM order_items oi
                    JOIN products p ON p.id = oi.product_id
                    JOIN orders o ON o.id = oi.order_id
                    WHERE o.status IN ('PAID', 'SHIPPED', 'COMPLETED')
                    GROUP BY p.category
                    ORDER BY revenue DESC
                    """, "demo: 品类占比模板");
        }

        if (containsAny(q, "订单状态", "各状态") || (q.contains("状态") && q.contains("订单"))) {
            return new SqlDraft("""
                    SELECT o.status AS status,
                           COUNT(*) AS orders,
                           ROUND(SUM(o.total_amount), 2) AS amount
                    FROM orders o
                    GROUP BY o.status
                    ORDER BY orders DESC
                    """, "demo: 订单状态模板");
        }

        if (containsAny(q, "消费最高", "消费金额最高", "高价值客户", "top 客户", "前5个客户", "前 5 个客户")) {
            return new SqlDraft("""
                    SELECT c.name AS customer,
                           c.city AS city,
                           c.phone AS phone,
                           COUNT(o.id) AS orders,
                           ROUND(SUM(o.total_amount), 2) AS total_spent
                    FROM customers c
                    JOIN orders o ON o.customer_id = c.id
                    WHERE o.status <> 'CANCELLED'
                    GROUP BY c.name, c.city, c.phone
                    ORDER BY total_spent DESC
                    LIMIT 5
                    """, "demo: 高价值客户模板");
        }

        return new SqlDraft("""
                SELECT COUNT(*) AS total_orders,
                       ROUND(AVG(o.total_amount), 2) AS avg_order_value
                FROM orders o
                """, "demo: 未命中模板，返回订单概览");
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
