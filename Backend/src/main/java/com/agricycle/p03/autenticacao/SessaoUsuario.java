package com.agricycle.p03.autenticacao;

import com.agricycle.p03.comum.EntidadeComId;
import com.agricycle.p03.comum.Tempo;
import com.agricycle.p03.usuarios.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "sessoes_usuario")
public class SessaoUsuario extends EntidadeComId {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "expira_em", nullable = false)
    private LocalDateTime expiraEm;

    @Column(nullable = false)
    private boolean revogada;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected SessaoUsuario() {
    }

    public SessaoUsuario(Usuario usuario, String tokenHash, LocalDateTime expiraEm) {
        this.usuario = usuario;
        this.tokenHash = tokenHash;
        this.expiraEm = expiraEm;
        this.revogada = false;
        this.criadaEm = Tempo.agora();
    }

    public void revogar() {
        this.revogada = true;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public LocalDateTime getExpiraEm() {
        return expiraEm;
    }

    public boolean isRevogada() {
        return revogada;
    }
}
