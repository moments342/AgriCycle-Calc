package com.agricycle.backend.brcalc;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BrCalcInputSnapshotRepository extends JpaRepository<BrCalcInputSnapshot, UUID> {

    Optional<BrCalcInputSnapshot> findByBrCalcRunId(UUID brCalcRunId);

    void deleteByBrCalcRunId(UUID brCalcRunId);
}
