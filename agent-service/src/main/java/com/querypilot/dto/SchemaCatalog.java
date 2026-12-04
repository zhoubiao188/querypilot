package com.querypilot.dto;

import java.util.List;

public record SchemaCatalog(List<TableSchema> tables) {

    public record TableSchema(String name, long rowCount, List<ColumnSchema> columns) {
    }

    public record ColumnSchema(String name, String type) {
    }
}
