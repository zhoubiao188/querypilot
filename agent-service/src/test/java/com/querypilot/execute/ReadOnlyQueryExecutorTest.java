package com.querypilot.execute;

import com.querypilot.dto.QueryRows;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class ReadOnlyQueryExecutorTest {

    @Autowired
    private ReadOnlyQueryExecutor executor;

    @Autowired
    @Qualifier("readerJdbcTemplate")
    private JdbcTemplate readerJdbcTemplate;

    @Test
    void executesSelectWithReaderAccount() {
        QueryRows rows = executor.execute("SELECT COUNT(*) AS total FROM orders");

        assertThat(rows.rowCount()).isEqualTo(1);
        assertThat(((Number) rows.rows().get(0).get("total")).longValue()).isEqualTo(32);
    }

    @Test
    void masksPiiInRealResultSet() {
        QueryRows rows = executor.execute(
                "SELECT phone, email, name FROM customers ORDER BY id LIMIT 1");

        assertThat(rows.maskedCells()).isEqualTo(2);
        assertThat(rows.maskedColumns()).containsExactly("phone", "email");
        assertThat(String.valueOf(rows.rows().get(0).get("phone"))).contains("****");
    }

    @Test
    void readerAccountCannotWrite() {
        assertThatThrownBy(() -> readerJdbcTemplate.update("DELETE FROM order_items"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void truncatesAtConfiguredMaxRows() {
        QueryRows rows = executor.execute(
                "SELECT a.id FROM order_items a CROSS JOIN order_items b");

        assertThat(rows.rowCount()).isEqualTo(200);
        assertThat(rows.truncated()).isTrue();
    }
}
