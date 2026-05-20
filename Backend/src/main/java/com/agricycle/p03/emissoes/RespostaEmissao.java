package com.agricycle.p03.emissoes;

import com.agricycle.p03.comum.EntidadeComId;
import com.agricycle.p03.comum.Tempo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "respostas_emissao")
public class RespostaEmissao extends EntidadeComId {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cadastro_id", nullable = false)
    private CadastroEmissao cadastro;

    @Column(nullable = false)
    private String chave;

    @Column(nullable = false)
    private BigDecimal valor;

    @Column(nullable = false)
    private String unidade;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    protected RespostaEmissao() {
    }

    public RespostaEmissao(CadastroEmissao cadastro, String chave, BigDecimal valor, String unidade) {
        this.cadastro = cadastro;
        this.chave = chave;
        this.valor = valor;
        this.unidade = unidade;
        this.criadoEm = Tempo.agora();
    }

    public String getChave() {
        return chave;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public String getUnidade() {
        return unidade;
    }
}
