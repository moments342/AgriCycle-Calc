package com.agricycle.backend.brcalc;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BrCalcRunRepository extends JpaRepository<BrCalcRun, UUID> {

    @EntityGraph(attributePaths = {"operationalRecord", "operationalRecord.plot", "operationalRecord.cropPeriod", "moduleResults"})
    Optional<BrCalcRun> findByIdAndOperationalRecordPlotFarmOwnerId(UUID id, UUID ownerId);

    @EntityGraph(attributePaths = {"operationalRecord", "operationalRecord.plot", "operationalRecord.cropPeriod", "moduleResults"})
    List<BrCalcRun> findByOperationalRecordPlotFarmOwnerIdOrderByCreatedAtDesc(UUID ownerId);

    @EntityGraph(attributePaths = {"operationalRecord", "operationalRecord.plot", "operationalRecord.cropPeriod", "moduleResults"})
    List<BrCalcRun> findByOperationalRecordIdAndOperationalRecordPlotFarmOwnerIdOrderByCreatedAtDesc(UUID recordId, UUID ownerId);

    @EntityGraph(attributePaths = {"operationalRecord", "operationalRecord.plot", "operationalRecord.cropPeriod", "moduleResults"})
    List<BrCalcRun> findByOperationalRecordIdAndOperationalRecordPlotFarmOwnerId(UUID recordId, UUID ownerId);

    @EntityGraph(attributePaths = {"operationalRecord", "operationalRecord.plot", "operationalRecord.cropPeriod", "moduleResults"})
    List<BrCalcRun> findByOperationalRecordPlotIdAndOperationalRecordCropPeriodIdAndOperationalRecordPlotFarmOwnerId(
            UUID plotId,
            UUID cropPeriodId,
            UUID ownerId
    );
}
