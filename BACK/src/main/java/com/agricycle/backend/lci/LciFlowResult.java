package com.agricycle.backend.lci;

import com.agricycle.backend.brcalc.BrCalcModuleCode;
import com.agricycle.backend.brcalc.BrCalcRunStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record LciFlowResult(
        String contractVersion,
        UUID brCalcRunId,
        UUID sourceRecordId,
        UUID plotId,
        String plotName,
        UUID cropPeriodId,
        String cropName,
        LocalDate applicationDate,
        BigDecimal plotAreaHectares,
        BrCalcRunStatus runStatus,
        Summary summary,
        List<TechnosphereCategoryResult> technosphereCategories,
        List<BiosphereModuleResult> biosphereModules
) {

    public record Summary(
            int totalSourceItems,
            int projectedTechnosphereFlows,
            int projectedBiosphereFlows,
            int completedModules,
            int pendingModules
    ) {
    }

    public record TechnosphereCategoryResult(
            String code,
            String displayName,
            String workbookName,
            String workbookSheetName,
            LciProjectionStatus projectionStatus,
            List<TechnosphereFlowResult> flows
    ) {
    }

    public record TechnosphereFlowResult(
            String flowName,
            BigDecimal quantityPerHectare,
            String unit,
            String sourceWorkbook,
            String sourceSheet,
            PedigreeAssessment pedigree,
            List<UUID> sourceItemIds
    ) {
    }

    public record BiosphereModuleResult(
            BrCalcModuleCode moduleCode,
            String moduleDisplayName,
            String workbookName,
            String workbookSheetName,
            LciProjectionStatus projectionStatus,
            String note,
            List<BiosphereFlowResult> flows
    ) {
    }

    public record BiosphereFlowResult(
            String flowName,
            BigDecimal quantityPerHectare,
            String unit
    ) {
    }
}
