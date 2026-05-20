package com.agricycle.p03.culturas;

import com.agricycle.p03.comum.StatusRegistro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CulturaRepository extends JpaRepository<Cultura, UUID> {

    List<Cultura> findAllByStatusOrderByNomeAsc(StatusRegistro status);

    Optional<Cultura> findByCodigo(String codigo);
}
