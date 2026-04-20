package com.agricycle.backend.catalog;

public record BrModuleDefinition(
        String code,
        String displayName,
        String status,
        String sourceWorkbook,
        String sourceSheet
) {
}
