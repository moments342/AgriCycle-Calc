package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

class Issue37RevisoesIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate banco;
    @Test
    void correcaoPreservaDadoNecessarioSeparadoEAjusteInativoDeErosao() throws Exception {
        var f = preparar(); var ciclo = concluir(f); String path = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var reaberto = postOk(path + "/reabertura", f.token, comando(ciclo.path("versao").asLong()));
        ObjectNode doc = reaberto.path("documento").deepCopy(); doc.put("schemaVersao", 11);
        var erosao = doc.withObject("/erosao/consolidada"); erosao.set("kErodibilidade", medida("0.02", "t h/MJ/mm"));
        erosao.withObject("/origens").put("kErodibilidade", "Laudo antigo K");
        erosao.putObject("dadosNecessarios").set("kErodibilidade", medida("0.03", "t h/MJ/mm"));
        var controle = erosao.putObject("personalizacao").put("ativo", false); controle.putArray("campos").add("kErodibilidade");
        controle.set("camposConvertidos", objectMapper.valueToTree(List.of("soloErodidoMedidoKgHaAno", "kErodibilidade", "lsDeclividade", "c1FatorCultura", "c2FatorPreparoSolo", "rErosividade", "fatorPraticaConservacionista", "teorFosforoTopsoilKgPKgSolo", "fatorEnriquecimentoFosforo", "fracaoSoloErodidoChegaRio", "fatorAcumulacaoMetais", "fatorErosaoMetais")));
        var salvo = putOk(path + "/documento", f.token, Map.of("documento", doc, "versaoEsperada", reaberto.path("versao").asLong(), "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
        postOk(path + "/conclusao", f.token, Map.of("versaoEsperada", salvo.path("versao").asLong(), "revisaoVersaoEsperada", getOk(f.path, f.token).path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var oficial = postOk(f.path + "/finalizacao", f.token, finalizar(getOk(f.path + "/prontidao", f.token)));
        var historico = getOk(path + "/resultados", f.token); var documentoOficial = getOk(path, f.token).path("documento");
        String invPath = "/api/trabalho/inventarios/" + f.inventario.path("id").asText(); var inventario = getOk(invPath, f.token);
        var corrigida = postOk(invPath + "/revisoes", f.token, Map.of("versaoEsperada", inventario.path("versao").asLong(), "origemRevisaoId", oficial.at("/revisao/id").asText(), "chaveIdempotente", UUID.randomUUID()));
        var copia = getOk("/api/trabalho/revisoes/" + corrigida.at("/revisao/id").asText() + "/ciclos", f.token).path("ciclos").get(0);
        assertThat(copia.at("/documento/erosao/consolidada")).isEqualTo(erosao);
        assertThat(copia.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(corrigida.at("/revisao/contexto")).isEqualTo(oficial.at("/revisao/contexto"));
        assertThat(getOk("/api/trabalho/ciclos/" + copia.path("id").asText() + "/resultados", f.token)).isEmpty();
        assertThat(getOk(path + "/resultados", f.token)).isEqualTo(historico); assertThat(getOk(path, f.token).path("documento")).isEqualTo(documentoOficial);
    }

    @Test
    void correcaoPreservaPhInativoEContextoCongeladoSemAdotarCatalogoNovo() throws Exception {
        var f = preparar();
        var ciclo = concluir(f);
        var ajuste = Map.of("schemaVersao", 2, "solo", Map.of("ph", "99", "fonte", "Laudo histórico guardado",
                "personalizacao", Map.of("ativo", false, "campos", List.of("ph"))), "versaoEsperada", 4, "chaveIdempotente", UUID.randomUUID());
        var contexto = putOk(f.path + "/personalizacao", f.token, ajuste).path("contexto");
        postOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/recalculos", f.token,
                Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 5, "chaveIdempotente", UUID.randomUUID()));
        var pronta = getOk(f.path + "/prontidao", f.token);
        assertThat(pronta.path("bloqueios")).as(pronta.toPrettyString()).isEmpty();
        var oficial = postOk(f.path + "/finalizacao", f.token, finalizar(pronta));
        var hist = getOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/resultados", f.token);
        assertThat(putResponse(f.path + "/personalizacao", f.token, Map.of("schemaVersao", 2, "solo", Map.of("ph", "7.1", "personalizacao", Map.of("ativo", true, "campos", List.of("ph"))),
                "versaoEsperada", 7, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        assertThat(postResponse(f.path + "/migracao-personalizacao", f.token, comando(7)).getStatusCode().value()).isEqualTo(409);
        // Fixture de catálogo posterior: a cópia deve conservar o catálogo congelado oficial.
        banco.update("update culturas set nome = ? where codigo = 'maize'", "Catálogo alterado após finalização");
        String path = "/api/trabalho/inventarios/" + f.inventario.path("id").asText();
        var atual = getOk(path, f.token);
        var copia = postOk(path + "/revisoes", f.token, Map.of("origemRevisaoId", f.inventario.at("/revisao/id").asText(),
                "versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        assertThat(copia.at("/revisao/schemaVersao").asInt()).isEqualTo(2);
        assertThat(copia.at("/revisao/contexto")).isEqualTo(contexto);
        var copiados = getOk("/api/trabalho/revisoes/" + copia.at("/revisao/id").asText() + "/ciclos", f.token).path("ciclos");
        assertThat(copiados).hasSize(1);
        assertThat(copiados.get(0).path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(getOk("/api/trabalho/ciclos/" + copiados.get(0).path("id").asText() + "/resultados", f.token)).isEmpty();
        assertThat(getOk(path + "/resultado-oficial", f.token)).isEqualTo(oficial);
        assertThat(getOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/resultados", f.token)).isEqualTo(hist);
        String contextoCopia = "/api/trabalho/revisoes/" + copia.at("/revisao/id").asText();
        var comparacao = getOk(contextoCopia + "/atualizacoes-contexto", f.token);
        assertThat(comparacao.at("/proposto/solo")).isEqualTo(contexto.path("solo"));
        var adotada = postOk(contextoCopia + "/atualizacoes-contexto", f.token, Map.of("comparacao", comparacao.path("comparacao").asText(),
                "versaoEsperada", comparacao.path("versaoEsperada").asLong(), "chaveIdempotente", UUID.randomUUID()));
        assertThat(adotada.at("/contexto/solo")).isEqualTo(contexto.path("solo"));
        assertThat(adotada.at("/contexto/catalogos")).isEqualTo(comparacao.at("/proposto/catalogos")).isNotEqualTo(contexto.path("catalogos"));
        assertThat(getOk(path + "/resultado-oficial", f.token)).isEqualTo(oficial);
    }

    @Test
    void comandosRespeitamResponsavelAdministradorEArquivamento() throws Exception {
        var f = preparar(); concluir(f);
        var pronta = getOk(f.path + "/prontidao", f.token);
        var outro = tokenUsuario("outro-" + UUID.randomUUID() + "@agricycle.local");
        String inventario = "/api/trabalho/inventarios/" + f.inventario.path("id").asText();
        for (String leitor : List.of(outro, tokenAdmin())) {
            int rejeicao = leitor.equals(outro) ? 404 : 403;
            assertThat(postResponse(f.path + "/finalizacao", leitor, finalizar(pronta)).getStatusCode().value()).isEqualTo(rejeicao);
            assertThat(postResponse(f.path + "/descarte", leitor, Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(), "inventarioVersaoEsperada", 1, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(rejeicao);
            assertThat(postResponse(inventario + "/revisoes", leitor, comando(1)).getStatusCode().value()).isEqualTo(rejeicao);
        }
        assertThat(getResponse(f.path + "/prontidao", outro).getStatusCode().value()).isEqualTo(404);
        assertThat(getResponse(inventario + "/revisoes", outro).getStatusCode().value()).isEqualTo(404);
        postOk(inventario + "/arquivamento", f.token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "arquivado", true));
        assertThat(postResponse(f.path + "/finalizacao", f.token, finalizar(pronta)).getStatusCode().value()).isEqualTo(409);
        postOk(inventario + "/arquivamento", f.token, Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID(), "arquivado", false));
        var oficial = postOk(f.path + "/finalizacao", f.token, finalizar(pronta));
        assertThat(getOk(inventario + "/resultado-oficial", tokenAdmin())).isEqualTo(oficial);
        assertThat(getResponse(inventario + "/resultado-oficial", outro).getStatusCode().value()).isEqualTo(404);
        assertThat(postResponse(f.path + "/descarte", f.token, Map.of("versaoEsperada", oficial.at("/revisao/versao").asLong(), "inventarioVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        assertThat(putResponse(f.path + "/preparacao-entrega", f.token, Map.of("versaoEsperada", oficial.at("/revisao/versao").asLong(), "chaveIdempotente", UUID.randomUUID(), "dados", Map.of())).getStatusCode().value()).isEqualTo(409);
    }

    @Test
    void copiaMigraSchemaEReescreveRelacoesEntreNovasIdentidades() throws Exception {
        var f = preparar(); var primeiro = concluir(f);
        var pronta = getOk(f.path + "/prontidao", f.token);
        var segundo = postOk(f.path + "/ciclos", f.token, comando(pronta.path("revisaoVersao").asLong()));
        String segundoPath = "/api/trabalho/ciclos/" + segundo.path("id").asText();
        var doc = (ObjectNode) segundo.path("documento").deepCopy();
        doc.putArray("ocupacoes").addObject().put("cicloId", primeiro.path("id").asText()).put("tipo", "AREAS_SEPARADAS");
        putOk(segundoPath + "/documento", f.token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "sessaoEdicao", UUID.randomUUID(), "documento", doc));
        postOk(segundoPath + "/descarte", f.token, comando(2));
        // Documento histórico anterior ao schema vigente, preservado sem resultados ativos.
        doc.put("schemaVersao", 9);
        banco.update("update documentos_ciclo set schema_versao = 9, documento = ? where ciclo_id = ? and versao = 2", doc.toString(), UUID.fromString(segundo.path("id").asText()));
        var oficial = postOk(f.path + "/finalizacao", f.token, finalizar(getOk(f.path + "/prontidao", f.token)));
        String path = "/api/trabalho/inventarios/" + f.inventario.path("id").asText();
        var nova = postOk(path + "/revisoes", f.token, Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID(), "origemRevisaoId", oficial.at("/revisao/id").asText()));
        var copias = getOk("/api/trabalho/revisoes/" + nova.at("/revisao/id").asText() + "/ciclos", f.token).path("ciclos");
        assertThat(copias).hasSize(2);
        var novaPrimeira = copias.get(0); var novaSegunda = copias.get(1);
        assertThat(novaSegunda.at("/documento/schemaVersao").asInt()).isEqualTo(11);
        assertThat(novaSegunda.at("/documento/ocupacoes/0/cicloId")).isEqualTo(novaPrimeira.path("id"));
        assertThat(novaSegunda.path("origemId")).isEqualTo(segundo.path("id"));
        assertThat(novaSegunda.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(getOk(segundoPath, f.token).at("/documento/schemaVersao").asInt()).isEqualTo(9);
        assertThat(getOk(f.path + "/resultado-finalizado", f.token)).isEqualTo(oficial);
    }

    @Test
    void finalizacaoConcorrenteComReaberturaTemUmUnicoVencedor() throws Exception {
        var f = preparar(); var ciclo = concluir(f); var pronta = getOk(f.path + "/prontidao", f.token);
        var largada = new java.util.concurrent.CountDownLatch(1);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var publica = executor.submit(() -> { largada.await(); return postResponse(f.path + "/finalizacao", f.token, finalizar(pronta)); });
            var reabre = executor.submit(() -> { largada.await(); return postResponse("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/reabertura", f.token, comando(ciclo.path("versao").asLong())); });
            largada.countDown();
            var finalizacao = publica.get(20, java.util.concurrent.TimeUnit.SECONDS);
            var reabertura = reabre.get(20, java.util.concurrent.TimeUnit.SECONDS);
            assertThat(List.of(finalizacao.getStatusCode().value(), reabertura.getStatusCode().value())).containsExactlyInAnyOrder(200, 409);
            var inventario = getOk("/api/trabalho/inventarios/" + f.inventario.path("id").asText(), f.token);
            if (finalizacao.getStatusCode().is2xxSuccessful()) {
                assertThat(inventario.path("rascunhoAtivoId").isNull()).isTrue();
                assertThat(getOk(f.path + "/ciclos", f.token).path("ciclos").get(0).path("estado").asText()).isEqualTo("CONCLUIDO");
            } else {
                assertThat(inventario.path("revisaoOficialId").isNull()).isTrue();
                assertThat(getResponse(f.path + "/resultado-finalizado", f.token).getStatusCode().value()).isEqualTo(409);
            }
        }
    }

    @Test
    void correcaoPreservaContextoOficialESomenteOficialMaisRecente() throws Exception {
        var f = preparar(); concluir(f);
        var oficial = postOk(f.path + "/finalizacao", f.token, finalizar(getOk(f.path + "/prontidao", f.token)));
        String fazenda = "/api/trabalho/fazendas/" + f.fazenda.path("id").asText();
        var cadastro = getOk(fazenda, f.token);
        var arquivado = postOk(fazenda + "/arquivamento", f.token, Map.of("versaoEsperada", cadastro.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID(), "arquivado", true));
        postOk(fazenda + "/arquivamento", f.token, Map.of("versaoEsperada", arquivado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID(), "arquivado", false, "novoNome", "Fazenda atualizada"));
        String path = "/api/trabalho/inventarios/" + f.inventario.path("id").asText();
        var corrigida = postOk(path + "/revisoes", f.token, Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID(), "origemRevisaoId", oficial.at("/revisao/id").asText()));
        assertThat(corrigida.at("/revisao/contexto/fazenda/nome").asText()).isEqualTo("Fazenda original");
        String revisao = "/api/trabalho/revisoes/" + corrigida.at("/revisao/id").asText();
        var copia = getOk(revisao + "/ciclos", f.token).path("ciclos").get(0);
        postOk("/api/trabalho/ciclos/" + copia.path("id").asText() + "/conclusao", f.token, Map.of("versaoEsperada", 1, "revisaoVersaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var novaOficial = postOk(revisao + "/finalizacao", f.token, finalizar(getOk(revisao + "/prontidao", f.token)));
        assertThat(getOk(path + "/resultado-oficial", f.token)).isEqualTo(novaOficial);
        assertThat(getOk(f.path + "/resultado-finalizado", f.token)).isEqualTo(oficial);
        assertThat(postResponse(path + "/revisoes", f.token, Map.of("versaoEsperada", 4, "chaveIdempotente", UUID.randomUUID(), "origemRevisaoId", oficial.at("/revisao/id").asText())).getStatusCode().value()).isEqualTo(409);
        var terceira = postOk(path + "/revisoes", f.token, Map.of("versaoEsperada", 4, "chaveIdempotente", UUID.randomUUID(), "origemRevisaoId", novaOficial.at("/revisao/id").asText()));
        assertThat(terceira.at("/revisao/numero").asInt()).isEqualTo(3);
        assertThat(terceira.at("/revisao/origemId")).isEqualTo(novaOficial.at("/revisao/id"));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"NEGATIVA", "TEMPORALIDADE", "PROVISORIO", "CAPACIDADE"})
    void bloqueiaContribuicaoInvalidaECapacidadeHistoricaNaoAvaliada(String caso) throws Exception {
        var f = preparar(); var ciclo = concluir(f);
        var previa = getOk(f.path + "/previa", f.token);
        // Fixtures históricas inválidas: observar a rejeição somente pelas APIs públicas.
        if ("CAPACIDADE".equals(caso)) {
            var lote = (ObjectNode) getOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/resultados", f.token).get(0).deepCopy();
            ((ObjectNode) lote.path("versoesMotores")).remove("PESTICIDAS_PESTLCI"); lote.remove(List.of("snapshots", "avaliacoes"));
            banco.update("update lotes_calculo set dados = ? where id = ?", lote.toString(), UUID.fromString(lote.path("id").asText()));
        } else {
            var contribuicao = (ObjectNode) previa.path("contribuicoes").get(0).deepCopy();
            if ("NEGATIVA".equals(caso)) contribuicao.put("quantidadeAbsoluta", -1);
            if ("TEMPORALIDADE".equals(caso)) contribuicao.put("baseTemporal", "INDETERMINADA");
            if ("PROVISORIO".equals(caso)) contribuicao.put("mapeamento", "PROVISORIO");
            banco.update("update contribuicoes_resultado set dados = ? where id = ?", contribuicao.toString(), UUID.fromString(contribuicao.path("id").asText()));
        }
        var pronta = getOk(f.path + "/prontidao", f.token);
        assertThat(pronta.path("pronta").asBoolean()).isFalse();
        assertThat(postResponse(f.path + "/finalizacao", f.token, finalizar(pronta)).getStatusCode().value()).isEqualTo(422);
    }

    @Test
    void conflitoDeVersoesERollbackNaoPublicamFotografiaParcial() throws Exception {
        var f = preparar(); var ciclo = concluir(f);
        var pronta = getOk(f.path + "/prontidao", f.token);
        var comando = finalizar(pronta);
        assertThat(postResponse(f.path + "/finalizacao", f.token, Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(), "versoesCiclos", Map.of(ciclo.path("id").asText(), 1), "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        assertThat(postResponse(f.path + "/finalizacao", f.token, Map.of("versaoEsperada", 1, "versoesCiclos", pronta.path("versoesCiclos"), "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        var inventario = getOk("/api/trabalho/inventarios/" + f.inventario.path("id").asText(), f.token);
        String restricao = "issue37_rollback";
        banco.execute("alter table finalizacoes_revisao add constraint " + restricao + " check (revisao_id <> '" + f.inventario.at("/revisao/id").asText() + "')");
        try { assertThat(postResponse(f.path + "/finalizacao", f.token, comando).getStatusCode().isError()).isTrue(); }
        finally { banco.execute("alter table finalizacoes_revisao drop constraint " + restricao); }
        assertThat(getOk("/api/trabalho/inventarios/" + f.inventario.path("id").asText(), f.token)).isEqualTo(inventario);
        assertThat(getOk(f.path + "/prontidao", f.token)).isEqualTo(pronta);
        var oficial = postOk(f.path + "/finalizacao", f.token, comando);
        assertThat(oficial.at("/revisao/estado").asText()).isEqualTo("FINALIZADA");
        var eventos = getOk("/api/trabalho/projetos/" + f.projeto.path("id").asText() + "/auditoria", f.token);
        assertThat(eventos).filteredOn(e -> "FINALIZAR_REVISAO".equals(e.path("acao").asText())).hasSize(1);
    }
    @Test
    void descartaRestauraESemOficialCriaRevisaoVaziaSemReutilizarNumeracao() throws Exception {
        var f = preparar(); var ciclo = postOk(f.path + "/ciclos", f.token, comando(1));
        String path = "/api/trabalho/inventarios/" + f.inventario.path("id").asText();
        var descarte = Map.of("versaoEsperada", 2, "inventarioVersaoEsperada", 1, "chaveIdempotente", UUID.randomUUID());
        var descartada = postOk(f.path + "/descarte", f.token, descarte);
        assertThat(postOk(f.path + "/descarte", f.token, descarte)).isEqualTo(descartada);
        assertThat(descartada.path("rascunhoAtivoId").isNull()).isTrue();
        assertThat(getOk(f.path, f.token).path("estado").asText()).isEqualTo("DESCARTADA");
        var novo = postOk(path + "/revisoes", f.token, Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID(), "preparacao",
                Map.of("dataInicial", "2027-01-01", "dataFinal", "2027-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of())));
        String novaPath = "/api/trabalho/revisoes/" + novo.at("/revisao/id").asText();
        assertThat(novo.at("/revisao/numero").asInt()).isEqualTo(2);
        assertThat(novo.at("/revisao/origemId").isNull()).isTrue();
        assertThat(getOk(novaPath + "/ciclos", f.token).path("ciclos")).isEmpty();
        assertThat(postResponse(f.path + "/restauracao", f.token, Map.of("versaoEsperada", 3, "inventarioVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        postOk(novaPath + "/descarte", f.token, Map.of("versaoEsperada", 1, "inventarioVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var restauracao = Map.of("versaoEsperada", 3, "inventarioVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID());
        var restaurada = postOk(f.path + "/restauracao", f.token, restauracao);
        assertThat(postOk(f.path + "/restauracao", f.token, restauracao)).isEqualTo(restaurada);
        assertThat(restaurada.at("/revisao/numero").asInt()).isEqualTo(1);
        assertThat(getOk(f.path + "/ciclos", f.token).path("ciclos").get(0)).isEqualTo(ciclo);
        assertThat(getOk(path + "/revisoes", f.token)).hasSize(2);
    }
    @Test
    void correcaoCopiaDaOficialAtualSemResultadosEPreservaConsultaHistorica() throws Exception {
        var f = preparar(); var ciclo = concluir(f);
        var oficial = postOk(f.path + "/finalizacao", f.token, finalizar(getOk(f.path + "/prontidao", f.token)));
        String path = "/api/trabalho/inventarios/" + f.inventario.path("id").asText();
        var inventario = getOk(path, f.token);
        var comando = Map.of("versaoEsperada", inventario.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID(), "origemRevisaoId", oficial.at("/revisao/id").asText());
        var corrigida = postOk(path + "/revisoes", f.token, comando);
        assertThat(postOk(path + "/revisoes", f.token, comando)).isEqualTo(corrigida);
        assertThat(corrigida.at("/revisao/numero").asInt()).isEqualTo(2);
        assertThat(corrigida.path("revisaoOficialId")).isEqualTo(oficial.at("/revisao/id"));
        assertThat(corrigida.at("/revisao/origemId")).isEqualTo(oficial.at("/revisao/id"));
        var copias = getOk("/api/trabalho/revisoes/" + corrigida.at("/revisao/id").asText() + "/ciclos", f.token).path("ciclos");
        assertThat(copias).hasSize(1);
        var copia = copias.get(0);
        assertThat(copia.path("id")).isNotEqualTo(ciclo.path("id"));
        assertThat(copia.path("origemId")).isEqualTo(ciclo.path("id"));
        var documentoCopiado = (ObjectNode) copia.path("documento").deepCopy();
        assertThat(documentoCopiado.at("/erosao/consolidada/personalizacao/ativo").asBoolean()).isTrue();
        assertThat(documentoCopiado.at("/erosao/consolidada/personalizacao/campos").toString()).isEqualTo("[\"soloErodidoMedidoKgHaAno\"]");
        assertThat(documentoCopiado.at("/erosao/consolidada/dadosNecessarios").isObject()).isTrue();
        assertThat(documentoCopiado.at("/erosao/consolidada/dadosNecessarios")).isEmpty();
        ((ObjectNode) documentoCopiado.at("/erosao/consolidada")).remove("personalizacao");
        ((ObjectNode) documentoCopiado.at("/erosao/consolidada")).remove("dadosNecessarios");
        assertThat(documentoCopiado.at("/contextoAmbiental/personalizacaoProducao/ativo").asBoolean()).isFalse();
        assertThat(documentoCopiado.at("/contextoAmbiental/personalizacaoProducao/campos")).isEmpty();
        assertThat(documentoCopiado.at("/contextoAmbiental/personalizacaoProducao/camposConvertidos").toString()).isEqualTo("[\"fracaoMateriaSecaManual\",\"fracaoCarbonoMateriaSeca\"]");
        ((ObjectNode) documentoCopiado.path("contextoAmbiental")).remove("personalizacaoProducao");
        assertThat(documentoCopiado.at("/contextoAmbiental/personalizacaoNitrogenio/ativo").asBoolean()).isTrue();
        assertThat(documentoCopiado.at("/contextoAmbiental/personalizacaoNitrogenio/campos")).extracting(JsonNode::asText).containsExactly("fracaoAreaRenovadaAnualmente");
        ((ObjectNode) documentoCopiado.path("contextoAmbiental")).remove("personalizacaoNitrogenio");
        assertThat(documentoCopiado).isEqualTo(ciclo.path("documento"));
        assertThat(copia.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(getOk("/api/trabalho/ciclos/" + copia.path("id").asText() + "/resultados", f.token)).isEmpty();
        assertThat(getOk("/api/trabalho/revisoes/" + corrigida.at("/revisao/id").asText() + "/previa", f.token).path("contribuicoes")).isEmpty();
        assertThat(getOk(path + "/resultado-oficial", f.token)).isEqualTo(oficial);
        assertThat(getOk(f.path + "/resultado-finalizado", f.token)).isEqualTo(oficial);
        assertThat(getOk(f.path + "/ciclos", f.token).path("ciclos").get(0)).isEqualTo(ciclo);
        assertThat(postResponse(path + "/revisoes", f.token, Map.of("versaoEsperada", corrigida.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID(), "origemRevisaoId", oficial.at("/revisao/id").asText())).getStatusCode().value()).isEqualTo(409);
    }
    @Test
    void finalizaSemRecalcularEConsultaOficialImutavelMesmoSemMetadados() throws Exception {
        var f = preparar();
        var ciclo = concluir(f);
        var pronta = getOk(f.path + "/prontidao", f.token);
        assertThat(pronta.path("bloqueios")).as(pronta.toPrettyString()).isEmpty();
        var historico = getOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/resultados", f.token);
        var comando = finalizar(pronta);
        var oficial = postOk(f.path + "/finalizacao", f.token, comando);
        assertThat(oficial.at("/revisao/estado").asText()).isEqualTo("FINALIZADA");
        assertThat(postOk(f.path + "/finalizacao", f.token, comando)).isEqualTo(oficial);
        assertThat(getOk("/api/trabalho/inventarios/" + f.inventario.path("id").asText() + "/resultado-oficial", f.token)).isEqualTo(oficial);
        assertThat(oficial.at("/preparacaoEntrega/preparacaoCompleta").asBoolean()).isFalse();
        assertThat(oficial.path("exportacaoDisponivel").asBoolean()).isFalse();
        assertThat(getOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/resultados", f.token)).isEqualTo(historico);
        assertThat(postResponse("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/reabertura", f.token, comando(ciclo.path("versao").asLong())).getStatusCode().value()).isEqualTo(409);
        var inventario = getOk("/api/trabalho/inventarios/" + f.inventario.path("id").asText(), f.token);
        assertThat(inventario.path("rascunhoAtivoId").isNull()).isTrue();
        assertThat(inventario.path("revisaoOficialId")).isEqualTo(f.inventario.at("/revisao/id"));
    }
    @Test
    void prontidaoExigeCicloAtivoENaoPublicaInventarioVazio() throws Exception {
        var f = preparar();
        var pronta = getOk(f.path + "/prontidao", f.token);
        assertThat(pronta.path("pronta").asBoolean()).isFalse();
        assertThat(pronta.path("bloqueios")).anyMatch(b -> "SEM_CICLOS_ATIVOS".equals(b.path("codigo").asText()));
        assertThat(postResponse(f.path + "/finalizacao", f.token, Map.of("versaoEsperada", 1,
                "versoesCiclos", Map.of(), "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(422);
        assertThat(getOk("/api/trabalho/inventarios/" + f.inventario.path("id").asText(), f.token).path("revisaoOficialId").isNull()).isTrue();
    }

    private Map<String, Object> comando(long versao) { return Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()); }
    private Map<String, Object> finalizar(JsonNode pronta) { return Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(), "versoesCiclos", pronta.path("versoesCiclos"), "chaveIdempotente", UUID.randomUUID()); }
    private ObjectNode medida(String valor, String unidade) { return objectMapper.createObjectNode().put("valor", valor).put("unidade", unidade).put("escala", 6); }
    private JsonNode concluir(Fixture f) throws Exception {
        var ciclo = postOk(f.path + "/ciclos", f.token, comando(1));
        var doc = (ObjectNode) ciclo.path("documento").deepCopy();
        doc.put("nome", "Milho anual").put("culturaCodigo", "maize").put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        doc.set("area", medida("2", "ha")); doc.set("producao", medida("6", "t"));
        var ambiente = doc.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA").put("tipoSoloOrganico", "SELECT");
        var origens = ambiente.putObject("origens").put("baseProducao", "Pesagem da fixture").put("tipoSoloOrganico", "Laudo da fixture");
        for (String[] dado : List.of(new String[]{"irrigacaoMmAno", "0", "mm/ano"}, new String[]{"profundidadeRaizM", "1", "m"},
                new String[]{"nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha"}, new String[]{"nitrogenioPastejoCppKgN", "0", "kg N"},
                new String[]{"nitrogenioPastejoSoKgN", "0", "kg N"}, new String[]{"fracaoResiduosRemovida", "0", "fracao"},
                new String[]{"fracaoAreaRenovadaAnualmente", "1", "fracao"},
                new String[]{"perdaCarbonoSoloTC", "0", "t C"}, new String[]{"relacaoCnMateriaOrganicaSolo", "15", "C/N"}, new String[]{"areaSoloOrganicoHa", "0", "ha"})) {
            ambiente.set(dado[0], medida(dado[1], dado[2])); origens.put(dado[0], "Laudo sintético para teste de ciclo de vida");
        }
        doc.putObject("queima").put("modo", "CONSOLIDADA").putArray("recortes");
        ((ObjectNode) doc.path("queima")).putObject("consolidada").put("id", UUID.randomUUID().toString()).put("declaracao", "NAO_OCORREU").put("fonte", "Registro da fixture");
        var luc = doc.putObject("contextoCarbono").putObject("lucBrluc");
        luc.set("taxa", medida("0", "tCO2/ha/ano")); luc.put("fonteLuc", "BRLUC sintético").put("periodoBrluc", "2026").put("produtoAgricola", "Milho").put("geografiaBrluc", "Mato Grosso");
        var erosao = doc.putObject("erosao").put("modo", "CONSOLIDADA"); erosao.putArray("recortes");
        var dadosErosao = erosao.putObject("consolidada"); dadosErosao.set("soloErodidoMedidoKgHaAno", medida("1000", "kg solo/ha/ano"));
        dadosErosao.putObject("origens").put("soloErodidoMedidoKgHaAno", "Medição sintética anual");
        var metais = doc.putObject("metais").put("anoReferencia", "2026").put("baseAnualConfirmada", true).put("fontePeriodo", "Ano civil completo da fixture");
        metais.set("teoresColheita", teores("mg/kg MS", "0"));
        var entrada = objectMapper.createObjectNode().put("id", UUID.randomUUID().toString()).put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        entrada.set("quantidade", medida("100", "kg/ha")); entrada.putObject("mineral").put("grupo", "UREA");
        entrada.putObject("metais").set("teores", teores("mg/kg produto", "1"));
        doc.putArray("etapas").add(objectMapper.valueToTree(Map.of("id", UUID.randomUUID(), "tipo", "FERTILIZACAO_BASE", "nome", "Adubação", "declaracao", "INFORMADO",
                "fonte", Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of()), "entradas", List.of(entrada))));
        var path = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var salvo = putResponse(path + "/documento", f.token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "sessaoEdicao", UUID.randomUUID(), "documento", doc));
        assertThat(salvo.getStatusCode().value()).as(salvo.getBody()).isEqualTo(200);
        var concluido = postResponse(path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        assertThat(concluido.getStatusCode().value()).as(concluido.getBody()).isEqualTo(200);
        return body(concluido).path("ciclo");
    }
    private JsonNode teores(String unidade, String valor) { return objectMapper.valueToTree(Map.of("unidade", unidade, "fonte", "Valores sintéticos declarados para teste", "valores", Map.of("cd", valor, "cu", valor, "pb", valor, "cr", valor, "hg", valor, "as", valor))); }
    private Fixture preparar() throws Exception {
        var token = tokenUsuario("revisoes-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Revisões", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda original", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "Safra", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "solo", Map.of("ph", "7.1", "fonte", "Laudo"), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        return new Fixture(token, "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText(), inventario, projeto, fazenda);
    }
    private record Fixture(String token, String path, JsonNode inventario, JsonNode projeto, JsonNode fazenda) { }
}
