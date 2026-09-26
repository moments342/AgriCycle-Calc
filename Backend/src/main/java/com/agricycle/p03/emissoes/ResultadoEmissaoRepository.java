package com.agricycle.p03.emissoes;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResultadoEmissaoRepository extends JpaRepository<ResultadoEmissao, UUID> {

    List<ResultadoEmissao> findAllByCadastroIdOrderByCriadoEmAscIdAsc(UUID cadastroId);

    Optional<ResultadoEmissao> findFirstByCadastroIdAndAtivoTrue(UUID cadastroId);

    List<ResultadoEmissao> findAllByCadastro_Usuario_IdAndAtivoTrue(UUID usuarioId);

    List<ResultadoEmissao> findAllByCadastroIdAndAtivoTrue(UUID cadastroId);
}
