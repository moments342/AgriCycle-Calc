package com.agricycle.p03.talhoes;

import com.agricycle.p03.comum.StatusRegistro;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TalhaoRepository extends JpaRepository<Talhao, UUID> {

    @EntityGraph(attributePaths = {"fazenda", "cultura"})
    List<Talhao> findAllByFazendaIdAndStatusOrderByNomeAsc(UUID fazendaId, StatusRegistro status);

    @EntityGraph(attributePaths = {"fazenda", "cultura"})
    Optional<Talhao> findByIdAndFazendaUsuarioId(UUID id, UUID usuarioId);
}
