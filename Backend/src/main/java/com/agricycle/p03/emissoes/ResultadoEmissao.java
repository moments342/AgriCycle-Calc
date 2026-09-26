package com.agricycle.p03.emissoes;

import com.agricycle.p03.comum.EntidadeComId;
import com.agricycle.p03.comum.Tempo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_calculo", nullable = false)
    private TipoCalculoEmissao tipoCalculo;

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

    @Column(name = "entrada_snapshot", nullable = false)
    private String entradaSnapshot;

    @Column(name = "resultado_json", nullable = false)
    private String resultadoJson;

    @Column(name = "fertilizantes_minerais_kg_nh3_ha", nullable = false)
    private BigDecimal fertilizantesMineraisKgNh3Ha;

    @Column(name = "vinhaca_kg_nh3_ha", nullable = false)
    private BigDecimal vinhacaKgNh3Ha;

    @Column(name = "manure_kg_nh3_ha", nullable = false)
    private BigDecimal manureKgNh3Ha;

    @Column(name = "total_kg_nh3_ha", nullable = false)
    private BigDecimal totalKgNh3Ha;

    @Column(name = "total_kg_nh3_talhao", nullable = false)
    private BigDecimal totalKgNh3Talhao;

    @Column(name = "por_tonelada_kg_nh3", nullable = false)
    private BigDecimal porToneladaKgNh3;

    @Column(name = "co2_capturado_kg_ha", nullable = false)
    private BigDecimal co2CapturadoKgHa;

    @Column(name = "co2_capturado_kg_talhao", nullable = false)
    private BigDecimal co2CapturadoKgTalhao;

    @Column(name = "por_tonelada_kg_co2", nullable = false)
    private BigDecimal porToneladaKgCo2;

    @Column(name = "co2_fossil_kg", nullable = false)
    private BigDecimal co2FossilKg;

    @Column(name = "co2_fossil_kg_ha", nullable = false)
    private BigDecimal co2FossilKgHa;

    @Column(name = "co2_fossil_por_tonelada_kg", nullable = false)
    private BigDecimal co2FossilPorToneladaKg;

    @Column(name = "biomassa_queimada_co2_biogenico_kg", nullable = false)
    private BigDecimal biomassaQueimadaCo2BiogenicoKg;

    @Column(name = "biomassa_queimada_co_kg", nullable = false)
    private BigDecimal biomassaQueimadaCoKg;

    @Column(name = "biomassa_queimada_ch4_kg", nullable = false)
    private BigDecimal biomassaQueimadaCh4Kg;

    @Column(name = "biomassa_queimada_n2o_kg", nullable = false)
    private BigDecimal biomassaQueimadaN2oKg;

    @Column(name = "biomassa_queimada_nox_kg", nullable = false)
    private BigDecimal biomassaQueimadaNoxKg;

    @Column(name = "fosforo_agua_kg_p_ha_ano", nullable = false)
    private BigDecimal fosforoAguaKgPHaAno;

    @Column(name = "fosforo_agua_kg_p_talhao_ano", nullable = false)
    private BigDecimal fosforoAguaKgPTalhaoAno;

    @Column(name = "fosforo_agua_por_tonelada_kg_p", nullable = false)
    private BigDecimal fosforoAguaPorToneladaKgP;

    @Column(name = "luc_brluc_co2_kg_ha_ano", nullable = false)
    private BigDecimal lucBrlucCo2KgHaAno;

    @Column(name = "luc_brluc_co2_kg_talhao_ano", nullable = false)
    private BigDecimal lucBrlucCo2KgTalhaoAno;

    @Column(name = "luc_brluc_co2_por_tonelada_kg", nullable = false)
    private BigDecimal lucBrlucCo2PorToneladaKg;

    @Column(name = "status_calculo", nullable = false)
    private String statusCalculo;

    private String alertas;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    protected ResultadoEmissao() {
    }

    ResultadoEmissao(CadastroEmissao cadastro, ResultadoGerado resultado) {
        this.cadastro = cadastro;
        this.ativo = true;
        this.tipoCalculo = resultado.tipoCalculo();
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
        this.entradaSnapshot = resultado.entradaSnapshot();
        this.resultadoJson = resultado.resultadoJson();
        this.fertilizantesMineraisKgNh3Ha = resultado.fertilizantesMineraisKgNh3Ha();
        this.vinhacaKgNh3Ha = resultado.vinhacaKgNh3Ha();
        this.manureKgNh3Ha = resultado.manureKgNh3Ha();
        this.totalKgNh3Ha = resultado.totalKgNh3Ha();
        this.totalKgNh3Talhao = resultado.totalKgNh3Talhao();
        this.porToneladaKgNh3 = resultado.porToneladaKgNh3();
        this.co2CapturadoKgHa = resultado.co2CapturadoKgHa();
        this.co2CapturadoKgTalhao = resultado.co2CapturadoKgTalhao();
        this.porToneladaKgCo2 = resultado.porToneladaKgCo2();
        this.co2FossilKg = resultado.co2FossilKg();
        this.co2FossilKgHa = resultado.co2FossilKgHa();
        this.co2FossilPorToneladaKg = resultado.co2FossilPorToneladaKg();
        this.biomassaQueimadaCo2BiogenicoKg = resultado.biomassaQueimadaCo2BiogenicoKg();
        this.biomassaQueimadaCoKg = resultado.biomassaQueimadaCoKg();
        this.biomassaQueimadaCh4Kg = resultado.biomassaQueimadaCh4Kg();
        this.biomassaQueimadaN2oKg = resultado.biomassaQueimadaN2oKg();
        this.biomassaQueimadaNoxKg = resultado.biomassaQueimadaNoxKg();
        this.fosforoAguaKgPHaAno = resultado.fosforoAguaKgPHaAno();
        this.fosforoAguaKgPTalhaoAno = resultado.fosforoAguaKgPTalhaoAno();
        this.fosforoAguaPorToneladaKgP = resultado.fosforoAguaPorToneladaKgP();
        this.lucBrlucCo2KgHaAno = resultado.lucBrlucCo2KgHaAno();
        this.lucBrlucCo2KgTalhaoAno = resultado.lucBrlucCo2KgTalhaoAno();
        this.lucBrlucCo2PorToneladaKg = resultado.lucBrlucCo2PorToneladaKg();
        this.statusCalculo = resultado.statusCalculo();
        this.alertas = resultado.alertas();
        this.criadoEm = Tempo.agora();
    }

    public void desativar() {
        this.ativo = false;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public String getFazendaNomeSnapshot() { return fazendaNomeSnapshot; }
    public String getTalhaoNomeSnapshot() { return talhaoNomeSnapshot; }
    public String getEntradaSnapshot() { return entradaSnapshot; }
    public LocalDateTime getCriadoEm() { return criadoEm; }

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

    public String getResultadoJson() {
        return resultadoJson;
    }

    public TipoCalculoEmissao getTipoCalculo() {
        return tipoCalculo;
    }

    public BigDecimal getFertilizantesMineraisKgNh3Ha() {
        return fertilizantesMineraisKgNh3Ha;
    }

    public BigDecimal getVinhacaKgNh3Ha() {
        return vinhacaKgNh3Ha;
    }

    public BigDecimal getManureKgNh3Ha() {
        return manureKgNh3Ha;
    }

    public BigDecimal getTotalKgNh3Ha() {
        return totalKgNh3Ha;
    }

    public BigDecimal getTotalKgNh3Talhao() {
        return totalKgNh3Talhao;
    }

    public BigDecimal getPorToneladaKgNh3() {
        return porToneladaKgNh3;
    }

    public BigDecimal getCo2CapturadoKgHa() {
        return co2CapturadoKgHa;
    }

    public BigDecimal getCo2CapturadoKgTalhao() {
        return co2CapturadoKgTalhao;
    }

    public BigDecimal getPorToneladaKgCo2() {
        return porToneladaKgCo2;
    }

    public BigDecimal getCo2FossilKg() {
        return co2FossilKg;
    }

    public BigDecimal getCo2FossilKgHa() {
        return co2FossilKgHa;
    }

    public BigDecimal getCo2FossilPorToneladaKg() {
        return co2FossilPorToneladaKg;
    }

    public BigDecimal getBiomassaQueimadaCo2BiogenicoKg() {
        return biomassaQueimadaCo2BiogenicoKg;
    }

    public BigDecimal getBiomassaQueimadaCoKg() {
        return biomassaQueimadaCoKg;
    }

    public BigDecimal getBiomassaQueimadaCh4Kg() {
        return biomassaQueimadaCh4Kg;
    }

    public BigDecimal getBiomassaQueimadaN2oKg() {
        return biomassaQueimadaN2oKg;
    }

    public BigDecimal getBiomassaQueimadaNoxKg() {
        return biomassaQueimadaNoxKg;
    }

    public BigDecimal getFosforoAguaKgPHaAno() {
        return fosforoAguaKgPHaAno;
    }

    public BigDecimal getFosforoAguaKgPTalhaoAno() {
        return fosforoAguaKgPTalhaoAno;
    }

    public BigDecimal getFosforoAguaPorToneladaKgP() {
        return fosforoAguaPorToneladaKgP;
    }

    public BigDecimal getLucBrlucCo2KgHaAno() {
        return lucBrlucCo2KgHaAno;
    }

    public BigDecimal getLucBrlucCo2KgTalhaoAno() {
        return lucBrlucCo2KgTalhaoAno;
    }

    public BigDecimal getLucBrlucCo2PorToneladaKg() {
        return lucBrlucCo2PorToneladaKg;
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
}
