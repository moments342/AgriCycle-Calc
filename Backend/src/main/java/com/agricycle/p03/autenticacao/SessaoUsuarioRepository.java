package com.agricycle.p03.autenticacao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SessaoUsuarioRepository extends JpaRepository<SessaoUsuario, UUID> {

    @EntityGraph(attributePaths = "usuario")
    Optional<SessaoUsuario> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update SessaoUsuario s set s.revogada = true where s.usuario.id = :id and s.revogada = false")
    void revogarSessoes(@Param("id") UUID id);
}
