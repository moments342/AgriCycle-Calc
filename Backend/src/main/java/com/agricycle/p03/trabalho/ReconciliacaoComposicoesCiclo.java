package com.agricycle.p03.trabalho;

import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaResultado;
import com.agricycle.p03.emissoes.no2.No2Resultado;
import com.agricycle.p03.emissoes.n2oar.N2OArResultado;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

/** Reconcilia somente resultados completos do mesmo Ciclo/lote, sem criar fluxos canônicos. ADR 0026. */
@Component
class ReconciliacaoComposicoesCiclo {
    private final ObjectMapper json;

    ReconciliacaoComposicoesCiclo(ObjectMapper json) { this.json = json; }

    ObjectNode nox(CiclosService.Ciclo ciclo, No2Resultado no2, UUID snapshotNo2,
                   BiomassaQueimadaResultado biomassa, UUID snapshotBiomassa, JsonNode adaptacaoQueima) {
        ObjectNode resultado = contexto(ciclo, adaptacaoQueima, "NOX_COMO_NO2", "CICLO");
        if (no2 == null || biomassa == null || snapshotNo2 == null || snapshotBiomassa == null)
            return bloquear(resultado, "PENDENTE_COMPONENTE_OBRIGATORIO", "Falta uma parcela válida de NO₂ ou de queima no mesmo cálculo.");
        if (!mesmaArea(ciclo, no2.hectaresTalhao(), adaptacaoQueima))
            return bloquear(resultado, "ESCOPO_TERRITORIAL_INCOMPATIVEL", "As parcelas não cobrem a mesma área do Ciclo.");

        // Andreae e Merlet (2001), tabela 1, p. 959: NOx como NO. A base NO2 usa 46/30.
        BigDecimal queimaComoNo2 = biomassa.emissoes().noxKg().multiply(BigDecimal.valueOf(46))
                .divide(BigDecimal.valueOf(30), 36, RoundingMode.HALF_UP);
        var parcelas = resultado.putArray("parcelas");
        parcelas.add(parcela("NO2_AR", "NO2", "NO2", no2.emissaoNo2KgTalhao(),
                no2.emissaoNo2KgTalhao(), snapshotNo2, 1, 1));
        parcelas.add(parcela("NOX_BIOMASSA_AR", "NOx", "NOX_COMO_NO", biomassa.emissoes().noxKg(),
                queimaComoNo2, snapshotBiomassa, 46, 30));
        return resultado.put("validacao", "COMPATIVEL")
                .put("quantidadeComposta", escala(no2.emissaoNo2KgTalhao().add(queimaComoNo2)))
                .put("explicacao", "Massa absoluta no território e período do Ciclo. NOx da queima expresso na base NO₂ por 46/30.");
    }

    ObjectNode n2o(CiclosService.Ciclo ciclo, N2OArResultado n2o, UUID snapshotN2o,
                   BiomassaQueimadaResultado biomassa, UUID snapshotBiomassa, JsonNode adaptacaoQueima) {
        ObjectNode resultado = contexto(ciclo, adaptacaoQueima, "N2O", "ANUAL")
                .put("regraPeriodo", "ANO_CIVIL_COMPLETO");
        if (n2o == null || biomassa == null || snapshotN2o == null || snapshotBiomassa == null)
            return bloquear(resultado, "PENDENTE_COMPONENTE_OBRIGATORIO", "Falta uma parcela válida de N₂O ou de queima no mesmo cálculo.");
        if (!mesmaArea(ciclo, n2o.hectaresTalhao(), adaptacaoQueima))
            return bloquear(resultado, "ESCOPO_TERRITORIAL_INCOMPATIVEL", "As parcelas não cobrem a mesma área do Ciclo.");
        LocalDate inicio = LocalDate.parse(ciclo.documento().dataInicial());
        LocalDate fim = LocalDate.parse(ciclo.documento().dataFinal());
        // Convenção de suporte do produto: não inferir cobertura anual a partir do número de dias.
        if (!inicio.equals(LocalDate.of(inicio.getYear(), 1, 1))
                || !fim.equals(LocalDate.of(inicio.getYear(), 12, 31)))
            return bloquear(resultado, "PERIODO_ANUAL_INCOMPATIVEL",
                    "N₂O do solo está em base anual. A composição exige um Ciclo de 1º de janeiro a 31 de dezembro do mesmo ano; as parcelas foram preservadas, sem rateio por dias.");
        var parcelas = resultado.putArray("parcelas");
        parcelas.add(parcela("N2O_AR", "N2O", "N2O", n2o.n2oTotalKg(), n2o.n2oTotalKg(), snapshotN2o, 1, 1));
        parcelas.add(parcela("N2O_BIOMASSA_AR", "N2O", "N2O", biomassa.emissoes().n2oKg(),
                biomassa.emissoes().n2oKg(), snapshotBiomassa, 1, 1));
        return resultado.put("validacao", "COMPATIVEL").put("anoReferencia", inicio.getYear())
                .put("quantidadeComposta", escala(n2o.n2oTotalKg().add(biomassa.emissoes().n2oKg())))
                .put("explicacao", "Parcela anual do solo e queimas declaradas no mesmo ano civil e território. Cada ocorrência é contada uma vez.");
    }

    private ObjectNode contexto(CiclosService.Ciclo ciclo, JsonNode adaptacaoQueima, String baseMassa, String baseTemporal) {
        var documento = ciclo.documento();
        ObjectNode resultado = json.createObjectNode().put("versao", "reconciliacao-composicoes-v1")
                .put("papel", "PROJECAO_RECONCILIADA").put("unidade", "kg")
                .put("baseMassa", baseMassa).put("baseTemporal", baseTemporal)
                .put("cicloId", ciclo.id().toString()).put("areaAtividadeHa", new BigDecimal(documento.area().valor()))
                .put("dataInicial", documento.dataInicial()).put("dataFinal", documento.dataFinal())
                .put("origemPeriodoQueima", "PERIODO_DECLARADO_DO_CICLO")
                .put("referenciaMetodologica", "ADR-0026");
        resultado.set("talhaoIds", json.valueToTree(documento.talhaoIds()));
        var ocorrencias = resultado.putArray("ocorrencias");
        var cobertura = resultado.putArray("coberturaQueima");
        adaptacaoQueima.path("origensQueima").forEach(origem -> {
            cobertura.add(origem.deepCopy());
            if ("INFORMADO".equals(origem.path("declaracao").asText())) ocorrencias.add(origem.deepCopy());
        });
        return resultado;
    }

    private boolean mesmaArea(CiclosService.Ciclo ciclo, BigDecimal areaSolo, JsonNode adaptacaoQueima) {
        BigDecimal area = new BigDecimal(ciclo.documento().area().valor());
        return area.compareTo(areaSolo) == 0 && adaptacaoQueima.path("areaHa").isNumber()
                && area.compareTo(adaptacaoQueima.path("areaHa").decimalValue()) == 0;
    }

    private ObjectNode parcela(String fluxo, String substancia, String baseMassaFonte, BigDecimal massaFonte,
                                BigDecimal massaComum, UUID snapshotId, int numerador, int denominador) {
        return json.createObjectNode().put("codigoFluxo", fluxo).put("substancia", substancia)
                .put("snapshotId", snapshotId.toString()).put("baseMassaFonte", baseMassaFonte)
                .put("quantidadeAbsolutaFonte", massaFonte).put("unidade", "kg")
                .put("fatorNumerador", numerador).put("fatorDenominador", denominador)
                .put("quantidadeNaBaseComum", escala(massaComum));
    }

    private ObjectNode bloquear(ObjectNode resultado, String validacao, String explicacao) {
        return resultado.put("validacao", validacao).put("explicacao", explicacao);
    }

    private BigDecimal escala(BigDecimal valor) { return valor.setScale(6, RoundingMode.HALF_UP); }
}
