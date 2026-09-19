package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import static com.agricycle.p03.trabalho.PestLciAgricola.Campo.*;
import static com.agricycle.p03.trabalho.PestLciAgricola.valor;

/** Projeção manual versionada. Índices incompatíveis do workbook são somente diagnóstico. */
@Component
class ExecucaoPestLciCiclo {
    static final String MOTOR = "PESTICIDAS_PESTLCI";
    static final String VERSAO = "pestlci-manual-workbook-v1";
    static final String BLOQUEIO = "MAPEAMENTO_PESTLCI_PENDENTE";
    private final ObjectMapper json;
    ExecucaoPestLciCiclo(ObjectMapper json) { this.json = json; }

    ExecucaoMotorCiclo executar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        var resultado = json.createObjectNode();
        var aplicacoes = resultado.putArray("aplicacoes");
        var adaptacao = json.createObjectNode().put("versaoAdaptador", VERSAO)
                .put("unidadeEntrada", "kg/ha").put("baseTemporal", "CICLO")
                .put("origem", "BR - Calc!C322:F322; C496:I496; BR - LCI!D806/D1339/D1510/D1157")
                .put("codigoBloqueio", BLOQUEIO);
        try {
            for (var etapa : documento.etapas()) {
                if (etapa.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
                for (var recorte : RecortesCiclo.daEtapa(documento, etapa, revisao)) {
                    if (recorte.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
                    for (var entrada : recorte.entradas()) {
                        if (entrada.tipo() != DocumentoAgricola.TipoEntrada.DEFENSIVO || entrada.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
                        for (var registro : entrada.pestLci()) {
                            var item = aplicacoes.addObject().put("etapaId", etapa.id().toString()).put("aplicacaoId", entrada.id().toString())
                                    .put("registroId", registro.id().toString()).put("substancia", registro.substancia())
                                    .put("produto", entrada.produto()).put("cas", registro.cas()).put("fonte", registro.fonte()).put("versao", registro.versao())
                                    .put("areaHa", recorte.areaHa()).put("producaoRealTon", recorte.producaoTon());
                            if (recorte.talhaoId() != null) item.put("talhaoId", recorte.talhaoId().toString());
                            item.set("doseDeclarada", json.valueToTree(entrada.quantidade()));
                            item.set("inicial", json.valueToTree(registro.inicial())); item.set("secundaria", json.valueToTree(registro.secundaria()));
                            BigDecimal arInicial = valor(registro.inicial(), AIR);
                            var ar = quantidade(arInicial != null ? arInicial : valor(registro.secundaria(), AIR), recorte.areaHa(), recorte.producaoTon())
                                    .put("origemValor", arInicial != null ? "INICIAL" : "SECUNDARIA").put("celulaFormula", "BR - LCI!D806")
                                    .put("mapeamento", "VALIDADO");
                            item.set("ar", ar);
                            boolean inicialCampo = valor(registro.inicial(), FIELD_SOIL_SURFACE) != null || valor(registro.inicial(), OFF_FIELD_SURFACE) != null;
                            var par = inicialCampo ? registro.inicial() : registro.secundaria();
                            BigDecimal campo = valor(par, FIELD_SOIL_SURFACE), foraCampo = valor(par, OFF_FIELD_SURFACE);
                            BigDecimal foraInicial = valor(registro.inicial(), OFF_FIELD_SURFACE);
                            BigDecimal fora = foraInicial != null ? foraInicial : valor(registro.secundaria(), OFF_FIELD_SURFACE);
                            var diagnosticos = item.putArray("projecoesLegadas");
                            diagnosticos.add(diagnostico("FIELD_SOIL_SURFACE", "BR - LCI!D1339", 12, "M", "soilPh", campo, foraCampo,
                                    inicialCampo ? "INICIAL_CAMPO_MAIS_FORA" : "SECUNDARIA_CAMPO_MAIS_FORA", recorte, revisao));
                            diagnosticos.add(diagnostico("NATURAL_SOIL", "BR - LCI!D1510", 13, "N", "corg", BigDecimal.ZERO, fora,
                                    foraInicial != null ? "INICIAL" : "SECUNDARIA", recorte, revisao));
                            diagnosticos.add(diagnostico("SURFACE_WATER", "BR - LCI!D1157", 14, "O", "agriculturalSoilFactor", BigDecimal.ZERO, fora,
                                    foraInicial != null ? "INICIAL" : "SECUNDARIA", recorte, revisao));
                        }
                    }
                }
            }
            if (aplicacoes.isEmpty()) return null;
            resultado.put("aviso", "Os destinos de solo e água usam colunas incompatíveis na referência. São diagnósticos, excluídos das contribuições válidas. Os vetores inicial e secundário não são somados.");
            return new ExecucaoMotorCiclo(MOTOR, VERSAO, adaptacao, List.of(), resultado, null, true);
        } catch (IllegalArgumentException | ArithmeticException erro) {
            return new ExecucaoMotorCiclo(MOTOR, VERSAO, adaptacao, List.of(), null,
                    "Não foi possível interpretar os valores ou fatores preservados para os resultados PestLCI.", true);
        }
    }

    private ObjectNode diagnostico(String destino, String celula, int indice, String coluna, String chave,
                                  BigDecimal campo, BigDecimal fora, String origem, RecortesCiclo.Recorte recorte,
                                  InventariosService.Revisao revisao) {
        JsonNode fator = revisao.contexto().path("fatoresRegionais").path(chave);
        BigDecimal numero = fator.isNumber() || fator.isTextual() ? new BigDecimal(fator.asText()) : null;
        var d = json.createObjectNode().put("destinoPretendido", destino).put("celulaFormula", celula)
                .put("indiceBusca", indice).put("colunaResolvida", coluna).put("fatorIdentificado", chave)
                .put("origemValor", origem).put("mapeamento", "PENDENTE").put("papel", "DIAGNOSTICO")
                .put("campoKgHa", campo).put("foraCampoKgHa", fora).put("fator", numero);
        if (numero != null) d.setAll(quantidade(campo.add(fora.multiply(numero)), recorte.areaHa(), recorte.producaoTon()));
        return d;
    }
    private ObjectNode quantidade(BigDecimal porHa, BigDecimal area, BigDecimal producaoTon) {
        BigDecimal massa = porHa.multiply(area);
        var q = json.createObjectNode().put("quantidadeKgHa", porHa).put("quantidadeKg", massa);
        if (producaoTon != null) q.put("quantidadeKgPorKgProduto", massa.divide(producaoTon.movePointRight(3), 12, RoundingMode.HALF_UP));
        else q.putNull("quantidadeKgPorKgProduto");
        return q;
    }
}
