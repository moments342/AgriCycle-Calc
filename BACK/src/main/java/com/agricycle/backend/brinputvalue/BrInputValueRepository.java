package com.agricycle.backend.brinputvalue;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BrInputValueRepository extends JpaRepository<BrInputValue, UUID> {

    @EntityGraph(attributePaths = {"farm", "plot", "cropPeriod"})
    List<BrInputValue> findByOwnerIdAndFarmIdAndPlotIdAndCropPeriodIdOrderByFieldKey(
            UUID ownerId,
            UUID farmId,
            UUID plotId,
            UUID cropPeriodId
    );
}
