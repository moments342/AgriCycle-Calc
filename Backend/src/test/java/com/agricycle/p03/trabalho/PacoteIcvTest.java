package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;
import static org.assertj.core.api.Assertions.tuple;

class PacoteIcvTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test void filtraAbasECoordenadasEmTodosOsArquivosSemAlterarSiglasDoDominio() throws Exception {
        var original = snapshot();
        var documento = (ObjectNode) original.at("/ciclos/0/documento");
        var fontes = documento.putArray("fontes");
        try (var lista = getClass().getResourceAsStream("/origens-abas.json")) {
            var abas = json.readValue(lista, String[].class);
            assertThat(abas).hasSize(47);
            for (var aba : abas) {
                for (var fonte : List.of(aba, "Aba: " + aba, "Referência da aba \"" + aba + "\".", "'" + aba + "'!$A:$C", aba + "!3:6", aba + "!$A$1:$B$3"))
                    fontes.add(fonte);
            }
        }
        fontes.add("NoBufferRes!S:U").add("BR_CALC_VLOOKUP_INDEX_14_AGRICULTURAL_SOIL_FACTOR").add("PADRAO_MODELO:N2O_AR_E133=1");
        documento.put("versaoMotor", "carbon-uptake-wfldb-2019");
        documento.put("phOrigem", "REGIONAL: fatores-regionais-br.csv; planilha BR - Calc!B948:Q1114");
        documento.put("aba", "Guidance").put("celulaOrigem", "A1");
        documento.put("motor", "LUC").put("substancia", "NO2").put("nome", "Talhão A1");
        var pacote = new PacoteIcv(json).gerar(original);
        var publico = json.readTree(pacote.snapshot()).at("/ciclos/0/documento");
        assertThat(publico.path("versaoMotor").asText()).isEqualTo("WFLDB 2019");
        assertThat(publico.path("phOrigem").asText()).isEqualTo("Referência regional");
        assertThat(documento.path("versaoMotor").asText()).isEqualTo("carbon-uptake-wfldb-2019");
        assertThat(publico.has("aba") || publico.has("celulaOrigem")).isFalse();
        assertThat(publico.path("motor").asText()).isEqualTo("LUC");
        assertThat(publico.path("substancia").asText()).isEqualTo("NO2");
        assertThat(publico.path("nome").asText()).isEqualTo("Talhão A1");
        var exibidas = publico.path("fontes");
        assertThat(exibidas).hasSameSizeAs(fontes);
        for (int i = 0; i < fontes.size(); i++)
            assertThat(exibidas.get(i).asText()).doesNotContain(fontes.get(i).asText());
        assertThat(exibidas.toString()).contains("Fator regional de solo agrícola", "Renovação anual padrão")
                .doesNotContain("VLOOKUP", "E133", "NoBufferRes");
    }

    @Test void entregaSubstituiOrigensTecnicasSemReescreverORegistroOficial() throws Exception {
        var original = snapshot();
        var documento = (ObjectNode) original.at("/ciclos/0/documento");
        documento.put("referenciaIcv", "ICV25-C320").put("fonte", "Valores iniciais: ICVCalc_jun2025_v1.1; BR - Calc!B899:J899; edição manual")
                .put("fontePeriodo", "Laudo da fazenda").put("versaoReferencia", "workbook-residuos-manual-v1");
        var entrega = new PacoteIcv(json).gerar(original);
        var exibido = json.readTree(entrega.snapshot()).at("/ciclos/0/documento");
        assertThat(exibido.path("fonte").asText()).isEqualTo("Valores de referência editados manualmente");
        assertThat(exibido.path("fontePeriodo").asText()).isEqualTo("Laudo da fazenda");
        assertThat(exibido.toString()).doesNotContain("C320", "ICVCalc", "BR - Calc!", "workbook");
        assertThat(documento.path("fonte").asText()).contains("B899:J899");
        assertThat(documento.path("referenciaIcv").asText()).isEqualTo("ICV25-C320");
    }

    @Test void csvPreservaPrecisaoAlemDeDoubleETextoMultilinha() {
        var snapshot = snapshot();
        ((ObjectNode) snapshot.path("contribuicoes").get(0)).put("quantidadeAbsoluta", new BigDecimal("0.12345678901234567890123456789"));
        var pacote = new PacoteIcv(json); var linhas = pacote.linhas(snapshot, "a".repeat(64));
        assertThat(linhas.get(0).get("quantidade_origem")).isEqualTo("0.12345678901234567890123456789");
        assertThat(new String(pacote.gerar(snapshot).snapshot(), StandardCharsets.UTF_8)).contains("0.12345678901234567890123456789");
        var csv = PacoteIcv.csv(List.of("descricao"), List.of(Map.of("descricao", "São João, \"Milho\"\nSafra 2026")));
        assertThat(new String(csv, StandardCharsets.UTF_8)).isEqualTo("descricao\r\n\"São João, \"\"Milho\"\"\nSafra 2026\"\r\n");
    }
    @Test void preservaAplicacoesDoMesmoProdutoPorTalhaoSemRatearAEntradaConsolidada() throws Exception {
        var s = snapshot();
        var documento = (ObjectNode) s.at("/ciclos/0/documento");
        documento.set("areasTalhoes", json.readTree("""
                [{"talhaoId":"norte"},{"talhaoId":"sul"},{"talhaoId":"leste"}]
                """));
        documento.set("etapas", json.readTree("""
                [
                  {"nome":"Plantio","fonte":{"modo":"CONSOLIDADA"},"declaracao":"INFORMADO","entradas":[
                    {"id":"a","declaracao":"INFORMADO","produto":"Semente","quantidade":{"valor":"32","unidade":"kg"}}]},
                  {"nome":"Adubação","fonte":{"modo":"DISTRIBUIDA"},"declaracao":"INFORMADO","entradas":[],"recortes":[
                    {"talhaoId":"norte","declaracao":"INFORMADO","entradas":[
                      {"id":"b","declaracao":"INFORMADO","produto":"Urea","quantidade":{"valor":"60.123456","unidade":"kg/ha"}},
                      {"id":"c","declaracao":"NAO_OCORREU","produto":"Calcário"}]},
                    {"talhaoId":"sul","declaracao":"INFORMADO","entradas":[
                      {"id":"d","declaracao":"INFORMADO","produto":"Urea","quantidade":{"valor":"80","unidade":"kg/ha"}}]},
                    {"talhaoId":"leste","declaracao":"NAO_OCORREU","entradas":[]}]}
                ]
                """));
        var pacote = new PacoteIcv(json);
        assertThat(pacote.linhas(s, "a".repeat(64))).noneMatch(l -> "ENTRADA_TECNOSFERA".equals(l.get("fluxo_tipo")));
        s.withArray("modulos").add("INSUMOS");
        var insumos = pacote.linhas(s, "a".repeat(64)).stream().filter(l -> "ENTRADA_TECNOSFERA".equals(l.get("fluxo_tipo"))).toList();
        assertThat(insumos).extracting(l -> l.get("fluxo_codigo"), l -> l.get("talhao_id"), l -> l.get("fluxo_nome"),
                l -> l.get("quantidade_origem"), l -> l.get("unidade_origem")).containsExactly(
                tuple("a", null, "Semente", "32", "kg"),
                tuple("b", "norte", "Urea", "60.123456", "kg/ha"),
                tuple("d", "sul", "Urea", "80", "kg/ha"));
    }

    @Test void residuoHistoricoDeclaradoNaoSeTransformaEmEmissaoCalculada() {
        var snapshot = snapshot();
        var fluxo = (ObjectNode) snapshot.path("contribuicoes").get(0);
        fluxo.put("tipo", "RESIDUO_SOLIDO").put("natureza", "DECLARADA").put("codigoFluxo", "RESIDUO_DECLARADO:registro")
                .put("versaoMapeamento", "manual-v1");
        var linha = new PacoteIcv(json).linhas(snapshot, "a".repeat(64)).get(0);
        assertThat(linha.get("fluxo_tipo")).isEqualTo("SAIDA_TECNOSFERA");
        assertThat(linha.get("status_valor")).isEqualTo("DECLARADO");
        assertThat(linha.get("mapeamento_origem")).isEqualTo("manual-v1");
    }
    @Test void manifestoECsvIdentificamCadaCulturaPelaProducaoDoSeuCiclo() throws Exception {
        var s = snapshot();
        var primeiro = s.path("ciclos").get(0);
        var segundo = (ObjectNode) primeiro.deepCopy();
        segundo.put("id", UUID.randomUUID().toString()).put("numero", 2);
        var documento = (ObjectNode) segundo.path("documento");
        documento.put("culturaCodigo", "soybean").put("nome", "Soja");
        documento.putObject("producao").put("valor", "500").put("unidade", "kg");
        ((com.fasterxml.jackson.databind.node.ArrayNode) s.path("ciclos")).add(segundo);
        s.set("fluxosReferencia", ReferenciasProducao.gerar(List.of(primeiro, segundo), s.at("/revisao/contexto"), json));
        var pacote = new PacoteIcv(json);
        var referencias = pacote.linhas(s, "a".repeat(64)).stream().filter(l -> "FLUXO_REFERENCIA".equals(l.get("fluxo_tipo"))).toList();
        assertThat(referencias).hasSize(2);
        assertThat(referencias.get(0)).containsEntry("ciclo_id", primeiro.path("id").asText())
                .containsEntry("fluxo_referencia_codigo", "maize").containsEntry("quantidade_origem", "2000");
        assertThat(referencias.get(1)).containsEntry("ciclo_id", segundo.path("id").asText())
                .containsEntry("fluxo_referencia_codigo", "soybean").containsEntry("quantidade_origem", "500");
        try (var zip = new ZipInputStream(new ByteArrayInputStream(pacote.gerar(s).zip()))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) if ("manifest.json".equals(entry.getName())) {
                var manifesto = json.readTree(zip.readAllBytes());
                assertThat(manifesto.path("fluxosReferencia")).hasSize(2);
                assertThat(manifesto.path("fluxoReferencia")).isEmpty();
                return;
            }
        }
        fail("Manifesto não encontrado no pacote");
    }
    private ObjectNode snapshot() {
        var s = json.createObjectNode().put("schema", "agricycle.export.snapshot/v1").put("exportacaoId", UUID.randomUUID().toString())
                .put("estado", "FINAL").put("geradoEmUtc", "2026-11-06T04:00:00Z").put("autorId", UUID.randomUUID().toString())
                .put("autorNome", "Fixture sintética").put("escopo", "FAZENDA").put("perfil", "CANONICO");
        s.putArray("modulos").add("RESULTADOS");
        var revisao = s.putObject("revisao").put("id", UUID.randomUUID().toString()).put("inventarioId", UUID.randomUUID().toString())
                .put("numero", 1).put("versao", 1).put("estado", "FINALIZADA"); revisao.putObject("contexto");
        var preparacao = s.putObject("preparacaoEntrega"); preparacao.putArray("qualidades");
        var dados = preparacao.putObject("dados"); dados.putObject("metadados");
        dados.putObject("fluxoReferencia").put("codigo", "MILHO").put("nome", "Milho").put("produto", "Milho").put("unidadeSi", "kg").put("quantidade", "1").put("regraAlocacao", "Integral");
        var ciclo = s.putArray("ciclos").addObject().put("id", UUID.randomUUID().toString()).put("numero", 1).put("versao", 1).put("estado", "CONCLUIDO");
        var documento = ciclo.putObject("documento").put("culturaCodigo", "maize").put("nome", "Milho");
        documento.putObject("producao").put("valor", "2").put("unidade", "t");
        s.set("fluxosReferencia", ReferenciasProducao.gerar(List.of(ciclo), revisao.path("contexto"), json));
        s.putArray("contribuicoes").addObject().put("id", UUID.randomUUID().toString()).put("cicloId", ciclo.path("id").asText())
                .put("codigoFluxo", "NH3_AR").put("versaoSemantica", "1").put("tipo", "EMISSAO").put("substancia", "NH3").put("regiao", "MT")
                .put("compartimento", "AR").put("subcompartimento", "NAO_ESPECIFICADO").put("direcao", "SAIDA").put("quantidadeAbsoluta", 1)
                .put("unidade", "kg").put("baseTemporal", "CICLO").put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31")
                .put("areaAtividadeHa", 1).put("producaoRealTon", 2).put("natureza", "CALCULADA").put("papel", "CANONICA").put("mapeamento", "VALIDADO");
        s.putArray("consolidado"); s.putArray("motores"); s.putArray("declaracoes");
        s.putObject("prontidaoGlobal").put("revisaoFinalizada", true).put("ciclosConcluidos", 1).put("preparacaoCompleta", true);
        return s;
    }
}
