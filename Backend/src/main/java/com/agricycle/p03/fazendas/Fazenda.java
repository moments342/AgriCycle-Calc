package com.agricycle.p03.fazendas;

import com.agricycle.p03.comum.EntidadeComId;
import com.agricycle.p03.comum.StatusRegistro;
import com.agricycle.p03.comum.Tempo;
import com.agricycle.p03.usuarios.Usuario;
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
@Table(name = "fazendas")
public class Fazenda extends EntidadeComId {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private String nome;

    @Column(name = "hectares_totais", nullable = false)
    private BigDecimal hectaresTotais;

    @Column(name = "hectares_produtivos", nullable = false)
    private BigDecimal hectaresProdutivos;

    @Column(name = "produtividade_ton_ha", nullable = false)
    private BigDecimal produtividadeTonHa;

    @Column(nullable = false)
    private String localizacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusRegistro status;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    @Column(name = "atualizada_em", nullable = false)
    private LocalDateTime atualizadaEm;

    protected Fazenda() {
    }

    public Fazenda(Usuario usuario, String nome, BigDecimal hectaresTotais, BigDecimal hectaresProdutivos, BigDecimal produtividadeTonHa, String localizacao) {
        this.usuario = usuario;
        this.nome = nome;
        this.hectaresTotais = hectaresTotais;
        this.hectaresProdutivos = hectaresProdutivos;
        this.produtividadeTonHa = produtividadeTonHa;
        this.localizacao = localizacao;
        this.status = StatusRegistro.ATIVO;
        this.criadaEm = Tempo.agora();
        this.atualizadaEm = this.criadaEm;
    }

    public void atualizar(String nome, BigDecimal hectaresTotais, BigDecimal hectaresProdutivos, BigDecimal produtividadeTonHa, String localizacao) {
        this.nome = nome;
        this.hectaresTotais = hectaresTotais;
        this.hectaresProdutivos = hectaresProdutivos;
        this.produtividadeTonHa = produtividadeTonHa;
        this.localizacao = localizacao;
        this.atualizadaEm = Tempo.agora();
    }

    public void arquivar() {
        this.status = StatusRegistro.ARQUIVADO;
        this.atualizadaEm = Tempo.agora();
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getNome() {
        return nome;
    }

    public BigDecimal getHectaresTotais() {
        return hectaresTotais;
    }

    public BigDecimal getHectaresProdutivos() {
        return hectaresProdutivos;
    }

    public BigDecimal getProdutividadeTonHa() {
        return produtividadeTonHa;
    }

    public String getLocalizacao() {
        return localizacao;
    }

    public StatusRegistro getStatus() {
        return status;
    }
}
