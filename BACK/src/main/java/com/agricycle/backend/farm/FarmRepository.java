package com.agricycle.backend.farm;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FarmRepository extends JpaRepository<Farm, UUID> {

    @Override
    @EntityGraph(attributePaths = "owner")
    List<Farm> findAll();

    @Override
    @EntityGraph(attributePaths = "owner")
    Optional<Farm> findById(UUID id);

    @EntityGraph(attributePaths = "owner")
    List<Farm> findByOwnerId(UUID ownerId);

    @EntityGraph(attributePaths = "owner")
    Optional<Farm> findByIdAndOwnerId(UUID id, UUID ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "owner")
    @Query("select f from Farm f where f.id = :id and f.owner.id = :ownerId")
    Optional<Farm> lockByIdAndOwnerId(UUID id, UUID ownerId);
}
