package com.agricycle.backend.crop;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CropPeriodRepository extends JpaRepository<CropPeriod, UUID> {

    @Override
    @EntityGraph(attributePaths = "plot")
    List<CropPeriod> findAll();

    @Override
    @EntityGraph(attributePaths = "plot")
    Optional<CropPeriod> findById(UUID id);

    @EntityGraph(attributePaths = "plot")
    List<CropPeriod> findByPlotIdOrderByStartDateDesc(UUID plotId);

    @EntityGraph(attributePaths = "plot")
    List<CropPeriod> findByPlotFarmOwnerIdOrderByStartDateDesc(UUID ownerId);

    @EntityGraph(attributePaths = "plot")
    List<CropPeriod> findByPlotIdAndPlotFarmOwnerIdOrderByStartDateDesc(UUID plotId, UUID ownerId);

    @EntityGraph(attributePaths = "plot")
    Optional<CropPeriod> findByIdAndPlotFarmOwnerId(UUID id, UUID ownerId);

    @Query("""
            select case when count(cp) > 0 then true else false end
            from CropPeriod cp
            where cp.plot.id = :plotId
              and (cp.endDate is null or cp.endDate >= :startDate)
              and cp.startDate <= :endDate
            """)
    boolean existsOverlappingPeriod(UUID plotId, LocalDate startDate, LocalDate endDate);

    @Query("""
            select case when count(cp) > 0 then true else false end
            from CropPeriod cp
            where cp.plot.id = :plotId
              and cp.endDate is null
              or (cp.plot.id = :plotId and cp.endDate >= :startDate)
            """)
    boolean existsOverlappingOpenEndedPeriod(UUID plotId, LocalDate startDate);
}
