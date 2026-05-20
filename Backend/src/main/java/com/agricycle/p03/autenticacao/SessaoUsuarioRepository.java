package com.agricycle.p03.autenticacao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.Optional;
import java.util.UUID;

public interface SessaoUsuarioRepository extends JpaRepository<SessaoUsuario, UUID> {

    @EntityGraph(attributePaths = "usuario")
    Optional<SessaoUsuario> findByTokenHash(String tokenHash);
}
