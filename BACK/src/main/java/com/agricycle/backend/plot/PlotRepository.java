package com.agricycle.backend.plot;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlotRepository extends JpaRepository<Plot, UUID> {

    @Override
    @EntityGraph(attributePaths = "farm")
    List<Plot> findAll();

    @Override
    @EntityGraph(attributePaths = "farm")
    Optional<Plot> findById(UUID id);

    @EntityGraph(attributePaths = "farm")
    List<Plot> findByFarmId(UUID farmId);

    @EntityGraph(attributePaths = "farm")
    List<Plot> findByFarmOwnerId(UUID ownerId);

    @EntityGraph(attributePaths = "farm")
    List<Plot> findByFarmIdAndFarmOwnerId(UUID farmId, UUID ownerId);

    @EntityGraph(attributePaths = "farm")
    Optional<Plot> findByIdAndFarmOwnerId(UUID id, UUID ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "farm")
    Optional<Plot> findByIdAndFarmOwnerIdForUpdate(UUID id, UUID ownerId);

    @Query("select coalesce(sum(p.areaHectares), 0) from Plot p where p.farm.id = :farmId")
    BigDecimal sumAreaHectaresByFarmId(UUID farmId);
}
