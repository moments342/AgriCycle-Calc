package com.agricycle.p03;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

@org.junit.jupiter.api.Disabled("Família congelada por decisão de produto; contrato ativo coberto em Issue56ProducaoIntegrationTest.")
class Issue34ResiduosIntegrationTest extends IntegrationTestSupport {
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"0", "-1", "", "1.0000001"})
    void guardaRascunhoIncompletoMasNaoConcluiQuantidadeInvalida(String valor) throws Exception {
        var f = preparar();
        ((ObjectNode) f.documento.at("/residuosSolidos/0/quantidade")).put("valor", valor);
        var salvo = putOk(f.path + "/documento", f.token, salvar(f.documento, 1));
        assertThat(salvo.path("pendencias")).isNotEmpty();
        assertThat(salvo.at("/pontoRetomada/subsecao").asText()).isEqualTo("RESIDUOS");
        assertThat(postResponse(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(422);
        assertThat(getOk(f.path + "/resultados", f.token)).isEmpty();
    }

    @Test
    void rejeitaUnidadeIdentidadeDuplicadaVersaoIncompativelEComandosNaoAutorizados() throws Exception {
        var f = preparar();
        var original = f.documento.deepCopy();
        ((ObjectNode) f.documento.at("/residuosSolidos/0/quantidade")).put("unidade", "t");
        assertThat(putResponse(f.path + "/documento", f.token, salvar(f.documento, 1)).getStatusCode().value()).isEqualTo(400);
        var repetido = original.deepCopy();
        ((com.fasterxml.jackson.databind.node.ArrayNode) repetido.path("residuosSolidos")).add(repetido.at("/residuosSolidos/0").deepCopy());
        assertThat(putResponse(f.path + "/documento", f.token, salvar(repetido, 1)).getStatusCode().value()).isEqualTo(400);
        var adulterado = original.deepCopy();
        ((ObjectNode) adulterado.at("/residuosSolidos/0")).put("versaoReferencia", "futura");
        assertThat(putOk(f.path + "/documento", f.token, salvar(adulterado, 1)).path("pendencias")).isNotEmpty();
        assertThat(postResponse(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(422);
        assertThat(putResponse(f.path + "/documento", f.token, salvar(original, 1)).getStatusCode().value()).isEqualTo(409);
        assertThat(putResponse(f.path + "/documento", tokenAdmin(), salvar(original, 2)).getStatusCode().value()).isEqualTo(403);
        var outro = tokenUsuario("outro-residuo-" + UUID.randomUUID() + "@agricycle.local");
        assertThat(putResponse(f.path + "/documento", outro, salvar(original, 2)).getStatusCode().value()).isEqualTo(404);
        assertThat(putOk(f.path + "/documento", f.token, salvar(original, 2)).path("pendencias")).isEmpty();
        assertThat(getOk(f.path + "/resultados", f.token)).isEmpty();
    }
    @Test
    void projetaQuantidadeDeclaradaDiretamenteSemAgruparNomesELimitaApenasPerfilLegado() throws Exception {
        var f = preparar();
        var residuos = (com.fasterxml.jackson.databind.node.ArrayNode) f.documento.path("residuosSolidos");
        var primeiro = (ObjectNode) residuos.get(0);
        primeiro.put("natureza", "APLICADO_AO_SOLO").put("destino", "Reciclagem");
        for (int i = 1; i < 6; i++) residuos.add(primeiro.deepCopy().put("id", UUID.randomUUID().toString()));
        putOk(f.path + "/documento", f.token, salvar(f.documento, 1));
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var previa = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        assertThat(previa.path("contribuicoes")).filteredOn(c -> "DECLARADA".equals(c.path("natureza").asText())).hasSize(6).allSatisfy(c -> {
            assertThat(c.path("natureza").asText()).isEqualTo("DECLARADA");
            assertThat(c.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("25");
            assertThat(c.path("quantidadePorHa").decimalValue()).isEqualByComparingTo("12.5");
            assertThat(c.path("quantidadePorKgProduto").decimalValue()).isEqualByComparingTo("0.004166666667");
            assertThat(c.path("compartimento").asText()).isEqualTo("SOLO");
            assertThat(c.path("subcompartimento").asText()).isEqualTo("AGRICOLA");
            assertThat(c.has("snapshotId")).isFalse();
        });
        assertThat(previa.path("declaracoesSemProjecao")).isEmpty();
        assertThat(previa.path("bloqueiosPublicacao")).noneMatch(b -> b.asText().equals("LIMITE_RESIDUOS_LEGADO_EXCEDIDO"));
        assertThat(previa.at("/projecaoLegadaResiduos/quantidadeFluxos").asInt()).isEqualTo(6);
        assertThat(previa.at("/projecaoLegadaResiduos/bloqueios/0").asText()).isEqualTo("LIMITE_RESIDUOS_LEGADO_EXCEDIDO");
        assertThat(getOk(f.path + "/resultados", f.token).get(0).path("snapshots")).extracting(s -> s.path("motor").asText()).containsExactlyInAnyOrder("FOSFORO_AGUA", "CARBON_UPTAKE");
        assertThat(getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token)).isEqualTo(previa);
    }
    @Test
    void salvaConsultaEConcluiDeclaracaoGeradaSemSnapshotOuContribuicaoDeResiduo() throws Exception {
        var f = preparar();
        ((ObjectNode) f.documento.at("/residuosSolidos/0")).remove("observacao");
        var comando = salvar(f.documento, 1);
        var salvo = putOk(f.path + "/documento", f.token, comando);
        assertThat(putOk(f.path + "/documento", f.token, comando)).isEqualTo(salvo);
        assertThat(getOk(f.path, f.token).at("/documento/residuosSolidos/0/tipoResiduo").asText()).isEqualTo("Embalagens usadas");
        assertThat(salvo.path("pendencias")).isEmpty();
        var concluir = Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID());
        var concluido = postOk(f.path + "/conclusao", f.token, concluir);
        assertThat(postOk(f.path + "/conclusao", f.token, concluir)).isEqualTo(concluido);
        assertThat(concluido.at("/ciclo/estado").asText()).isEqualTo("CONCLUIDO");
        var historico = getOk(f.path + "/resultados", f.token).get(0);
        assertThat(historico.path("snapshots")).extracting(s -> s.path("motor").asText()).containsExactlyInAnyOrder("FOSFORO_AGUA", "CARBON_UPTAKE");
        assertThat(historico.path("declaracoesAmbientais")).hasSize(1);
        var previa = getOk("/api/trabalho/revisoes/" + f.revisao + "/previa", f.token);
        assertThat(previa.path("declaracoesSemProjecao")).hasSize(1);
        assertThat(previa.at("/declaracoesSemProjecao/0/situacao").asText()).isEqualTo("SEM_PROJECAO_AMBIENTAL");
        assertThat(previa.at("/declaracoesSemProjecao/0").has("quantidadeAbsoluta")).isFalse();
        assertThat(previa.path("contribuicoes")).extracting(c -> c.path("motor").asText()).containsExactlyInAnyOrder("FOSFORO_AGUA", "CARBON_UPTAKE");
        assertThat(previa.path("bloqueiosPublicacao")).noneMatch(b -> b.asText().equals("MAPEAMENTO_RESIDUOS_PENDENTE"));
        assertThat(previa.path("bloqueiosPublicacao")).noneMatch(b -> b.asText().equals("SEM_CONTRIBUICOES_NUMERICAS"));
        assertThat(putResponse(f.path + "/documento", f.token, salvar(f.documento, 3)).getStatusCode().value()).isEqualTo(409);
    }

    private Map<String, Object> salvar(ObjectNode documento, long versao) {
        return Map.of("documento", documento, "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID(), "sessaoEdicao", UUID.randomUUID());
    }
    private Fixture preparar() throws Exception {
        String token = tokenUsuario("residuos-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Resíduos", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Resíduos", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "Resíduos", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "Soja").put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        documento.put("culturaCodigo", inventario.at("/revisao/contexto/catalogos/culturas/dados/0/codigo").asText());
        documento.set("area", medida("2", "ha")); documento.set("producao", medida("6", "t"));
        var residuo = documento.putArray("residuosSolidos").addObject().put("id", UUID.randomUUID().toString())
                .put("versaoReferencia", inventario.at("/revisao/contexto/referenciaResiduos/versao").asText())
                .put("tipoResiduo", "Embalagens usadas").put("natureza", "GERADO_PARA_DESTINO").put("destino", "Aplicação ao solo")
                .put("observacao", "Texto do destino não muda a natureza");
        residuo.set("quantidade", medida("12.5", "kg/ha"));
        return new Fixture(token, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), revisao, documento);
    }
    private ObjectNode medida(String valor, String unidade) { return objectMapper.createObjectNode().put("valor", valor).put("unidade", unidade).put("escala", 6); }
    private record Fixture(String token, String path, String revisao, ObjectNode documento) { }
}
