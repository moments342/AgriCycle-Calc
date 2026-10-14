package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

class Issue35PreviaIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate banco;

    @Test
    void excluiChaveIncompletaESeparaPeriodosAnuais() throws Exception {
        var f = preparar();
        concluir(f, "2", "6", "100", "2026-01-01", "2026-06-30");
        concluir(f, "4", "20", "200", "2026-07-01", "2026-12-31");
        var previa = getOk(f.path + "/previa?motor=AMONIA", f.token);
        // Fixture de contribuição histórica com dimensão ausente; não altera fórmulas dos motores.
        var primeira = (ObjectNode) previa.path("contribuicoes").get(0).deepCopy();
        primeira.remove("regiao");
        banco.update("update contribuicoes_resultado set dados = ? where id = ?", primeira.toString(), UUID.fromString(primeira.path("id").asText()));
        var incompleta = getOk(f.path + "/previa?motor=AMONIA", f.token);
        assertThat(incompleta.path("contribuicoesExcluidas")).hasSize(1);
        assertThat(incompleta.at("/subtotalValidado/0/contribuicaoIds")).hasSize(1);
        for (var c : previa.path("contribuicoes")) {
            ObjectNode anual = c.deepCopy(); anual.put("baseTemporal", "ANUAL");
            banco.update("update contribuicoes_resultado set dados = ? where id = ?", anual.toString(), UUID.fromString(c.path("id").asText()));
        }
        var anual = getOk(f.path + "/previa?motor=AMONIA", f.token);
        assertThat(anual.path("subtotalValidado")).hasSize(2).allSatisfy(t -> assertThat(t.path("contribuicaoIds")).hasSize(1));
    }

    @Test
    void naoMisturaProducaoDeCulturasDiferentes() throws Exception {
        var f = preparar();
        concluir(f, "2", "6", "100", "2026-01-01", "2026-06-30", "maize");
        concluir(f, "4", "20", "200", "2026-07-01", "2026-12-31", "soybeans");
        var previa = getOk(f.path + "/previa", f.token);
        var nh3 = fluxo(previa.path("subtotalValidado"), "NH3_AR");
        assertThat(nh3.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("94.5");
        assertThat(nh3.path("normalizacoes")).hasSize(2).allSatisfy(n -> {
            if ("maize".equals(n.path("produtoReferencia").asText())) {
                assertThat(n.path("quantidadePorHa").decimalValue()).isEqualByComparingTo("9.45");
                assertThat(n.path("quantidadePorKgProduto").decimalValue()).isEqualByComparingTo("0.00315");
            } else {
                assertThat(n.path("quantidadePorHa").decimalValue()).isEqualByComparingTo("18.9");
                assertThat(n.path("quantidadePorKgProduto").decimalValue()).isEqualByComparingTo("0.00378");
            }
        });
        var filtrada = getOk(f.path + "/previa?produto=maize", f.token);
        assertThat(fluxo(filtrada.path("subtotalValidado"), "NH3_AR").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("18.9");
    }

    @Test
    void validaCompletudeSemAceitarPlaceholderNemInventarNotas() throws Exception {
        var f = preparar();
        var preparacao = getOk(f.path + "/preparacao-entrega", f.token);
        ObjectNode dados = objectMapper.createObjectNode();
        // Valores de fixture informados explicitamente; o servidor não fornece defaults.
        for (var campo : preparacao.path("campos")) if (!"qualidade".equals(campo.path("grupo").asText())) {
            String grupo = campo.path("grupo").asText();
            if (!dados.has(grupo)) dados.putObject(grupo);
            ((ObjectNode) dados.path(grupo)).put(campo.path("codigo").asText(), "decimal".equals(campo.path("tipo").asText()) ? "1" : "Fonte documentada na fixture");
        }
        ((ObjectNode) dados.path("metadados")).put("coberturaGeografica", "[Select]");
        var salvo = putOk(f.path + "/preparacao-entrega", f.token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "dados", dados));
        assertThat(salvo.path("metadadosCompletos").asBoolean()).isFalse();
        assertThat(salvo.path("pendencias")).hasSize(1);
        ((ObjectNode) dados.path("metadados")).put("coberturaGeografica", "Mato Grosso");
        salvo = putOk(f.path + "/preparacao-entrega", f.token, Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID(), "dados", dados));
        assertThat(salvo.path("metadadosCompletos").asBoolean()).isTrue();
        assertThat(salvo.path("qualidades")).isEmpty();
        var outro = tokenUsuario("previa-outro-" + UUID.randomUUID() + "@agricycle.local");
        assertThat(getResponse(f.path + "/preparacao-entrega", outro).getStatusCode().value()).isEqualTo(404);
        postOk("/api/trabalho/inventarios/" + f.inventario.path("id").asText() + "/arquivamento", f.token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "arquivado", true, "novoNome", ""));
        assertThat(putResponse(f.path + "/preparacao-entrega", f.token, Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID(), "dados", dados)).getStatusCode().value()).isEqualTo(409);
    }

    @Test
    void separaMapeamentoProvisorioAusenteEHistoricoDesatualizado() throws Exception {
        var f = preparar();
        var concluido = concluir(f, "2", "6", "100", "2026-01-01", "2026-06-30");
        var previa = getOk(f.path + "/previa", f.token);
        // Fixture de persistência histórica: estes estados serão produzidos pelos comandos da issue 36.
        for (var c : previa.path("contribuicoes")) {
            ObjectNode historica = c.deepCopy();
            historica.put("mapeamento", "AMONIA".equals(c.path("motor").asText()) ? "PROVISORIO" : "AUSENTE");
            banco.update("update contribuicoes_resultado set dados = ? where id = ?", historica.toString(), UUID.fromString(c.path("id").asText()));
        }
        var separada = getOk(f.path + "/previa", f.token);
        assertThat(separada.path("subtotalValidado")).isEmpty();
        assertThat(separada.path("estimativaProvisoria")).hasSize(1);
        assertThat(separada.path("contribuicoesExcluidas")).hasSize(3);
        assertThat(separada.path("orientacoes")).anyMatch(o -> "SEM_CONTRIBUICOES_NUMERICAS".equals(o.asText()));
        banco.update("update ciclos set estado = 'RASCUNHO', versao = versao + 1 where id = ?", UUID.fromString(concluido.at("/ciclo/id").asText()));
        var desatualizada = getOk(f.path + "/previa", f.token);
        assertThat(desatualizada.path("contribuicoes")).isEmpty();
        assertThat(desatualizada.path("historicoResultadosExcluidos")).hasSize(4);
        assertThat(desatualizada.at("/contagens/motoresDESATUALIZADO").asInt()).isEqualTo(4);
        assertThat(desatualizada.path("motores")).allSatisfy(m -> assertThat(m.has("snapshotAtual")).isFalse());
    }
    @Test
    void filtraCicloRecalculaTotalEAceitaZeroCalculado() throws Exception {
        var f = preparar();
        var primeiro = concluir(f, "2", "6", "0", "2026-01-01", "2026-06-30");
        concluir(f, "4", "20", "200", "2026-07-01", "2026-12-31");
        var previa = getOk(f.path + "/previa?cicloId=" + primeiro.at("/ciclo/id").asText() + "&motor=AMONIA", f.token);
        assertThat(previa.path("subtotalValidado")).hasSize(1);
        assertThat(fluxo(previa.path("subtotalValidado"), "NH3_AR").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("0");
        assertThat(previa.path("orientacoes")).noneMatch(o -> "SEM_CONTRIBUICOES_NUMERICAS".equals(o.asText()));
        assertThat(previa.path("motores")).hasSize(1);
    }

    @Test
    void preservaQualidadeDaContribuicaoERejeitaNotasInvalidasEVinculoExterno() throws Exception {
        var f = preparar();
        concluir(f, "2", "6", "100", "2026-01-01", "2026-06-30");
        var previa = getOk(f.path + "/previa", f.token);
        String id = previa.path("contribuicoes").get(0).path("id").asText();
        var dados = Map.of("confiabilidade", 1, "completude", 2, "diferencaTemporal", 3, "diferencaGeografica", 4,
                "diferencaTecnologica", 5, "comentario", "Verificado no caderno", "fonte", "Caderno de campo", "tipoDado", "Calculado",
                "incertezaTipo", "Não quantificada", "incertezaParametros", "Sem estimativa disponível");
        var comando = Map.of("versaoEsperada", previa.path("revisaoVersao").asLong(), "chaveIdempotente", UUID.randomUUID(), "dados", dados);
        var salvo = putOk(f.path + "/qualidade/" + id, f.token, comando);
        assertThat(salvo.path("qualidades")).hasSize(1);
        assertThat(salvo.at("/qualidades/0/dados/completude").asInt()).isEqualTo(2);
        assertThat(salvo.at("/qualidades/0/contribuicao/id").asText()).isEqualTo(id);
        assertThat(salvo.at("/qualidades/0/atual").asBoolean()).isTrue();
        assertThat(putOk(f.path + "/qualidade/" + id, f.token, comando)).isEqualTo(salvo);
        assertThat(getOk(f.path + "/preparacao-entrega", f.token)).isEqualTo(salvo);
        var invalidos = Map.of("versaoEsperada", salvo.path("revisaoVersao").asLong(), "chaveIdempotente", UUID.randomUUID(), "dados", Map.of("completude", 6));
        assertThat(putResponse(f.path + "/qualidade/" + id, f.token, invalidos).getStatusCode().value()).isEqualTo(422);
        assertThat(putResponse(f.path + "/qualidade/" + id, f.token, Map.of("versaoEsperada", salvo.path("revisaoVersao").asLong(),
                "chaveIdempotente", UUID.randomUUID(), "dados", Map.of("completude", 4294967297L))).getStatusCode().value()).isEqualTo(422);
        assertThat(putResponse(f.path + "/qualidade/" + UUID.randomUUID(), f.token, Map.of("versaoEsperada", salvo.path("revisaoVersao").asLong(), "chaveIdempotente", UUID.randomUUID(), "dados", dados)).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(f.path + "/previa", f.token).path("subtotalValidado")).isEqualTo(previa.path("subtotalValidado"));
    }
    @Test
    void salvaMetadadosIncompletosComAutoriaEConflitoSemAlterarResultados() throws Exception {
        var f = preparar();
        var comando = Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "dados",
                Map.of("metadados", Map.of("fonte", "Caderno de campo"), "fluxoReferencia", Map.of()));
        var salvo = putOk(f.path + "/preparacao-entrega", f.token, comando);
        assertThat(salvo.at("/dados/metadados/fonte").asText()).isEqualTo("Caderno de campo");
        assertThat(salvo.path("autorId").asText()).isNotBlank();
        assertThat(salvo.path("pendencias")).isNotEmpty();
        assertThat(salvo.path("revisaoVersao").asLong()).isEqualTo(2);
        assertThat(putOk(f.path + "/preparacao-entrega", f.token, comando)).isEqualTo(salvo);
        assertThat(getOk(f.path + "/preparacao-entrega", f.token)).isEqualTo(salvo);
        assertThat(putResponse(f.path + "/preparacao-entrega", f.token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "dados", Map.of())).getStatusCode().value()).isEqualTo(409);
        assertThat(putResponse(f.path + "/preparacao-entrega", tokenAdmin(), comando).getStatusCode().value()).isEqualTo(403);
        assertThat(getOk(f.path + "/previa", f.token).path("subtotalValidado")).isEmpty();
    }
    @Test
    void somaAbsolutosERecalculaRazoesSemMediaDeIndicadores() throws Exception {
        var f = preparar();
        concluir(f, "2", "6", "100", "2026-01-01", "2026-06-30");
        concluir(f, "4", "20", "200", "2026-07-01", "2026-12-31");
        var previa = getOk(f.path + "/previa", f.token);
        var nh3 = fluxo(previa.path("subtotalValidado"), "NH3_AR");
        assertThat(nh3.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("94.5");
        assertThat(nh3.at("/normalizacoes/0/areaAtividadeHa").decimalValue()).isEqualByComparingTo("6");
        assertThat(nh3.at("/normalizacoes/0/quantidadePorHa").decimalValue()).isEqualByComparingTo("15.75");
        assertThat(nh3.at("/normalizacoes/0/producaoRealTon").decimalValue()).isEqualByComparingTo("26");
        assertThat(nh3.at("/normalizacoes/0/quantidadePorKgProduto").decimalValue()).isEqualByComparingTo("0.003634615385");
        assertThat(nh3.path("contribuicaoIds")).hasSize(2);
        assertThat(previa.at("/contagens/ciclosIncluidos").asInt()).isEqualTo(2);
        assertThat(previa.at("/revisao/numero").asInt()).isEqualTo(1);
        assertThat(previa.has("downloadUrl")).isFalse();
    }

    private JsonNode fluxo(JsonNode itens, String codigo) {
        for (var item : itens) if (codigo.equals(item.path("codigoFluxo").asText())) return item;
        throw new AssertionError("Fluxo ausente: " + codigo + " em " + itens);
    }
    private Fixture preparar() throws Exception {
        String token = tokenUsuario("previa35-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Prévia", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Prévia", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "Prévia", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "solo", Map.of("ph", "7.1", "fonte", "Laudo"), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        return new Fixture(token, "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText(), inventario);
    }
    private JsonNode concluir(Fixture f, String area, String producao, String dose, String inicio, String fim) throws Exception {
        return concluir(f, area, producao, dose, inicio, fim, f.inventario.at("/revisao/contexto/catalogos/culturas/dados/0/codigo").asText());
    }
    private JsonNode concluir(Fixture f, String area, String producao, String dose, String inicio, String fim, String cultura) throws Exception {
        var versao = getOk(f.path + "/ciclos", f.token).path("revisaoVersao").asLong();
        var ciclo = postOk(f.path + "/ciclos", f.token, Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()));
        var path = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.put("nome", "Safra").put("dataInicial", inicio).put("dataFinal", fim);
        doc.put("culturaCodigo", cultura);
        doc.set("area", medida(area, "ha")); doc.set("producao", medida(producao, "t"));
        doc.putArray("etapas").add(objectMapper.valueToTree(Map.of("id", UUID.randomUUID(), "tipo", "FERTILIZACAO_BASE",
                "nome", "Adubação", "declaracao", "INFORMADO", "fonte", Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of()),
                "entradas", List.of(Map.of("id", UUID.randomUUID(), "produto", "Urea", "tipo", "FERTILIZANTE_MINERAL", "declaracao", "INFORMADO", "quantidade", medida(dose, "kg/ha"), "mineral", Map.of("grupo", "UREA"))))));
        putOk(path + "/documento", f.token, Map.of("documento", doc, "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "sessaoEdicao", UUID.randomUUID()));
        return postOk(path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", versao + 2, "chaveIdempotente", UUID.randomUUID()));
    }
    private ObjectNode medida(String valor, String unidade) { return objectMapper.createObjectNode().put("valor", valor).put("unidade", unidade).put("escala", 6); }
    private record Fixture(String token, String path, JsonNode inventario) { }
}
