package com.agricycle.p03.fazendas;

import com.agricycle.p03.comum.StatusRegistro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FazendaRepository extends JpaRepository<Fazenda, UUID> {

    List<Fazenda> findAllByUsuarioIdAndStatusOrderByNomeAsc(UUID usuarioId, StatusRegistro status);

    Optional<Fazenda> findByIdAndUsuarioId(UUID id, UUID usuarioId);
}
