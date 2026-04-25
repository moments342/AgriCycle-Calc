package com.agricycle.backend.brcalc;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BrCalcIntermediateRepository extends JpaRepository<BrCalcIntermediate, UUID> {

    List<BrCalcIntermediate> findByBrCalcRunIdOrderByModuleCodeAscSourceCellAsc(UUID brCalcRunId);

    void deleteByBrCalcRunId(UUID brCalcRunId);
}
