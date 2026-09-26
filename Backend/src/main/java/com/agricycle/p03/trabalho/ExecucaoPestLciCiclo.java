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

/** Repartição regional validada (ADR 0028); projeções literais permanecem diagnósticas. */
@Component
class ExecucaoPestLciCiclo {
    static final String MOTOR = "PESTICIDAS_PESTLCI";
    static final String VERSAO = "pestlci-manual-destinos-v2";
    static final String MAPEAMENTO = "pestlci-destinos-regionais-v2";
    // Preservado para consultas de Snapshots v1, nunca aplicado às execuções v2.
    static final String BLOQUEIO = "MAPEAMENTO_PESTLCI_PENDENTE";
    private final ObjectMapper json;
    ExecucaoPestLciCiclo(ObjectMapper json) { this.json = json; }

    ExecucaoMotorCiclo executar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        var resultado = json.createObjectNode();
        var aplicacoes = resultado.putArray("aplicacoes");
        var adaptacao = json.createObjectNode().put("versaoAdaptador", VERSAO)
                .put("unidadeEntrada", "kg/ha").put("baseTemporal", "CICLO")
                .put("origem", "BR - Calc!C322:F322; C496:I496; BR - LCI!D806/D1339/D1510/D1157")
                .put("versaoMapeamento", MAPEAMENTO).put("decisao", "ADR 0028")
                .put("fonteMapeamento", "DTU OLCA-Pest DefaultEmissions V1.0, NoBufferRes!S:U; Params!A3:A5")
                .put("correcaoReferencia", "Índices 14/15/16 (O/P/Q) substituem 12/13/14 (M/N/O) somente nos destinos canônicos.");
        try {
            for (var etapa : documento.etapas()) {
                if (etapa.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
                for (var recorte : RecortesCiclo.daEtapa(documento, etapa, revisao)) {
                    if (recorte.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
                    for (var entrada : recorte.entradas()) {
                        if (entrada.tipo() != DocumentoAgricola.TipoEntrada.DEFENSIVO || entrada.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
                        for (var registro : entrada.pestLci()) {
                            validarFatores(revisao);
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
                            var destinos = item.putArray("destinos");
                            destinos.add(destino("FIELD_SOIL_SURFACE", "BR - LCI!D1339", 14, "O", "agriculturalSoilFactor", campo, foraCampo,
                                    inicialCampo ? "INICIAL_CAMPO_MAIS_FORA" : "SECUNDARIA_CAMPO_MAIS_FORA", recorte, revisao));
                            destinos.add(destino("NATURAL_SOIL", "BR - LCI!D1510", 15, "P", "naturalVegetationFactor", BigDecimal.ZERO, fora,
                                    foraInicial != null ? "INICIAL" : "SECUNDARIA", recorte, revisao));
                            destinos.add(destino("SURFACE_WATER", "BR - LCI!D1157", 16, "Q", "waterFactor", BigDecimal.ZERO, fora,
                                    foraInicial != null ? "INICIAL" : "SECUNDARIA", recorte, revisao));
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
            resultado.put("aviso", "Ar, solo agrícola, solo natural e água superficial são apresentados por destino. Os valores fora do campo já estão distribuídos entre solos e água; os vetores inicial e secundário não são somados.");
            return new ExecucaoMotorCiclo(MOTOR, VERSAO, adaptacao, List.of(), resultado, null, true);
        } catch (IllegalArgumentException | ArithmeticException erro) {
            return new ExecucaoMotorCiclo(MOTOR, VERSAO, adaptacao, List.of(), null,
                    "Não foi possível ler os valores ou os fatores regionais destes resultados PestLCI. Confira os resultados externos e os dados da região antes de tentar novamente.", true);
        }
    }

    private void validarFatores(InventariosService.Revisao revisao) {
        BigDecimal soma = BigDecimal.ZERO;
        for (String chave : List.of("agriculturalSoilFactor", "naturalVegetationFactor", "waterFactor")) {
            JsonNode fator = revisao.contexto().path("fatoresRegionais").path(chave);
            if (!fator.isNumber() && !fator.isTextual()) throw new IllegalArgumentException("Fator regional ausente: " + chave);
            BigDecimal numero = new BigDecimal(fator.asText());
            if (numero.signum() < 0 || numero.compareTo(BigDecimal.ONE) > 0) throw new IllegalArgumentException("Fração regional inválida: " + chave);
            soma = soma.add(numero);
        }
        if (soma.subtract(BigDecimal.ONE).abs().compareTo(new BigDecimal("0.000000001")) > 0)
            throw new IllegalArgumentException("As frações regionais não distribuem corretamente o total fora do campo. Confira os fatores da região antes de usar estes resultados.");
    }

    private ObjectNode destino(String destino, String celula, int indice, String coluna, String chave,
                               BigDecimal campo, BigDecimal fora, String origem, RecortesCiclo.Recorte recorte,
                               InventariosService.Revisao revisao) {
        BigDecimal fator = new BigDecimal(revisao.contexto().path("fatoresRegionais").path(chave).asText());
        return projecao(destino, celula, indice, coluna, chave, campo, fora, origem, fator, recorte)
                .put("mapeamento", "VALIDADO").put("papel", "CANONICA").put("versaoMapeamento", MAPEAMENTO);
    }

    private ObjectNode diagnostico(String destino, String celula, int indice, String coluna, String chave,
                                  BigDecimal campo, BigDecimal fora, String origem, RecortesCiclo.Recorte recorte,
                                  InventariosService.Revisao revisao) {
        JsonNode fator = revisao.contexto().path("fatoresRegionais").path(chave);
        BigDecimal numero = null;
        try { if (fator.isNumber() || fator.isTextual()) numero = new BigDecimal(fator.asText()); }
        catch (NumberFormatException ignorado) { /* Diagnóstico ilegível não invalida os fatores canônicos. */ }
        var d = projecao(destino, celula, indice, coluna, chave, campo, fora, origem, numero, recorte)
                .put("mapeamento", "INCOMPATIVEL").put("papel", "DIAGNOSTICO");
        if (numero == null) d.put("aviso", "Falta um fator válido na referência anterior. Não foi possível calcular este valor; consulte os dados de origem.");
        return d;
    }

    private ObjectNode projecao(String destino, String celula, int indice, String coluna, String chave,
                               BigDecimal campo, BigDecimal fora, String origem, BigDecimal numero, RecortesCiclo.Recorte recorte) {
        var d = json.createObjectNode().put("destinoPretendido", destino).put("celulaFormula", celula)
                .put("indiceBusca", indice).put("colunaResolvida", coluna).put("fatorIdentificado", chave)
                .put("origemValor", origem)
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
