package com.agricycle.p03.usuarios;

import com.agricycle.p03.comum.EntidadeComId;
import com.agricycle.p03.comum.Tempo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;
import java.util.Locale;

@Entity
@DynamicUpdate
@Table(name = "usuarios")
public class Usuario extends EntidadeComId {

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "senha_hash", nullable = false)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PapelUsuario papel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusUsuario status;

    @Column(name = "senha_temporaria", nullable = false)
    private boolean senhaTemporaria;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected Usuario() {
    }

    public Usuario(String nome, String email, String senhaHash, PapelUsuario papel, boolean senhaTemporaria) {
        this.nome = nome.strip();
        this.email = normalizarEmail(email);
        this.senhaHash = senhaHash;
        this.papel = papel;
        this.status = StatusUsuario.ATIVO;
        this.senhaTemporaria = senhaTemporaria;
        this.criadoEm = Tempo.agora();
        this.atualizadoEm = this.criadoEm;
    }

    public void atualizarPerfil(PapelUsuario papel, StatusUsuario status) {
        this.papel = papel;
        this.status = status;
        this.atualizadoEm = Tempo.agora();
    }

    public void corrigirCadastro(String nome, String email) {
        this.nome = nome.strip();
        this.email = normalizarEmail(email);
        this.atualizadoEm = Tempo.agora();
    }

    public void trocarSenha(String senhaHash, boolean temporaria) {
        this.senhaHash = senhaHash;
        this.senhaTemporaria = temporaria;
        this.atualizadoEm = Tempo.agora();
    }

    public static String normalizarEmail(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public PapelUsuario getPapel() {
        return papel;
    }

    public StatusUsuario getStatus() {
        return status;
    }

    public boolean isSenhaTemporaria() {
        return senhaTemporaria;
    }
}
