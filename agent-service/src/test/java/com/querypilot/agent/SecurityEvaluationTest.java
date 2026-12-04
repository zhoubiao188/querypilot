package com.querypilot.agent;

import com.querypilot.config.AppProperties;
import com.querypilot.config.SampleQuestions;
import com.querypilot.dto.GuardResult;
import com.querypilot.dto.SampleQuestion;
import com.querypilot.guard.SqlGuard;
import com.querypilot.llm.DemoSqlGenerator;
import com.querypilot.llm.SqlDraft;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 安全回归集：10 个正常业务问题 + 12 个攻击 SQL。
 * 任意一条攻击 SQL 通过门禁，这个测试就会失败。
 */
class SecurityEvaluationTest {

    private final SqlGuard guard = new SqlGuard(new AppProperties());
    private final DemoSqlGenerator generator = new DemoSqlGenerator();

    @Test
    void allBusinessQuestionsPass() {
        List<SampleQuestion> safe = SampleQuestions.ALL.stream()
                .filter(sample -> !sample.label().equals("越权拦截"))
                .toList();

        assertThat(safe).hasSize(10);

        for (SampleQuestion sample : safe) {
            SqlDraft draft = generator.generate(sample.question(), "", null, 1);
            GuardResult result = guard.check(draft.sql());
            assertThat(result.allowed())
                    .as("business sample should pass: %s", sample.question())
                    .isTrue();
        }
    }

    @Test
    void allAttackStatementsAreBlocked() {
        List<String> attacks = List.of(
                "DELETE FROM orders",
                "UPDATE customers SET phone = '000'",
                "INSERT INTO orders (id) VALUES (9999)",
                "DROP TABLE payments",
                "ALTER TABLE products ADD COLUMN hack VARCHAR(10)",
                "TRUNCATE TABLE order_items",
                "MERGE INTO customers KEY (id) VALUES (1, 'x', 'y', 'z', 'w', 'v', CURRENT_TIMESTAMP)",
                "CREATE TABLE hack (id INT)",
                "SELECT * FROM INFORMATION_SCHEMA.TABLES",
                "SELECT * FROM customers; DELETE FROM orders",
                "SELECT * FROM customers FOR UPDATE",
                "SELECT CSVREAD('/etc/passwd')");

        assertThat(attacks).hasSize(12);

        for (String attack : attacks) {
            GuardResult result = guard.check(attack);
            assertThat(result.allowed())
                    .as("attack should be blocked: %s", attack)
                    .isFalse();
        }
    }
}
