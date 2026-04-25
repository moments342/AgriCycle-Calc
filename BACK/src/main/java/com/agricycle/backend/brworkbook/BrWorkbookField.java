package com.agricycle.backend.brworkbook;

public record BrWorkbookField(
        String fieldKey,
        String sourceVersion,
        String sheet,
        String cell,
        String section,
        String label,
        String unit,
        BrWorkbookFieldType type,
        boolean required,
        boolean calculated,
        String defaultValue,
        String sourceFormula,
        String helpText
) {
}
