package com.agricycle.p03.emissoes;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RespostaEmissaoRepository extends JpaRepository<RespostaEmissao, UUID> {

    List<RespostaEmissao> findAllByCadastroId(UUID cadastroId);

    void deleteAllByCadastroId(UUID cadastroId);
}
