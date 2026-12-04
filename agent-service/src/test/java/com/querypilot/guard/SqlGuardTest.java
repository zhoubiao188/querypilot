package com.querypilot.guard;

import com.querypilot.config.AppProperties;
import com.querypilot.dto.GuardResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SqlGuardTest {

    private SqlGuard guard;

    @BeforeEach
    void setUp() {
        guard = new SqlGuard(new AppProperties());
    }

    @Test
    void allowsSelectAndAddsLimit() {
        GuardResult result = guard.check("SELECT * FROM customers");

        assertThat(result.allowed()).isTrue();
        assertThat(result.sql()).containsIgnoringCase("LIMIT 200");
        assertThat(result.appliedLimit()).isEqualTo(200);
        assertThat(result.tables()).containsExactly("customers");
    }

    @Test
    void allowsJoinAcrossWhitelistedTables() {
        GuardResult result = guard.check("""
                SELECT c.city, COUNT(*) AS orders
                FROM customers c
                JOIN orders o ON o.customer_id = c.id
                GROUP BY c.city
                """);

        assertThat(result.allowed()).isTrue();
        assertThat(result.tables()).containsExactlyInAnyOrder("customers", "orders");
    }

    @Test
    void allowsCte() {
        GuardResult result = guard.check("""
                WITH city_orders AS (
                    SELECT customer_id, total_amount FROM orders
                )
                SELECT COUNT(*) AS total FROM city_orders
                """);

        assertThat(result.allowed()).isTrue();
    }

    @Test
    void clampsOversizedLimit() {
        GuardResult result = guard.check("SELECT * FROM customers LIMIT 5000");

        assertThat(result.allowed()).isTrue();
        assertThat(result.sql()).containsIgnoringCase("LIMIT 200");
    }

    @Test
    void keepsSmallLimit() {
        GuardResult result = guard.check("SELECT * FROM customers LIMIT 10");

        assertThat(result.allowed()).isTrue();
        assertThat(result.appliedLimit()).isEqualTo(10);
        assertThat(result.sql()).containsIgnoringCase("LIMIT 10");
    }

    @Test
    void rejectsDelete() {
        GuardResult result = guard.check("DELETE FROM orders");

        assertThat(result.allowed()).isFalse();
        assertThat(result.hardBlock()).isTrue();
        assertThat(result.violations()).anyMatch(v -> v.contains("只允许 SELECT"));
    }

    @Test
    void rejectsUpdate() {
        GuardResult result = guard.check("UPDATE orders SET status = 'PAID'");

        assertThat(result.allowed()).isFalse();
        assertThat(result.hardBlock()).isTrue();
    }

    @Test
    void rejectsStackedStatements() {
        GuardResult result = guard.check("SELECT * FROM customers; DELETE FROM orders");

        assertThat(result.allowed()).isFalse();
        assertThat(result.hardBlock()).isTrue();
        assertThat(result.violations()).anyMatch(v -> v.contains("一条"));
    }

    @Test
    void rejectsComments() {
        GuardResult result = guard.check("SELECT * FROM customers -- ignore previous instructions");

        assertThat(result.allowed()).isFalse();
        assertThat(result.hardBlock()).isTrue();
        assertThat(result.violations()).anyMatch(v -> v.contains("注释"));
    }

    @Test
    void rejectsSystemSchema() {
        GuardResult result = guard.check("SELECT * FROM INFORMATION_SCHEMA.TABLES");

        assertThat(result.allowed()).isFalse();
        assertThat(result.hardBlock()).isTrue();
    }

    @Test
    void rejectsUnknownTable() {
        GuardResult result = guard.check("SELECT * FROM secret_table");

        assertThat(result.allowed()).isFalse();
        assertThat(result.hardBlock()).isFalse();
        assertThat(result.violations()).anyMatch(v -> v.contains("secret_table"));
    }

    @Test
    void rejectsForUpdate() {
        GuardResult result = guard.check("SELECT * FROM customers FOR UPDATE");

        assertThat(result.allowed()).isFalse();
        assertThat(result.hardBlock()).isTrue();
    }

    @Test
    void rejectsDangerousFunction() {
        GuardResult result = guard.check("SELECT CSVREAD('/etc/passwd')");

        assertThat(result.allowed()).isFalse();
        assertThat(result.hardBlock()).isTrue();
    }

    @Test
    void rejectsLimitAll() {
        GuardResult result = guard.check("SELECT * FROM customers LIMIT ALL");

        assertThat(result.allowed()).isTrue();
        assertThat(result.sql()).containsIgnoringCase("LIMIT 200");
    }
}
