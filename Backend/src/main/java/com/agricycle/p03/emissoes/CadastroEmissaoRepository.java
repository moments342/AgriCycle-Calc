package com.agricycle.p03.emissoes;

import com.agricycle.p03.comum.StatusRegistro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CadastroEmissaoRepository extends JpaRepository<CadastroEmissao, UUID> {

    List<CadastroEmissao> findAllByUsuarioIdOrderByDataReferenciaDesc(UUID usuarioId);

    Optional<CadastroEmissao> findByIdAndUsuarioId(UUID id, UUID usuarioId);

    List<CadastroEmissao> findAllByUsuarioIdAndStatusOrderByDataReferenciaDesc(UUID usuarioId, StatusRegistro status);
}
