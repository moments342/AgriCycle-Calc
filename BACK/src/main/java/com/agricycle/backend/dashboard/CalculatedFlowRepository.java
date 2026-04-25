package com.agricycle.backend.dashboard;

import com.agricycle.backend.brcalc.BrCalcRunStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface CalculatedFlowRepository extends JpaRepository<CalculatedFlow, UUID> {

    void deleteByBrCalcRunId(UUID brCalcRunId);

    void deleteByOperationalRecordId(UUID operationalRecordId);

    List<CalculatedFlow> findByBrCalcRunIdOrderByFlowTypeAscModuleCodeAscFlowNameAsc(UUID brCalcRunId);

    @EntityGraph(attributePaths = {"farm", "plot", "brCalcRun"})
    @Query("""
            select flow from CalculatedFlow flow
            where flow.owner.id = :ownerId
              and flow.brCalcRun.status <> :staleStatus
              and (:fromDate is null or flow.applicationDate >= :fromDate)
              and (:toDate is null or flow.applicationDate <= :toDate)
              and (:yearValue is null or flow.yearValue = :yearValue)
              and (:farmId is null or flow.farm.id = :farmId)
              and (:plotId is null or flow.plot.id = :plotId)
            """)
    List<CalculatedFlow> findDashboardFlows(
            UUID ownerId,
            BrCalcRunStatus staleStatus,
            LocalDate fromDate,
            LocalDate toDate,
            Integer yearValue,
            UUID farmId,
            UUID plotId
    );
}
