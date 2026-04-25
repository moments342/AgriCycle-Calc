package com.agricycle.backend.brworkbook;

public record BrWorkbookSection(
        String sourceVersion,
        String sheet,
        String section,
        int startRow,
        String description
) {
}
