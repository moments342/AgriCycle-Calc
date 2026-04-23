package com.agricycle.backend.lci;

public record PedigreeAssessment(
        Integer reliability,
        Integer completeness,
        Integer temporalDifference,
        Integer geographicalDifference,
        Integer technologicalDifference
) {
}
