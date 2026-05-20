package com.agricycle.p03.talhoes;

import com.agricycle.p03.comum.EntidadeComId;
import com.agricycle.p03.comum.StatusRegistro;
import com.agricycle.p03.comum.Tempo;
import com.agricycle.p03.culturas.Cultura;
import com.agricycle.p03.fazendas.Fazenda;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "talhoes")
public class Talhao extends EntidadeComId {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fazenda_id", nullable = false)
    private Fazenda fazenda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cultura_id", nullable = false)
    private Cultura cultura;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private BigDecimal hectares;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusRegistro status;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected Talhao() {
    }

    public Talhao(Fazenda fazenda, Cultura cultura, String nome, BigDecimal hectares) {
        this.fazenda = fazenda;
        this.cultura = cultura;
        this.nome = nome;
        this.hectares = hectares;
        this.status = StatusRegistro.ATIVO;
        this.criadoEm = Tempo.agora();
        this.atualizadoEm = this.criadoEm;
    }

    public void atualizar(Cultura cultura, String nome, BigDecimal hectares) {
        this.cultura = cultura;
        this.nome = nome;
        this.hectares = hectares;
        this.atualizadoEm = Tempo.agora();
    }

    public void arquivar() {
        this.status = StatusRegistro.ARQUIVADO;
        this.atualizadoEm = Tempo.agora();
    }

    public Fazenda getFazenda() {
        return fazenda;
    }

    public Cultura getCultura() {
        return cultura;
    }

    public String getNome() {
        return nome;
    }

    public BigDecimal getHectares() {
        return hectares;
    }

    public StatusRegistro getStatus() {
        return status;
    }
}
