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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "resultados_emissao")
public class ResultadoEmissao extends EntidadeComId {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cadastro_id", nullable = false)
    private CadastroEmissao cadastro;

    @Column(nullable = false)
    private boolean ativo;

    @Column(name = "versao_motor", nullable = false)
    private String versaoMotor;

    @Column(name = "data_referencia", nullable = false)
    private LocalDate dataReferencia;

    @Column(name = "fazenda_id_snapshot", nullable = false)
    private UUID fazendaIdSnapshot;

    @Column(name = "fazenda_nome_snapshot", nullable = false)
    private String fazendaNomeSnapshot;

    @Column(name = "talhao_id_snapshot", nullable = false)
    private UUID talhaoIdSnapshot;

    @Column(name = "talhao_nome_snapshot", nullable = false)
    private String talhaoNomeSnapshot;

    @Column(name = "cultura_id_snapshot", nullable = false)
    private UUID culturaIdSnapshot;

    @Column(name = "cultura_nome_snapshot", nullable = false)
    private String culturaNomeSnapshot;

    @Column(name = "hectares_talhao_snapshot", nullable = false)
    private BigDecimal hectaresTalhaoSnapshot;

    @Column(name = "produtividade_ton_ha_snapshot", nullable = false)
    private BigDecimal produtividadeTonHaSnapshot;

    @Column(name = "respostas_snapshot", nullable = false)
    private String respostasSnapshot;

    @Column(name = "emissao_total_kg_co2e", nullable = false)
    private BigDecimal emissaoTotalKgCo2e;

    @Column(name = "emissao_por_hectare_kg_co2e", nullable = false)
    private BigDecimal emissaoPorHectareKgCo2e;

    @Column(name = "emissao_por_tonelada_kg_co2e", nullable = false)
    private BigDecimal emissaoPorToneladaKgCo2e;

    @Column(name = "status_calculo", nullable = false)
    private String statusCalculo;

    private String alertas;

    @Column(name = "valores_padrao")
    private String valoresPadrao;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    protected ResultadoEmissao() {
    }

    public ResultadoEmissao(CadastroEmissao cadastro, ResultadoGerado resultado) {
        this.cadastro = cadastro;
        this.ativo = true;
        this.versaoMotor = resultado.versaoMotor();
        this.dataReferencia = resultado.dataReferencia();
        this.fazendaIdSnapshot = resultado.fazendaIdSnapshot();
        this.fazendaNomeSnapshot = resultado.fazendaNomeSnapshot();
        this.talhaoIdSnapshot = resultado.talhaoIdSnapshot();
        this.talhaoNomeSnapshot = resultado.talhaoNomeSnapshot();
        this.culturaIdSnapshot = resultado.culturaIdSnapshot();
        this.culturaNomeSnapshot = resultado.culturaNomeSnapshot();
        this.hectaresTalhaoSnapshot = resultado.hectaresTalhaoSnapshot();
        this.produtividadeTonHaSnapshot = resultado.produtividadeTonHaSnapshot();
        this.respostasSnapshot = resultado.respostasSnapshot();
        this.emissaoTotalKgCo2e = resultado.emissaoTotalKgCo2e();
        this.emissaoPorHectareKgCo2e = resultado.emissaoPorHectareKgCo2e();
        this.emissaoPorToneladaKgCo2e = resultado.emissaoPorToneladaKgCo2e();
        this.statusCalculo = resultado.statusCalculo();
        this.alertas = resultado.alertas();
        this.valoresPadrao = resultado.valoresPadrao();
        this.criadoEm = Tempo.agora();
    }

    public void desativar() {
        this.ativo = false;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public LocalDate getDataReferencia() {
        return dataReferencia;
    }

    public UUID getFazendaIdSnapshot() {
        return fazendaIdSnapshot;
    }

    public UUID getTalhaoIdSnapshot() {
        return talhaoIdSnapshot;
    }

    public UUID getCulturaIdSnapshot() {
        return culturaIdSnapshot;
    }

    public String getCulturaNomeSnapshot() {
        return culturaNomeSnapshot;
    }

    public BigDecimal getHectaresTalhaoSnapshot() {
        return hectaresTalhaoSnapshot;
    }

    public BigDecimal getProdutividadeTonHaSnapshot() {
        return produtividadeTonHaSnapshot;
    }

    public BigDecimal getEmissaoTotalKgCo2e() {
        return emissaoTotalKgCo2e;
    }

    public BigDecimal getEmissaoPorHectareKgCo2e() {
        return emissaoPorHectareKgCo2e;
    }

    public BigDecimal getEmissaoPorToneladaKgCo2e() {
        return emissaoPorToneladaKgCo2e;
    }

    public String getVersaoMotor() {
        return versaoMotor;
    }

    public String getStatusCalculo() {
        return statusCalculo;
    }

    public String getAlertas() {
        return alertas;
    }

    public String getValoresPadrao() {
        return valoresPadrao;
    }
}
