package com.querypilot.schema;

import com.querypilot.dto.SchemaCatalog;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SchemaServiceTest {

    @Autowired
    private SchemaService schemaService;

    @Test
    void exposesOnlyWhitelistedTables() {
        SchemaCatalog catalog = schemaService.catalog();

        List<String> tableNames = catalog.tables().stream()
                .map(SchemaCatalog.TableSchema::name)
                .toList();
        assertThat(tableNames).containsExactly(
                "customers", "products", "orders", "order_items", "payments");

        SchemaCatalog.TableSchema customers = catalog.tables().stream()
                .filter(table -> table.name().equals("customers"))
                .findFirst()
                .orElseThrow();
        assertThat(customers.rowCount()).isEqualTo(12);
        assertThat(customers.columns()).extracting(SchemaCatalog.ColumnSchema::name)
                .contains("phone", "email", "city");

        long totalRows = catalog.tables().stream()
                .mapToLong(SchemaCatalog.TableSchema::rowCount)
                .sum();
        assertThat(totalRows).isGreaterThan(100);
    }

    @Test
    void rendersCompactPrompt() {
        String prompt = schemaService.renderPrompt(schemaService.catalog());

        assertThat(prompt).contains("TABLE customers")
                .contains("TABLE orders")
                .contains("total_amount")
                .doesNotContain("query_audit");
    }
}
