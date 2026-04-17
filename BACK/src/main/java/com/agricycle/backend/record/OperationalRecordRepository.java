package com.agricycle.backend.record;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OperationalRecordRepository extends JpaRepository<OperationalRecord, UUID> {

    @Override
    @EntityGraph(attributePaths = {"plot", "cropPeriod", "items"})
    List<OperationalRecord> findAll();

    @Override
    @EntityGraph(attributePaths = {"plot", "cropPeriod", "items"})
    Optional<OperationalRecord> findById(UUID id);

    @EntityGraph(attributePaths = {"plot", "cropPeriod", "items"})
    Optional<OperationalRecord> findByIdAndPlotFarmOwnerId(UUID id, UUID ownerId);

    @EntityGraph(attributePaths = {"plot", "cropPeriod", "items"})
    List<OperationalRecord> findByPlotFarmOwnerIdOrderByApplicationDateDesc(UUID ownerId);

    @EntityGraph(attributePaths = {"plot", "cropPeriod", "items"})
    List<OperationalRecord> findByPlotIdOrderByApplicationDateDesc(UUID plotId);

    @EntityGraph(attributePaths = {"plot", "cropPeriod", "items"})
    List<OperationalRecord> findByPlotIdAndPlotFarmOwnerIdOrderByApplicationDateDesc(UUID plotId, UUID ownerId);

    @EntityGraph(attributePaths = {"plot", "cropPeriod", "items"})
    List<OperationalRecord> findByCropPeriodIdOrderByApplicationDateDesc(UUID cropPeriodId);

    @EntityGraph(attributePaths = {"plot", "cropPeriod", "items"})
    List<OperationalRecord> findByCropPeriodIdAndPlotFarmOwnerIdOrderByApplicationDateDesc(UUID cropPeriodId, UUID ownerId);

    @EntityGraph(attributePaths = {"plot", "cropPeriod", "items"})
    List<OperationalRecord> findByPlotIdAndCropPeriodIdOrderByApplicationDateDesc(UUID plotId, UUID cropPeriodId);

    @EntityGraph(attributePaths = {"plot", "cropPeriod", "items"})
    List<OperationalRecord> findByPlotIdAndCropPeriodIdAndPlotFarmOwnerIdOrderByApplicationDateDesc(
            UUID plotId,
            UUID cropPeriodId,
            UUID ownerId
    );
}
