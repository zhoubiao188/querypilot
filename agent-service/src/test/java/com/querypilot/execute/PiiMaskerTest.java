package com.querypilot.execute;

import com.querypilot.dto.ColumnMeta;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PiiMaskerTest {

    private final PiiMasker masker = new PiiMasker();

    @Test
    void masksPhoneEmailAndIdCard() {
        List<ColumnMeta> columns = List.of(
                new ColumnMeta("phone", "CHARACTER VARYING"),
                new ColumnMeta("email", "CHARACTER VARYING"),
                new ColumnMeta("product", "CHARACTER VARYING"),
                new ColumnMeta("id_card", "CHARACTER VARYING"));

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("phone", "13800001001");
        row.put("email", "zhangwei@example.com");
        row.put("product", "机械键盘");
        row.put("id_card", "110101199001011234");

        List<Map<String, Object>> rows = new ArrayList<>(List.of(row));
        PiiMasker.MaskResult result = masker.mask(columns, rows);

        assertThat(row.get("phone")).isEqualTo("138****1001");
        assertThat(row.get("email")).isEqualTo("z***@example.com");
        assertThat(row.get("product")).isEqualTo("机械键盘");
        assertThat(row.get("id_card")).isEqualTo("110101********1234");
        assertThat(result.maskedCells()).isEqualTo(3);
        assertThat(result.maskedColumns()).containsExactly("phone", "email", "id_card");
    }

    @Test
    void masksByValueShapeWhenColumnNameIsUnknown() {
        List<ColumnMeta> columns = List.of(new ColumnMeta("contact", "CHARACTER VARYING"));
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("contact", "13900001002");

        List<Map<String, Object>> rows = new ArrayList<>(List.of(row));
        PiiMasker.MaskResult result = masker.mask(columns, rows);

        assertThat(row.get("contact")).isEqualTo("139****1002");
        assertThat(result.maskedCells()).isEqualTo(1);
    }

    @Test
    void leavesNormalBusinessTextUntouched() {
        List<ColumnMeta> columns = List.of(new ColumnMeta("category", "CHARACTER VARYING"));
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("category", "数码");

        List<Map<String, Object>> rows = new ArrayList<>(List.of(row));
        PiiMasker.MaskResult result = masker.mask(columns, rows);

        assertThat(row.get("category")).isEqualTo("数码");
        assertThat(result.maskedCells()).isZero();
    }
}
