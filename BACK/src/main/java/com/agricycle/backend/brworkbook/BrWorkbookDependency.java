package com.agricycle.backend.brworkbook;

public record BrWorkbookDependency(
        String sourceVersion,
        String sheet,
        String dependsOnSheet,
        int referenceCount,
        String dependencyType
) {
}
