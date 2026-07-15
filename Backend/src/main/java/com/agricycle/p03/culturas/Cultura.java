package com.agricycle.p03.culturas;

import com.agricycle.p03.comum.EntidadeComId;
import com.agricycle.p03.comum.StatusRegistro;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "culturas")
public class Cultura extends EntidadeComId {

    @Column(nullable = false, unique = true)
    private String codigo;

    @Column(nullable = false)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(name = "perfil_fcr", unique = true)
    private PerfilFcrCultura perfilFcr;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusRegistro status;

    protected Cultura() {
    }

    public Cultura(String codigo, String nome) {
        this.codigo = codigo;
        this.nome = nome;
        this.status = StatusRegistro.ATIVO;
    }

    public Cultura(PerfilFcrCultura perfilFcr) {
        this(perfilFcr.getCodigoCultura(), perfilFcr.getNomePlanilha());
        this.perfilFcr = perfilFcr;
    }

    public void sincronizar(PerfilFcrCultura perfilFcr) {
        this.nome = perfilFcr.getNomePlanilha();
        this.perfilFcr = perfilFcr;
        this.status = StatusRegistro.ATIVO;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public PerfilFcrCultura getPerfilFcr() {
        return perfilFcr;
    }

    public StatusRegistro getStatus() {
        return status;
    }
}
