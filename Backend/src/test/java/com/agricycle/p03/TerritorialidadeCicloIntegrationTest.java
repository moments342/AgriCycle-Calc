package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

class TerritorialidadeCicloIntegrationTest extends IntegrationTestSupport {
    @Test
    void reutilizaApenasDadosDaMesmaSafraComNovasIdentidadesEAreaDoDestino(@Autowired JdbcTemplate banco) throws Exception {
        String token = tokenUsuario("modelo-safra-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var talhoes = inventario.at("/revisao/contexto/talhoes");
        String norte = talhoes.at("/0/id").asText(), sul = talhoes.at("/1/id").asText();
        String ciclos = "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText() + "/ciclos";
        var origem = postOk(ciclos, token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "talhaoId", norte, "estacao", "VERAO"));
        assertThat(getOk(ciclos, token).path("modelosSafra")).isEmpty();
        var documento = (ObjectNode) origem.path("documento").deepCopy();
        documento.put("culturaCodigo", "maize").put("dataInicial", "2026-01-01").put("dataFinal", "2026-04-30");
        ((ObjectNode) documento.at("/safra/produtividade")).put("valor", "4.2");
        var etapa = (ObjectNode) documentoDistribuido(origem, inventario).at("/etapas/0").deepCopy();
        ((ObjectNode) etapa.path("fonte")).putArray("talhaoIds").add(norte);
        etapa.withArray("recortes").remove(1);
        documento.putArray("etapas").add(etapa);
        documento.putObject("queima").put("modo", "DISTRIBUIDA").putArray("recortes").addObject()
                .put("id", UUID.randomUUID().toString()).put("talhaoId", norte).put("declaracao", "NAO_OCORREU");
        documento.putObject("erosao").put("modo", "DISTRIBUIDA").putArray("recortes").addObject()
                .put("talhaoId", norte).putObject("dados").put("fatoresRegionaisConfirmados", true);
        String urlOrigem = "/api/trabalho/ciclos/" + origem.path("id").asText();
        var salvo = putOk(urlOrigem + "/documento", token, salvar(documento, 1));
        ObjectNode legado = salvo.path("documento").deepCopy();
        var entradas = (com.fasterxml.jackson.databind.node.ArrayNode) legado.at("/etapas/0/recortes/0/entradas");
        entradas.addObject().put("id", UUID.randomUUID().toString()).put("produto", "Diesel antigo")
                .put("tipo", "COMBUSTIVEL").put("declaracao", "INFORMADO").set("quantidade", objectMapper.valueToTree(medida("10", "L")));
        for (var tipo : List.of("ENERGIA", "EMBALAGEM", "MATERIAL")) {
            var entrada = (ObjectNode) entradas.get(1);
            entrada.put("tipo", tipo).set("quantidade", objectMapper.valueToTree(medida("10", tipo.equals("EMBALAGEM") ? "kg" : "kWh/ha")));
            assertThat(putResponse(urlOrigem + "/documento", token, salvar(legado, 2)).getStatusCode().value()).isEqualTo(400);
        }
        ((ObjectNode) entradas.get(1)).put("tipo", "COMBUSTIVEL").set("quantidade", objectMapper.valueToTree(medida("10", "L")));
        var rejeitada = putResponse(urlOrigem + "/documento", token, salvar(legado, 2));
        assertThat(rejeitada.getStatusCode().value()).isEqualTo(400);
        assertThat(rejeitada.getBody()).contains("combustíveis ou operações como insumos");
        entradas.addObject().put("id", UUID.randomUUID().toString()).put("produto", "Aplicação antiga")
                .put("tipo", "OPERACAO").put("declaracao", "INFORMADO").set("quantidade", objectMapper.valueToTree(medida("1", "h")));
        entradas.addObject().put("id", UUID.randomUUID().toString()).put("produto", "Eletricidade antiga")
                .put("tipo", "ENERGIA").put("declaracao", "INFORMADO").set("quantidade", objectMapper.valueToTree(medida("10", "kWh")));
        banco.update("update documentos_ciclo set documento = ? where ciclo_id = ? and versao = 2",
                legado.toString(), UUID.fromString(origem.path("id").asText()));
        var troca = legado.deepCopy();
        ((ObjectNode) troca.at("/etapas/0/recortes/0/entradas/1")).put("tipo", "OPERACAO");
        var trocaRejeitada = putResponse(urlOrigem + "/documento", token, salvar(troca, 2));
        assertThat(trocaRejeitada.getStatusCode().value()).isEqualTo(400);
        assertThat(trocaRejeitada.getBody()).contains("combustíveis ou operações como insumos");
        var modelo = getOk(ciclos, token).at("/modelosSafra/VERAO");
        assertThat(modelo.path("cicloId")).isEqualTo(origem.path("id"));
        assertThat(modelo.path("automatico").asBoolean(true)).isFalse();
        var escolha = Map.of("cicloId", origem.path("id").asText(), "reutilizar", true);
        assertThat(postResponse(ciclos, token, Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID(),
                "talhaoId", sul, "estacao", "INVERNO", "escolhaSafra", escolha)).getStatusCode().value()).isEqualTo(409);
        var comando = Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID(), "talhaoId", sul, "estacao", "VERAO", "escolhaSafra", escolha);
        var copia = postOk(ciclos, token, comando);
        assertThat(postOk(ciclos, token, comando)).isEqualTo(copia);
        assertThat(copia.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(copia.at("/producaoTotal/valor").asText()).isEqualTo("29.4");
        var doc = copia.path("documento");
        assertThat(doc.toString()).doesNotContain(norte);
        for (String caminho : List.of("/etapas/0/fonte/talhaoIds/0", "/etapas/0/recortes/0/talhaoId", "/queima/recortes/0/talhaoId", "/erosao/recortes/0/talhaoId"))
            assertThat(doc.at(caminho).asText()).isEqualTo(sul);
        for (String caminho : List.of("/etapas/0/id", "/etapas/0/recortes/0/entradas/0/id", "/queima/recortes/0/id"))
            assertThat(doc.at(caminho).asText()).isNotBlank().isNotEqualTo(documento.at(caminho).asText());
        assertThat(doc.at("/etapas/0/recortes/0/entradas/0/quantidade")).isEqualTo(etapa.at("/recortes/0/entradas/0/quantidade"));
        assertThat(doc.at("/erosao/recortes/0/dados/fatoresRegionaisConfirmados").asBoolean()).isTrue();
        assertThat(doc.at("/etapas/0/recortes/0/entradas")).hasSize(1);
        assertThat(getOk(urlOrigem, token).path("documento")).isEqualTo(legado);
        assertThat(getOk(ciclos, token).at("/modelosSafra/VERAO/automatico").asBoolean()).isTrue();
    }

    @Test
    void preservaColheitaETransporteAntigosSemPermitirCadastroOuCopia(@Autowired JdbcTemplate banco) throws Exception {
        String token = tokenUsuario("etapas-antigas-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var talhoes = inventario.at("/revisao/contexto/talhoes");
        String ciclos = "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText() + "/ciclos";
        var origem = postOk(ciclos, token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(),
                "talhaoId", talhoes.at("/0/id").asText(), "estacao", "VERAO"));
        String id = origem.path("id").asText();
        String url = "/api/trabalho/ciclos/" + id + "/documento";
        ObjectNode legado = origem.path("documento").deepCopy();
        for (String tipo : List.of("COLHEITA", "TRANSPORTE_INTERNO")) {
            var etapa = objectMapper.createObjectNode().put("id", UUID.randomUUID().toString()).put("tipo", tipo)
                    .put("nome", tipo).put("declaracao", "INFORMADO");
            etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
            etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("produto", "Caixa")
                    .put("tipo", "MATERIAL").put("declaracao", "INFORMADO").set("quantidade", objectMapper.valueToTree(medida("1", "un")));
            ObjectNode novo = origem.path("documento").deepCopy();
            novo.withArray("etapas").add(etapa);
            var rejeitada = putResponse(url, token, salvar(novo, 1));
            assertThat(rejeitada.getStatusCode().value()).isEqualTo(400);
            assertThat(rejeitada.getBody()).contains("Colheita ou Transporte interno");
            legado.withArray("etapas").add(etapa);
        }
        banco.update("update documentos_ciclo set documento = ? where ciclo_id = ? and versao = 1", legado.toString(), UUID.fromString(id));
        assertThat(getOk(ciclos, token).path("modelosSafra")).isEmpty();
        var troca = legado.deepCopy();
        ((ObjectNode) troca.at("/etapas/0")).put("tipo", "TRANSPORTE_INTERNO");
        assertThat(putResponse(url, token, salvar(troca, 1)).getStatusCode().value()).isEqualTo(400);
        legado.put("culturaCodigo", "maize");
        var salvo = putOk(url, token, salvar(legado, 1));
        assertThat(salvo.at("/documento/etapas")).isEqualTo(legado.path("etapas"));
        assertThat(salvo.path("overviewEtapas")).isEmpty();

        var destino = postOk(ciclos, token, Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID(),
                "talhaoId", talhoes.at("/1/id").asText(), "estacao", "VERAO", "escolhaSafra", Map.of("cicloId", id, "reutilizar", true)));
        assertThat(destino.at("/documento/culturaCodigo").asText()).isEqualTo("maize");
        assertThat(destino.at("/documento/etapas")).isEmpty();
        for (var etapa : legado.path("etapas")) {
            var comando = Map.of("origemCicloId", id, "origemVersaoEsperada", 2, "etapaId", etapa.path("id").asText(),
                    "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID());
            var rejeitada = postResponse("/api/trabalho/ciclos/" + destino.path("id").asText() + "/copiar-etapa", token, comando);
            assertThat(rejeitada.getStatusCode().value()).isEqualTo(400);
            assertThat(rejeitada.getBody()).contains("Colheita ou Transporte interno");
        }
    }

    @Test
    void copiaAplicacaoDeSafraParaOTalhaoDaSafraDeDestino() throws Exception {
        String token = tokenUsuario("copia-safra-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var talhoes = inventario.at("/revisao/contexto/talhoes");
        String talhaoOrigem = talhoes.get(0).path("id").asText(), talhaoDestino = talhoes.get(1).path("id").asText();
        String ciclos = "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText() + "/ciclos";
        var origem = postOk(ciclos, token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "talhaoId", talhaoOrigem, "estacao", "VERAO"));
        var destino = postOk(ciclos, token, Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID(), "talhaoId", talhaoDestino, "estacao", "INVERNO"));
        var documento = (ObjectNode) origem.path("documento").deepCopy();
        var etapa = (ObjectNode) documentoDistribuido(origem, inventario).at("/etapas/0").deepCopy();
        ((ObjectNode) etapa.path("fonte")).putArray("talhaoIds").add(talhaoOrigem);
        ((com.fasterxml.jackson.databind.node.ArrayNode) etapa.path("recortes")).remove(1);
        documento.putArray("etapas").add(etapa);
        putOk("/api/trabalho/ciclos/" + origem.path("id").asText() + "/documento", token, salvar(documento, 1));

        var comando = Map.of("origemCicloId", origem.path("id").asText(), "origemVersaoEsperada", 2, "etapaId", etapa.path("id").asText(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID());
        var copiado = postOk("/api/trabalho/ciclos/" + destino.path("id").asText() + "/copiar-etapa", token, comando);
        assertThat(copiado.at("/documento/etapas/0/fonte/talhaoIds/0").asText()).isEqualTo(talhaoDestino);
        assertThat(copiado.at("/documento/etapas/0/recortes/0/talhaoId").asText()).isEqualTo(talhaoDestino);
        assertThat(copiado.at("/documento/etapas/0/recortes/0/entradas/0/quantidade")).isEqualTo(etapa.at("/recortes/0/entradas/0/quantidade"));
        assertThat(copiado.at("/documento/etapas/0/recortes/0/entradas/0/id")).isNotEqualTo(etapa.at("/recortes/0/entradas/0/id"));
    }

    @Test
    void fixaTalhaoEEstacaoECalculaMassaAPartirDaProdutividade() throws Exception {
        String token = tokenUsuario("safra-talhao-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var talhoes = inventario.at("/revisao/contexto/talhoes");
        var talhao = talhoes.get(0);
        String id = talhao.path("id").asText();
        String ciclos = "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText() + "/ciclos";
        var comando = Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "talhaoId", id, "estacao", "VERAO");
        var ciclo = postOk(ciclos, token, comando);
        assertThat(postOk(ciclos, token, comando)).isEqualTo(ciclo);
        assertThat(ciclo.at("/documento/nome").asText()).isEqualTo("Ciclo de verão " + talhao.path("nome").asText());
        assertThat(ciclo.at("/documento/talhaoIds")).containsExactly(talhao.path("id"));
        assertThat(ciclo.at("/documento/area/valor")).isEqualTo(talhao.path("area"));
        assertThat(postResponse(ciclos, token, Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID(), "talhaoId", id, "estacao", "VERAO"))
                .getStatusCode().value()).isEqualTo(409);
        assertThat(postResponse(ciclos, token, Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID(), "talhaoId", UUID.randomUUID(), "estacao", "INVERNO"))
                .getStatusCode().value()).isEqualTo(400);
        var inverno = postOk(ciclos, token, Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID(), "talhaoId", id, "estacao", "INVERNO"));
        assertThat(inverno.at("/documento/nome").asText()).isEqualTo("Ciclo de inverno " + talhao.path("nome").asText());

        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = (ObjectNode) ciclo.path("documento").deepCopy();
        ((ObjectNode) documento.path("area")).put("valor", "2.125");
        ((ObjectNode) documento.at("/areasTalhoes/0/area")).put("valor", "2.125");
        ((ObjectNode) documento.at("/safra/produtividade")).put("valor", "3800.25").put("unidade", "kg/ha");
        var salvo = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(salvo.at("/producaoTotal/valor").asText()).isEqualTo("8.07553125");
        assertThat(salvo.at("/producaoTotal/unidade").asText()).isEqualTo("t");
        assertThat(salvo.at("/documento/producao/valor").asText()).isEmpty();
        documento.put("nome", "Outro nome");
        assertThat(putResponse(caminho + "/documento", token, salvar(documento, 2)).getStatusCode().value()).isEqualTo(409);

        var inventarioSemTalhoes = inventario(token, false, false);
        String semTalhoes = "/api/trabalho/revisoes/" + inventarioSemTalhoes.at("/revisao/id").asText() + "/ciclos";
        assertThat(postResponse(semTalhoes, token, comando).getStatusCode().value()).isEqualTo(409);
        assertThat(postResponse(semTalhoes, token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "talhaoId", id, "estacao", "VERAO"))
                .getStatusCode().value()).isEqualTo(400);
        assertThat(postOk(semTalhoes, token, comando(1)).at("/documento/safra").isMissingNode()).isTrue();
    }

    @Test
    void consideraAreasConhecidasMesmoQuandoOutroRecorteEstaIncompleto() throws Exception {
        String token = tokenUsuario("terr-parcial-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        String ciclos = "/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos";
        var primeiro = postOk(ciclos, token, comando(1));
        var parcial = documentoDistribuido(primeiro, inventario);
        ((ObjectNode) parcial.path("areasTalhoes").get(1).path("area")).put("valor", "");
        putOk("/api/trabalho/ciclos/" + primeiro.path("id").asText() + "/documento", token, salvar(parcial, 1));
        var segundo = postOk(ciclos, token, comando(getOk(ciclos, token).path("revisaoVersao").asLong()));
        var documento = documentoDistribuido(segundo, inventario);
        var ocupacoes = documento.putArray("ocupacoes");
        for (var id : documento.path("talhaoIds")) ocupacoes.addObject().put("cicloId", primeiro.path("id").asText()).put("talhaoId", id.asText()).put("tipo", "AREAS_SEPARADAS");
        String caminho = "/api/trabalho/ciclos/" + segundo.path("id").asText();
        var salvo = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(salvo.path("pendencias")).anySatisfy(p -> assertThat(p.path("mensagem").asText()).contains("capacidade", "Norte"));
        assertThat(postResponse(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 5, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(422);
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
    }

    @Test
    void preservaProducaoDerivadaMaiorQueLimiteDeUmaEntrada() throws Exception {
        String token = tokenUsuario("terr-soma-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        var documento = documentoDistribuido(ciclo, inventario);
        for (var parcela : documento.path("producaoTerritorial").path("parcelas"))
            ((ObjectNode) parcela.path("quantidade")).put("valor", "999999999999999999");
        var etapa = (ObjectNode) documento.path("etapas").get(0);
        var entrada = etapa.path("recortes").get(0).path("entradas").get(0).deepCopy();
        etapa.remove("recortes"); etapa.putArray("entradas").add(entrada);
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        etapa.putObject("solo").put("ph", "8").put("fonte", "Laudo do bloco");
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var salvo = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(salvo.path("pendencias")).isEmpty();
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var subexecucao = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(subexecucao.path("adaptacao").path("producaoTon").decimalValue()).isEqualByComparingTo("1999999999999999998");
        assertThat(subexecucao.path("resultado").path("porToneladaKgNh3").isNumber()).isTrue();
    }

    @Test
    void copiaRecortesSemCompartilharIdentidadesOuPerderDadosForaDaSelecao() throws Exception {
        String token = tokenUsuario("terr-copia-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        String ciclos = "/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos";
        var origem = postOk(ciclos, token, comando(1));
        var documentoOrigem = documentoDistribuido(origem, inventario);
        var etapa = (ObjectNode) documentoOrigem.path("etapas").get(0);
        etapa.putObject("solo").put("ph", "8").put("fonte", "Laudo copiado");
        String origemPath = "/api/trabalho/ciclos/" + origem.path("id").asText();
        putOk(origemPath + "/documento", token, salvar(documentoOrigem, 1));
        var destino = postOk(ciclos, token, comando(3));
        var documentoDestino = documento(destino, inventario);
        documentoDestino.put("dataInicial", "2026-07-01").put("dataFinal", "2026-12-31");
        ((ObjectNode) documentoDestino.path("area")).put("valor", "2");
        documentoDestino.putArray("talhaoIds").add(documentoOrigem.path("talhaoIds").get(0));
        documentoDestino.putArray("areasTalhoes").add(documentoOrigem.path("areasTalhoes").get(0).deepCopy());
        String destinoPath = "/api/trabalho/ciclos/" + destino.path("id").asText();
        putOk(destinoPath + "/documento", token, salvar(documentoDestino, 1));
        var comando = Map.of("origemCicloId", origem.path("id").asText(), "origemVersaoEsperada", 2, "etapaId", etapa.path("id").asText(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID());
        var copiado = postOk(destinoPath + "/copiar-etapa", token, comando);
        assertThat(postOk(destinoPath + "/copiar-etapa", token, comando)).isEqualTo(copiado);
        var copia = copiado.path("documento").path("etapas").get(0);
        assertThat(copia.path("id")).isNotEqualTo(etapa.path("id"));
        assertThat(copia.at("/solo/ph")).isEqualTo(etapa.at("/solo/ph"));
        assertThat(copia.at("/solo/fonte")).isEqualTo(etapa.at("/solo/fonte"));
        assertThat(copia.at("/solo/personalizacao/ativo").asBoolean()).isTrue();
        assertThat(copia.path("recortes")).hasSize(2);
        assertThat(copia.path("recortes").get(1).path("entradas").get(0).path("id")).isNotEqualTo(etapa.path("recortes").get(1).path("entradas").get(0).path("id"));
        assertThat(copiado.path("pendencias")).anySatisfy(p -> assertThat(p.path("campo").asText()).startsWith("etapa:"));
        ((ObjectNode) etapa.path("recortes").get(0).path("entradas").get(0).path("quantidade")).put("valor", "999");
        putOk(origemPath + "/documento", token, salvar(documentoOrigem, 2));
        assertThat(getOk(destinoPath, token).path("documento").path("etapas").get(0).path("recortes").get(0).path("entradas").get(0).path("quantidade").path("valor").asText()).isEqualTo("100");
    }

    @Test
    void normalizaPelaProducaoRealSemArredondarProdutividadeIntermediaria() throws Exception {
        String token = tokenUsuario("terr-razao-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        var documento = documentoDistribuido(ciclo, inventario);
        documento.remove("producaoTerritorial");
        ((ObjectNode) documento.path("producao")).put("valor", "0.000001");
        ((ObjectNode) documento.path("area")).put("valor", "3");
        ((ObjectNode) documento.path("areasTalhoes").get(0).path("area")).put("valor", "1");
        ((ObjectNode) documento.path("areasTalhoes").get(1).path("area")).put("valor", "2");
        var etapa = (ObjectNode) documento.path("etapas").get(0);
        var entrada = etapa.path("recortes").get(0).path("entradas").get(0).deepCopy();
        etapa.remove("recortes"); etapa.putArray("entradas").add(entrada);
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var resultado = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "AMONIA").path("resultado");
        assertThat(resultado.path("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("26.73");
        assertThat(resultado.path("porToneladaKgNh3").decimalValue()).isEqualByComparingTo("26730000");
    }

    @Test
    void somaBlocosMistosSemConfundirAreasProducaoOuContextos() throws Exception {
        String token = tokenUsuario("terr-misto-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        var documento = documentoDistribuido(ciclo, inventario);
        var consolidado = documento.withArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("nome", "Cobertura consolidada")
                .put("tipo", "FERTILIZACAO_COBERTURA").put("declaracao", "INFORMADO");
        consolidado.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        consolidado.putObject("solo").put("ph", "8").put("fonte", "Análise da cobertura");
        var entrada = (ObjectNode) documento.path("etapas").get(0).path("recortes").get(0).path("entradas").get(0).deepCopy();
        entrada.put("id", UUID.randomUUID().toString()); consolidado.putArray("entradas").add(entrada);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.path("resultado").path("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("90.72");
        assertThat(snapshot.path("resultado").path("totalKgNh3Ha").decimalValue()).isEqualByComparingTo("18.144");
        assertThat(snapshot.path("resultado").path("porToneladaKgNh3").decimalValue()).isEqualByComparingTo("18.144");
        assertThat(snapshot.path("subexecucoes")).hasSize(3);
        assertThat(snapshot.path("subexecucoes")).anySatisfy(s -> {
            assertThat(s.path("etapaId")).isEqualTo(consolidado.path("id"));
            assertThat(s.path("adaptacao").path("areaHa").decimalValue()).isEqualByComparingTo("5");
            assertThat(s.path("adaptacao").path("producaoTon").decimalValue()).isEqualByComparingTo("5");
            assertThat(s.path("adaptacao").path("phOrigem").asText()).isEqualTo("AJUSTE_REVISAO: Laudo geral");
        });
        assertThat(snapshot.path("aplicacoesNormalizadas")).hasSize(3);
        assertThat(getOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/previa", token).path("contribuicoes"))
                .filteredOn(c -> "AMONIA".equals(c.path("motor").asText())).hasSize(1);
    }

    @Test
    void preservaFatoresEGruposDistintosSemMediaArtificial() throws Exception {
        String token = tokenUsuario("terr-fatores-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        var documento = documentoDistribuido(ciclo, inventario);
        for (int i = 0; i < 2; i++) {
            var entrada = (ObjectNode) documento.path("etapas").get(0).path("recortes").get(i).path("entradas").get(0);
            entrada.put("produto", "Esterco").put("tipo", "FERTILIZANTE_ORGANICO").remove("mineral");
            entrada.putObject("esterco").put("grupoAnimal", i == 0 ? "CATTLE" : "PIGS").put("tipo", "STAPLE_MANURE").put("fatorSazonalPercentual", i == 0 ? "25" : "75");
        }
        var salvo = putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token, salvar(documento, 1));
        var campos = salvo.path("overviewEtapas").get(0).path("campos");
        assertThat(campos).anySatisfy(c -> {
            assertThat(c.path("codigo").asText()).isEqualTo("FATOR_SAZONAL_ESTERCOS");
            assertThat(c.path("situacao").asText()).isEqualTo("VARIA_POR_TALHAO");
            assertThat(c.path("regra").asText()).isEqualTo("PRESERVADO_POR_ENTRADA");
            assertThat(c.hasNonNull("valor")).isFalse();
            assertThat(c.path("origens")).extracting(o -> o.path("valor").asText()).containsExactly("25", "75");
        });
        assertThat(campos).anySatisfy(c -> {
            assertThat(c.path("codigo").asText()).isEqualTo("GRUPO_ANIMAL");
            assertThat(c.path("situacao").asText()).isEqualTo("VARIA_POR_TALHAO");
        });
    }

    @Test
    void ponderaConcentracaoDaVinhacaPeloVolumeAplicado() throws Exception {
        String token = tokenUsuario("terr-teor-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        var documento = documentoDistribuido(ciclo, inventario);
        for (int i = 0; i < 2; i++) {
            var entrada = (ObjectNode) documento.path("etapas").get(0).path("recortes").get(i).path("entradas").get(0);
            entrada.put("produto", "Vinhaça").put("tipo", "VINHACA").remove("mineral");
            entrada.set("quantidade", objectMapper.valueToTree(medida(i == 0 ? "10000" : "2", i == 0 ? "L/ha" : "mm")));
            entrada.putObject("vinhaca").put("origemTeorN", "MANUAL").put("nitrogenioTotalKgNM3", i == 0 ? "0.2" : "0.6").put("fonte", "Laudo da vinhaça");
        }
        var salvo = putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token, salvar(documento, 1));
        assertThat(salvo.path("overviewEtapas").get(0).path("campos")).anySatisfy(c -> {
            assertThat(c.path("codigo").asText()).isEqualTo("N_VINHACA_CONCENTRACAO");
            assertThat(c.path("valor").asText()).isEqualTo("0.5");
            assertThat(c.path("unidade").asText()).isEqualTo("kg N/m3");
            assertThat(c.path("regra").asText()).isEqualTo("PONDERACAO_POR_VOLUME");
        });
    }

    @Test
    void ponderaComposicaoMineralPelaMassaAplicadaSemMediaDePercentuais() throws Exception {
        String token = tokenUsuario("terr-npk-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        var documento = documentoDistribuido(ciclo, inventario);
        for (int i = 0; i < 2; i++) {
            var entrada = (ObjectNode) documento.path("etapas").get(0).path("recortes").get(i).path("entradas").get(0);
            entrada.put("produto", "Fórmula informada");
            ((ObjectNode) entrada.path("quantidade")).put("valor", i == 0 ? "100" : "200");
            ((ObjectNode) entrada.path("mineral")).putObject("composicaoManual").put("percentualN", i == 0 ? "10" : "20")
                    .put("percentualP2o5", "0").put("percentualK2o", "0").put("fonte", "Laudo da formulação");
        }
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var salvo = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(salvo.path("overviewEtapas").get(0).path("campos")).anySatisfy(c -> {
            assertThat(c.path("codigo").asText()).isEqualTo("N_MINERAL_PERCENTUAL");
            assertThat(c.path("valor").asText()).isEqualTo("17.5");
            assertThat(c.path("unidade").asText()).isEqualTo("%");
            assertThat(c.path("regra").asText()).isEqualTo("PONDERACAO_POR_MASSA");
            assertThat(c.path("origens")).hasSize(2);
        });
        ((ObjectNode) documento.path("etapas").get(0).path("recortes").get(1).path("entradas").get(0).path("mineral").path("composicaoManual")).put("percentualN", "");
        var incompleto = putOk(caminho + "/documento", token, salvar(documento, 2));
        assertThat(incompleto.path("overviewEtapas").get(0).path("campos")).anySatisfy(c -> {
            assertThat(c.path("codigo").asText()).isEqualTo("N_MINERAL_PERCENTUAL");
            assertThat(c.path("situacao").asText()).isEqualTo("PENDENTE");
            assertThat(c.hasNonNull("valor")).isFalse();
        });
    }

    @Test
    void exigeConsorcioCoerenteEntreTresCiclosEConfereRevisaoConcorrente() throws Exception {
        String token = tokenUsuario("terr-grupo-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        String caminho = "/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos";
        var anteriores = new java.util.ArrayList<JsonNode>();
        ObjectNode ultimo = null;
        for (int i = 0; i < 3; i++) {
            var ciclo = postOk(caminho, token, comando(getOk(caminho, token).path("revisaoVersao").asLong()));
            var documento = documentoDistribuido(ciclo, inventario);
            var ocupacoes = documento.putArray("ocupacoes");
            for (int j = 0; j < anteriores.size(); j++) for (var id : documento.path("talhaoIds")) ocupacoes.addObject()
                    .put("cicloId", anteriores.get(j).path("id").asText()).put("talhaoId", id.asText()).put("tipo", i == 2 && j == 1 ? "AREAS_SEPARADAS" : "CONSORCIO");
            var salvo = putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token, salvar(documento, 1));
            if (i < 2) assertThat(salvo.path("pendencias")).isEmpty();
            else assertThat(salvo.path("pendencias")).anySatisfy(p -> assertThat(p.path("mensagem").asText()).contains("Concilie o consórcio"));
            anteriores.add(ciclo); ultimo = documento;
        }
        for (var o : ultimo.path("ocupacoes")) ((ObjectNode) o).put("tipo", "CONSORCIO");
        String terceiro = "/api/trabalho/ciclos/" + anteriores.get(2).path("id").asText();
        assertThat(putOk(terceiro + "/documento", token, salvar(ultimo, 2)).path("pendencias")).isEmpty();
        String primeiro = "/api/trabalho/ciclos/" + anteriores.get(0).path("id").asText();
        var primeiroAtual = getOk(primeiro, token);
        assertThat(primeiroAtual.path("pendencias")).isEmpty();
        long versaoRevisao = getOk(caminho, token).path("revisaoVersao").asLong();
        var alterado = (ObjectNode) primeiroAtual.path("documento").deepCopy(); alterado.put("dataFinal", "2026-05-31");
        putOk(primeiro + "/documento", token, salvar(alterado, 2));
        assertThat(postResponse(terceiro + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", versaoRevisao, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(terceiro + "/resultados", token)).isEmpty();
    }

    @Test
    void apontaReferenciasDeOcupacaoForaDaRevisaoOuParaSiMesmo() throws Exception {
        String token = tokenUsuario("terr-ref-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var externo = inventario(token);
        var outroCiclo = postOk("/api/trabalho/revisoes/" + externo.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        var documento = documentoDistribuido(ciclo, inventario);
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        long versao = 1;
        for (var destino : List.of(ciclo, outroCiclo)) {
            documento.putArray("ocupacoes").addObject().put("cicloId", destino.path("id").asText()).put("talhaoId", documento.path("talhaoIds").get(0).asText()).put("tipo", "CONSORCIO");
            var salvo = putOk(caminho + "/documento", token, salvar(documento, versao++));
            assertThat(salvo.path("pendencias")).anySatisfy(p -> {
                assertThat(p.path("campo").asText()).isEqualTo("ocupacao");
                assertThat(p.path("mensagem").asText()).contains("outro Ciclo desta mesma Revisão");
            });
        }
    }

    @Test
    void confereCapacidadeDaFazendaSemTalhoes() throws Exception {
        String token = tokenUsuario("terr-fazenda-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, false, false);
        String caminho = "/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos";
        var primeiro = postOk(caminho, token, comando(1));
        var documentoPrimeiro = documento(primeiro, inventario);
        ((ObjectNode) documentoPrimeiro.path("area")).put("valor", "6");
        putOk("/api/trabalho/ciclos/" + primeiro.path("id").asText() + "/documento", token, salvar(documentoPrimeiro, 1));
        var segundo = postOk(caminho, token, comando(3));
        var documento = documento(segundo, inventario);
        ((ObjectNode) documento.path("area")).put("valor", "6");
        documento.putArray("ocupacoes").addObject().put("cicloId", primeiro.path("id").asText()).putNull("talhaoId").put("tipo", "AREAS_SEPARADAS");
        String cicloPath = "/api/trabalho/ciclos/" + segundo.path("id").asText();
        var excedido = putOk(cicloPath + "/documento", token, salvar(documento, 1));
        assertThat(excedido.path("pendencias")).anySatisfy(p -> assertThat(p.path("mensagem").asText()).contains("capacidade", "Fazenda", "12 ha"));
        ((ObjectNode) documento.path("ocupacoes").get(0)).put("tipo", "CONSORCIO");
        var permitido = putOk(cicloPath + "/documento", token, salvar(documento, 2));
        assertThat(permitido.path("pendencias")).isEmpty();
    }

    @Test
    void somaTodosOsCiclosSimultaneosAlemDePares() throws Exception {
        String token = tokenUsuario("terr-tres-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        String caminho = "/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos";
        var anteriores = new java.util.ArrayList<JsonNode>();
        for (int i = 0; i < 3; i++) {
            var ciclo = postOk(caminho, token, comando(getOk(caminho, token).path("revisaoVersao").asLong()));
            var documento = documentoDistribuido(ciclo, inventario);
            ((ObjectNode) documento.path("area")).put("valor", "3");
            ((ObjectNode) documento.path("areasTalhoes").get(0).path("area")).put("valor", "1.2");
            ((ObjectNode) documento.path("areasTalhoes").get(1).path("area")).put("valor", "1.8");
            var ocupacoes = documento.putArray("ocupacoes");
            for (var anterior : anteriores) for (var id : documento.path("talhaoIds")) ocupacoes.addObject()
                    .put("cicloId", anterior.path("id").asText()).put("talhaoId", id.asText()).put("tipo", "AREAS_SEPARADAS");
            var salvo = putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token, salvar(documento, 1));
            if (i < 2) assertThat(salvo.path("pendencias")).isEmpty();
            else assertThat(salvo.path("pendencias")).anySatisfy(p -> assertThat(p.path("mensagem").asText()).contains("capacidade", "Norte"));
            anteriores.add(ciclo);
        }
    }

    @Test
    void consorcioExplicitoPermiteCompartilharAreaSemAceitarExcessoSeparado() throws Exception {
        String token = tokenUsuario("terr-consorcio-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        String ciclos = "/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos";
        var primeiro = postOk(ciclos, token, comando(1));
        putOk("/api/trabalho/ciclos/" + primeiro.path("id").asText() + "/documento", token, salvar(documentoDistribuido(primeiro, inventario), 1));
        var segundo = postOk(ciclos, token, comando(getOk(ciclos, token).path("revisaoVersao").asLong()));
        var documento = documentoDistribuido(segundo, inventario);
        var ocupacoes = documento.putArray("ocupacoes");
        for (var id : documento.path("talhaoIds")) ocupacoes.addObject().put("cicloId", primeiro.path("id").asText()).put("talhaoId", id.asText()).put("tipo", "AREAS_SEPARADAS");
        String caminho = "/api/trabalho/ciclos/" + segundo.path("id").asText();
        var excedido = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(excedido.path("pendencias")).anySatisfy(p -> assertThat(p.path("mensagem").asText()).contains("capacidade", "Norte"));
        assertThat(postResponse(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 5, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(422);
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
        ((ObjectNode) ocupacoes.get(0)).put("tipo", "CONSORCIO");
        var permitido = putOk(caminho + "/documento", token, salvar(documento, 2));
        assertThat(permitido.path("pendencias")).isEmpty();
        var concluido = postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 6, "chaveIdempotente", UUID.randomUUID()));
        assertThat(concluido.path("ciclo").path("estado").asText()).isEqualTo("CONCLUIDO");
        assertThat(resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "AMONIA").path("documento").path("ocupacoes")).isEqualTo(ocupacoes);
    }

    @Test
    void exigeClassificacaoNoDiaCompartilhadoEMantemReutilizacaoTemporal() throws Exception {
        String token = tokenUsuario("terr-periodo-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        String ciclos = "/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos";
        var primeiro = postOk(ciclos, token, comando(1));
        putOk("/api/trabalho/ciclos/" + primeiro.path("id").asText() + "/documento", token, salvar(documentoDistribuido(primeiro, inventario), 1));
        var segundo = postOk(ciclos, token, comando(getOk(ciclos, token).path("revisaoVersao").asLong()));
        var documento = documentoDistribuido(segundo, inventario);
        documento.put("dataInicial", "2026-06-30").put("dataFinal", "2026-12-31");
        String caminho = "/api/trabalho/ciclos/" + segundo.path("id").asText();
        var simultaneo = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(simultaneo.path("pendencias")).anySatisfy(p -> {
            assertThat(p.path("campo").asText()).isEqualTo("ocupacao");
            assertThat(p.path("mensagem").asText()).contains("Classifique");
        });
        documento.put("dataInicial", "2026-07-01");
        var sucessivo = putOk(caminho + "/documento", token, salvar(documento, 2));
        assertThat(sucessivo.path("pendencias")).isEmpty();
    }

    @Test
    void retomaNaEtapaDaPendenciaTerritorial() throws Exception {
        String token = tokenUsuario("terr-retoma-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        var documento = documentoDistribuido(ciclo, inventario);
        var etapa = documento.path("etapas").get(0);
        var recorte = (ObjectNode) etapa.path("recortes").get(1);
        recorte.put("declaracao", "AUSENTE");
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var salvo = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(salvo.path("pontoRetomada").path("subsecao").asText()).isEqualTo("ETAPA:" + etapa.path("id").asText());
        recorte.put("declaracao", "INFORMADO");
        ((ObjectNode) recorte.path("entradas").get(0)).put("produto", "");
        putOk(caminho + "/documento", token, salvar(documento, 2));
        assertThat(getOk(caminho, token).path("pontoRetomada").path("subsecao").asText()).isEqualTo("ETAPA:" + etapa.path("id").asText());
    }

    @Test
    void preservaEscalaDoVolumeDerivado() throws Exception {
        String token = tokenUsuario("terr-escala-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        var documento = documentoDistribuido(ciclo, inventario);
        for (var recorte : documento.path("etapas").get(0).path("recortes")) {
            var entrada = (ObjectNode) recorte.path("entradas").get(0);
            entrada.put("tipo", "AGUA").put("produto", "Água").remove("mineral");
            entrada.set("quantidade", objectMapper.valueToTree(medida("0.000001", "L")));
        }
        var salvo = putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token, salvar(documento, 1));
        var medida = salvo.path("overviewEtapas").get(0).path("quantidades").get(0).path("medida");
        assertThat(medida.path("valor").asText()).isEqualTo("0.000000002");
        assertThat(medida.path("unidade").asText()).isEqualTo("m3");
        assertThat(medida.path("escala").asInt()).isEqualTo(9);
        for (var recorte : documento.path("etapas").get(0).path("recortes"))
            ((ObjectNode) recorte.path("entradas").get(0).path("quantidade")).put("unidade", "L/ha");
        var ponderado = putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token, salvar(documento, 2));
        var dose = ponderado.path("overviewEtapas").get(0).path("quantidades").get(0).path("medida");
        assertThat(dose.path("valor").asText()).isEqualTo("0.000000001");
        assertThat(dose.path("escala").asInt()).isEqualTo(9);
    }

    @Test
    void normalizaUnidadesAntesDaPonderacaoTerritorial() throws Exception {
        String token = tokenUsuario("terr-unidades-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        var documento = documentoDistribuido(ciclo, inventario);
        for (int i = 0; i < 2; i++) {
            var recorte = (ObjectNode) documento.path("etapas").get(0).path("recortes").get(i);
            var material = (ObjectNode) recorte.path("entradas").get(0);
            material.put("tipo", "MATERIAL").put("produto", "Material").remove("mineral");
            material.set("quantidade", objectMapper.valueToTree(medida(i == 0 ? "1" : "500", i == 0 ? "t/ha" : "kg/ha")));
            recorte.withArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "AGUA").put("produto", "Irrigação")
                    .put("declaracao", "INFORMADO").set("quantidade", objectMapper.valueToTree(medida(i == 0 ? "10" : "20", i == 0 ? "mm" : "m3/ha")));
        }
        var salvo = putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token, salvar(documento, 1));
        var quantidades = salvo.path("overviewEtapas").get(0).path("quantidades");
        assertThat(quantidades).hasSize(2);
        assertThat(quantidades).anySatisfy(q -> {
            assertThat(q.path("tipo").asText()).isEqualTo("MATERIAL");
            assertThat(q.path("medida").path("valor").asText()).isEqualTo("700");
            assertThat(q.path("medida").path("unidade").asText()).isEqualTo("kg/ha");
        });
        assertThat(quantidades).anySatisfy(q -> {
            assertThat(q.path("tipo").asText()).isEqualTo("AGUA");
            assertThat(q.path("medida").path("valor").asText()).isEqualTo("52");
            assertThat(q.path("medida").path("unidade").asText()).isEqualTo("m3/ha");
        });
    }

    @Test
    void derivaOverviewComSomaPonderacaoECategoriasDistintas() throws Exception {
        String token = tokenUsuario("terr-overview-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documentoDistribuido(ciclo, inventario);
        for (int i = 0; i < 2; i++) {
            var recorte = (ObjectNode) documento.path("etapas").get(0).path("recortes").get(i);
            var material = (ObjectNode) recorte.path("entradas").get(0);
            material.put("tipo", "MATERIAL").put("produto", i == 0 ? "Material A" : "Material B").remove("mineral");
            ((ObjectNode) material.path("quantidade")).put("valor", i == 0 ? "100" : "200");
            recorte.withArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "SEMENTE").put("produto", "Semente")
                    .put("declaracao", "INFORMADO").set("quantidade", objectMapper.valueToTree(medida(i == 0 ? "2" : "3", "kg")));
        }
        var salvo = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(salvo.path("overviewEtapas")).hasSize(1);
        var overview = salvo.path("overviewEtapas").get(0);
        assertThat(overview.path("produtos").path("situacao").asText()).isEqualTo("VARIA_POR_TALHAO");
        assertThat(overview.path("quantidades")).anySatisfy(q -> {
            assertThat(q.path("tipo").asText()).isEqualTo("MATERIAL");
            assertThat(q.path("medida").path("valor").asText()).isEqualTo("160");
            assertThat(q.path("medida").path("unidade").asText()).isEqualTo("kg/ha");
            assertThat(q.path("regra").asText()).isEqualTo("PONDERACAO_POR_AREA");
        });
        assertThat(overview.path("quantidades")).anySatisfy(q -> {
            assertThat(q.path("tipo").asText()).isEqualTo("SEMENTE");
            assertThat(q.path("medida").path("valor").asText()).isEqualTo("5");
            assertThat(q.path("medida").path("unidade").asText()).isEqualTo("kg");
            assertThat(q.path("regra").asText()).isEqualTo("SOMA");
        });
        assertThat(getOk(caminho, token).path("documento")).isEqualTo(documento);
    }

    @Test
    void blocoConsolidadoHerdaContextoDaRevisaoIgnorandoPhLegado() throws Exception {
        String token = tokenUsuario("terr-contexto-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        String revisaoId = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documentoDistribuido(ciclo, inventario);
        var etapa = (ObjectNode) documento.path("etapas").get(0);
        var entrada = etapa.path("recortes").get(0).path("entradas").get(0).deepCopy();
        etapa.remove("recortes");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        etapa.putArray("entradas").add(entrada);
        etapa.putObject("solo").put("ph", "8").put("fonte", "Análise da aplicação");
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.path("adaptacao").path("phOrigem").asText()).isEqualTo("AJUSTE_REVISAO: Laudo geral");
        assertThat(snapshot.path("adaptacao").path("entrada").path("contexto").path("phSolo").decimalValue()).isEqualByComparingTo("6.2");
        assertThat(snapshot.path("resultado").path("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("44.55");
    }

    @Test
    void blocoDistribuidoHerdaCadaSoloTerritorialIgnorandoPhLegado() throws Exception {
        String token = tokenUsuario("territorio-solo-bloco-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        String revisaoId = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documentoDistribuido(ciclo, inventario);
        ((ObjectNode) documento.path("etapas").get(0)).putObject("solo").put("ph", "8").put("fonte", "Análise da aplicação");
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.path("resultado").path("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("46.17");
        assertThat(snapshot.path("subexecucoes")).hasSize(2).anySatisfy(s -> {
            assertThat(s.at("/adaptacao/phOrigem").asText()).isEqualTo("AJUSTE_TALHAO: Laudo Norte");
            assertThat(s.at("/adaptacao/entrada/contexto/phSolo").decimalValue()).isEqualByComparingTo("5.5");
        }).anySatisfy(s -> {
            assertThat(s.at("/adaptacao/phOrigem").asText()).isEqualTo("AJUSTE_TALHAO: Laudo Sul");
            assertThat(s.at("/adaptacao/entrada/contexto/phSolo").decimalValue()).isEqualByComparingTo("7.1");
        });
    }

    @Test
    void falhaDeRecorteImpedeSubtotalERepeticaoPreservaATentativaInteira() throws Exception {
        String token = tokenUsuario("territorio-falha-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        String revisaoId = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documentoDistribuido(ciclo, inventario);
        var sul = (ObjectNode) documento.path("etapas").get(0).path("recortes").get(1).path("entradas").get(0);
        sul.put("produto", "Esterco incompatível").put("tipo", "FERTILIZANTE_ORGANICO").remove("mineral");
        sul.set("quantidade", objectMapper.valueToTree(medida("1", "t/ha")));
        sul.putObject("esterco").put("grupoAnimal", "CATTLE").put("tipo", "PULLET_LITTER").put("fatorSazonalPercentual", "100");
        putOk(caminho + "/documento", token, salvar(documento, 1));
        var comando = Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID());
        var primeira = postOk(caminho + "/conclusao", token, comando);
        assertThat(postOk(caminho + "/conclusao", token, comando)).isEqualTo(primeira);
        var historico = getOk(caminho + "/resultados", token);
        assertThat(historico).hasSize(1);
        var snapshot = resultadoDoMotor(historico.get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(snapshot.has("resultado")).isFalse();
        assertThat(snapshot.path("subexecucoes")).hasSize(2);
        assertThat(snapshot.path("subexecucoes").get(0).path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(snapshot.path("subexecucoes").get(1).path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(snapshot.path("subexecucoes").get(0).path("resultado").path("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("17.82");
        var previa = getOk("/api/trabalho/revisoes/" + revisaoId + "/previa", token);
        assertThat(previa.path("contribuicoes")).noneMatch(c -> java.util.Set.of("AMONIA", "NO2", "NITRATE_LEACHING", "N2O_AR").contains(c.path("motor").asText()));
        assertThat(resultadoDoMotor(previa.path("contribuicoes"), "CO2_FOSSIL").path("quantidadeAbsoluta").decimalValue())
                .isEqualByComparingTo("146.666667");
        assertThat(resultadoDoMotor(previa.path("motores"), "AMONIA").path("situacao").asText()).isEqualTo("COM_ERRO");
    }

    @Test
    void preservaEmissaoDoRecorteQueNaoTeveColheitaSemDividirPorZero() throws Exception {
        String token = tokenUsuario("territorio-sem-colheita-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        String revisaoId = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documentoDistribuido(ciclo, inventario);
        var sul = (ObjectNode) documento.path("producaoTerritorial").path("parcelas").get(1);
        sul.put("declaracao", "NAO_OCORREU");
        ((ObjectNode) sul.path("quantidade")).put("valor", "");
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.path("resultado").path("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("46.17");
        assertThat(snapshot.path("resultado").path("porToneladaKgNh3").decimalValue()).isEqualByComparingTo("46.17");
        assertThat(snapshot.path("subexecucoes").get(1).path("resultado").path("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("28.35");
        assertThat(snapshot.path("subexecucoes").get(1).path("resultado").path("porToneladaKgNh3").isNull()).isTrue();
    }

    @Test
    void calculaRecortesSemRatearProducaoConsolidada() throws Exception {
        String token = tokenUsuario("territorio-sem-rateio-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        String revisaoId = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documentoDistribuido(ciclo, inventario);
        documento.remove("producaoTerritorial");
        ((ObjectNode) documento.path("producao")).put("valor", "10");
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.path("resultado").path("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("46.17");
        assertThat(snapshot.path("resultado").path("porToneladaKgNh3").decimalValue()).isEqualByComparingTo("4.617");
        assertThat(snapshot.path("subexecucoes")).hasSize(2).allSatisfy(s -> {
            assertThat(s.path("adaptacao").path("producaoTon").isNull()).isTrue();
            assertThat(s.path("adaptacao").path("produtividadeTonHa").isNull()).isTrue();
            assertThat(s.path("resultado").path("porToneladaKgNh3").isNull()).isTrue();
        });
    }

    @Test
    void calculaRecortesSeparadosEConsolidaMassasComProducaoReal() throws Exception {
        String token = tokenUsuario("territorio-calculo-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        String revisaoId = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documentoDistribuido(ciclo, inventario);
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var historico = getOk(caminho + "/resultados", token);
        assertThat(historico).hasSize(1);
        assertThat(historico.get(0).path("snapshots")).filteredOn(s -> "AMONIA".equals(s.path("motor").asText())).hasSize(1);
        var snapshot = resultadoDoMotor(historico.get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.path("subexecucoes")).hasSize(2);
        var norte = snapshot.path("subexecucoes").get(0);
        var sul = snapshot.path("subexecucoes").get(1);
        assertThat(snapshot.path("aplicacoesNormalizadas")).hasSize(2);
        var aplicacaoNorte = snapshot.path("aplicacoesNormalizadas").get(0);
        assertThat(aplicacaoNorte.path("entradaId")).isEqualTo(documento.path("etapas").get(0).path("recortes").get(0).path("entradas").get(0).path("id"));
        assertThat(aplicacaoNorte.path("talhaoId")).isEqualTo(documento.path("talhaoIds").get(0));
        assertThat(aplicacaoNorte.path("areaAtividadeHa").decimalValue()).isEqualByComparingTo("2");
        assertThat(aplicacaoNorte.path("valores").path("kgNHa").decimalValue()).isEqualByComparingTo("45");
        assertThat(aplicacaoNorte.path("baseTerritorial").asText()).isEqualTo("POR_HECTARE_DO_RECORTE");
        assertThat(aplicacaoNorte.path("papel").asText()).isEqualTo("DIAGNOSTICO");
        assertThat(norte.path("talhaoId")).isEqualTo(documento.path("talhaoIds").get(0));
        assertThat(sul.path("talhaoId")).isEqualTo(documento.path("talhaoIds").get(1));
        assertThat(norte.path("adaptacao").path("phOrigem").asText()).isEqualTo("AJUSTE_TALHAO: Laudo Norte");
        assertThat(sul.path("adaptacao").path("phOrigem").asText()).isEqualTo("AJUSTE_TALHAO: Laudo Sul");
        assertThat(norte.path("resultado").path("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("17.82");
        assertThat(sul.path("resultado").path("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("28.35");
        assertThat(norte.path("adaptacao").path("producaoTon").decimalValue()).isEqualByComparingTo("1");
        assertThat(sul.path("adaptacao").path("producaoTon").decimalValue()).isEqualByComparingTo("4");
        assertThat(snapshot.path("resultado").path("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("46.17");
        assertThat(snapshot.path("resultado").path("totalKgNh3Ha").decimalValue()).isEqualByComparingTo("9.234");
        assertThat(snapshot.path("resultado").path("porToneladaKgNh3").decimalValue()).isEqualByComparingTo("9.234");
        var contribuicoes = getOk("/api/trabalho/revisoes/" + revisaoId + "/previa", token).path("contribuicoes");
        assertThat(contribuicoes).filteredOn(c -> "AMONIA".equals(c.path("motor").asText())).hasSize(1);
        assertThat(resultadoDoMotor(contribuicoes, "AMONIA").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("46.17");
        assertThat(resultadoDoMotor(contribuicoes, "AMONIA").path("areaAtividadeHa").decimalValue()).isEqualByComparingTo("5");
        assertThat(resultadoDoMotor(contribuicoes, "AMONIA").path("producaoRealTon").decimalValue()).isEqualByComparingTo("5");
    }

    @Test
    void calculaBlocoConsolidadoSemConsumirAjustesDosTalhoes() throws Exception {
        String token = tokenUsuario("territorio-consolidado-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        String revisaoId = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documento(ciclo, inventario);
        ((ObjectNode) documento.path("producao")).put("valor", "");
        var parcelas = documento.putObject("producaoTerritorial").put("modo", "DISTRIBUIDA").putArray("parcelas");
        parcelas.addObject().put("talhaoId", documento.path("talhaoIds").get(0).asText()).put("declaracao", "INFORMADO").set("quantidade", objectMapper.valueToTree(medida("2", "t")));
        parcelas.addObject().put("talhaoId", documento.path("talhaoIds").get(1).asText()).put("declaracao", "INFORMADO").set("quantidade", objectMapper.valueToTree(medida("3000", "kg")));
        var etapa = documento.withArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação consolidada").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entrada = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("produto", "Ureia").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        entrada.set("quantidade", objectMapper.valueToTree(medida("100", "kg/ha")));
        entrada.putObject("mineral").put("grupo", "UREA");
        putOk(caminho + "/documento", token, salvar(documento, 1));
        var concluido = postOk(caminho + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        assertThat(concluido.path("ciclo").path("estado").asText()).isEqualTo("CONCLUIDO");
        var snapshot = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.path("adaptacao").path("phOrigem").asText()).isEqualTo("AJUSTE_REVISAO: Laudo geral");
        assertThat(snapshot.path("adaptacao").path("entrada").path("contexto").path("phSolo").decimalValue()).isEqualByComparingTo("6.2");
        assertThat(snapshot.path("resultado").path("totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("44.55");
        assertThat(snapshot.path("resultado").path("porToneladaKgNh3").decimalValue()).isEqualByComparingTo("8.91");
        assertThat(resultadoDoMotor(getOk("/api/trabalho/revisoes/" + revisaoId + "/previa", token).path("contribuicoes"), "AMONIA").path("producaoRealTon").decimalValue()).isEqualByComparingTo("5");
    }

    @Test
    void rejeitaAjustesDeSoloForaDaSelecaoOuDuplicadosEMantemPhInvalidoSalvavelSemCitacao() throws Exception {
        String token = tokenUsuario("territorio-solo-invalido-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        String fazendaId = inventario.path("fazendaId").asText();
        var ids = inventario.path("revisao").path("contexto").path("talhoes").findValuesAsText("id");
        var dados = new java.util.HashMap<String, Object>(Map.of("nome", "Outro Inventário", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "COM_TALHOES", "talhaoIds", ids, "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        var valido = Map.of("talhaoId", ids.get(0), "solo", Map.of("ph", "5.5", "fonte", "Laudo"));
        for (var ajustes : List.of(List.of(valido, valido), List.of(Map.of("talhaoId", UUID.randomUUID().toString(), "solo", Map.of("ph", "5.5", "fonte", "Laudo"))))) {
            dados.put("solosTalhoes", ajustes);
            assertThat(postResponse("/api/trabalho/fazendas/" + fazendaId + "/inventarios", token, dados).getStatusCode()).isEqualTo(org.springframework.http.HttpStatus.BAD_REQUEST);
        }
        assertThat(getOk("/api/trabalho/fazendas/" + fazendaId + "/inventarios", token)).hasSize(1);
        dados.put("solosTalhoes", List.of(Map.of("talhaoId", ids.get(0), "solo", Map.of("ph", "15"))));
        var salvo = postOk("/api/trabalho/fazendas/" + fazendaId + "/inventarios", token, dados);
        assertThat(salvo.at("/revisao/contexto/talhoes/0/solo/ph").asText()).isEqualTo("15");
    }

    @Test
    void preservaAjustesDeSoloPorTalhaoNaPreparacao() throws Exception {
        String token = tokenUsuario("territorio-solo-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        var contexto = inventario.path("revisao").path("contexto");
        assertThat(contexto.path("solo").path("ph").asText()).isEqualTo("6.2");
        assertThat(contexto.path("talhoes").get(0).path("solo").path("ph").asText()).isEqualTo("5.5");
        assertThat(contexto.path("talhoes").get(1).path("solo").path("ph").asText()).isEqualTo("7.1");
        assertThat(contexto.path("talhoes").get(1).path("solo").path("fonte").asText()).isEqualTo("Laudo Sul");
        assertThat(getOk("/api/trabalho/inventarios/" + inventario.path("id").asText(), token).path("revisao").path("contexto")).isEqualTo(contexto);
    }

    @Test
    void salvaEtapaDistribuidaComDeclaracaoEmCadaTalhao() throws Exception {
        String token = tokenUsuario("territorio-etapas-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documento(ciclo, inventario);
        var etapa = documento.withArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE")
                .put("nome", "Adubação por Talhão").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "DISTRIBUIDA").set("talhaoIds", documento.path("talhaoIds").deepCopy());
        etapa.putArray("entradas");
        var recortes = etapa.putArray("recortes");
        var norte = recortes.addObject().put("talhaoId", documento.path("talhaoIds").get(0).asText()).put("declaracao", "INFORMADO");
        var entrada = norte.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("produto", "Ureia")
                .put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        entrada.set("quantidade", objectMapper.valueToTree(medida("100", "kg/ha")));
        entrada.putObject("mineral").put("grupo", "UREA");
        recortes.addObject().put("talhaoId", documento.path("talhaoIds").get(1).asText()).put("declaracao", "NAO_OCORREU").putArray("entradas");
        var salvo = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(salvo.path("pendencias")).isEmpty();
        assertThat(getOk(caminho, token).path("documento")).isEqualTo(documento);
        recortes.remove(1);
        var incompleto = putOk(caminho + "/documento", token, salvar(documento, 2));
        assertThat(incompleto.path("pendencias")).anySatisfy(p -> assertThat(p.path("mensagem").asText()).contains("cada Talhão"));
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
    }

    @Test
    void exigeDeclaracaoCompletaSemZeroOuOrigensConcorrentesNaProducao() throws Exception {
        String token = tokenUsuario("territorio-cobertura-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documento(ciclo, inventario);
        ((ObjectNode) documento.path("producao")).put("valor", "");
        var producao = documento.putObject("producaoTerritorial").put("modo", "DISTRIBUIDA");
        var parcelas = producao.putArray("parcelas");
        var norte = parcelas.addObject().put("talhaoId", documento.path("talhaoIds").get(0).asText()).put("declaracao", "INFORMADO");
        norte.set("quantidade", objectMapper.valueToTree(medida("2", "t")));
        var incompleto = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(incompleto.path("pendencias")).anySatisfy(p -> assertThat(p.path("mensagem").asText()).contains("cada Talhão"));
        assertThat(incompleto.path("producaoTotal").path("valor").asText()).isEmpty();
        var sul = parcelas.addObject().put("talhaoId", documento.path("talhaoIds").get(1).asText()).put("declaracao", "NAO_OCORREU");
        sul.set("quantidade", objectMapper.valueToTree(medida("", "t")));
        var completo = putOk(caminho + "/documento", token, salvar(documento, 2));
        assertThat(completo.path("pendencias")).isEmpty();
        assertThat(completo.path("producaoTotal").path("valor").asText()).isEqualTo("2");
        norte.put("declaracao", "NAO_OCORREU");
        ((ObjectNode) norte.path("quantidade")).put("valor", "");
        var semProducao = putOk(caminho + "/documento", token, salvar(documento, 3));
        assertThat(semProducao.path("pendencias")).anySatisfy(p -> assertThat(p.path("mensagem").asText()).contains("maior que zero"));
        norte.put("declaracao", "INFORMADO");
        ((ObjectNode) norte.path("quantidade")).put("valor", "0");
        var zeroInformado = putOk(caminho + "/documento", token, salvar(documento, 4));
        assertThat(zeroInformado.path("pendencias")).anySatisfy(p -> assertThat(p.path("mensagem").asText()).contains("maior que zero"));
        ((ObjectNode) norte.path("quantidade")).put("valor", "2");
        ((ObjectNode) documento.path("producao")).put("valor", "10");
        var concorrente = putOk(caminho + "/documento", token, salvar(documento, 5));
        assertThat(concorrente.path("pendencias")).anySatisfy(p -> assertThat(p.path("mensagem").asText()).contains("Retire o total digitado para manter uma única fonte"));
        assertThat(concorrente.path("producaoTotal").path("valor").asText()).isEmpty();
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
    }

    @Test
    void derivaProducaoTotalDasParcelasSemPersistirSegundaOrigem() throws Exception {
        String token = tokenUsuario("territorio-producao-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documento(ciclo, inventario);
        ((ObjectNode) documento.path("producao")).put("valor", "");
        documento.set("producaoTerritorial", objectMapper.valueToTree(Map.of("modo", "DISTRIBUIDA", "parcelas", List.of(
                Map.of("talhaoId", documento.path("talhaoIds").get(0).asText(), "declaracao", "INFORMADO", "quantidade", medida("2", "t")),
                Map.of("talhaoId", documento.path("talhaoIds").get(1).asText(), "declaracao", "INFORMADO", "quantidade", medida("3000", "kg"))))));
        var salvo = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(salvo.path("pendencias")).isEmpty();
        assertThat(new java.math.BigDecimal(salvo.path("producaoTotal").path("valor").asText())).isEqualByComparingTo("5");
        assertThat(salvo.path("producaoTotal").path("unidade").asText()).isEqualTo("t");
        assertThat(getOk(caminho, token).path("documento")).isEqualTo(documento);
        assertThat(getOk(caminho, token).path("documento").path("producao").path("valor").asText()).isEmpty();
    }

    @Test
    void salvaParcelasEApontaDivergenciaDecimalExata() throws Exception {
        String token = tokenUsuario("territorio-area-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documento(ciclo, inventario);
        var salvo = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(salvo.path("pendencias")).isEmpty();
        assertThat(getOk(caminho, token).path("documento").path("areasTalhoes")).isEqualTo(documento.path("areasTalhoes"));
        ((ObjectNode) documento.path("areasTalhoes").get(1).path("area")).put("valor", "3.000001");
        var divergente = putOk(caminho + "/documento", token, salvar(documento, 2));
        assertThat(divergente.path("pendencias")).anySatisfy(p -> {
            assertThat(p.path("campo").asText()).isEqualTo("areasTalhoes");
            assertThat(p.path("mensagem").asText()).contains("exatamente");
        });
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
    }

    private JsonNode inventario(String token) throws Exception {
        return inventario(token, false);
    }
    private JsonNode inventario(String token, boolean ajustesSolo) throws Exception {
        return inventario(token, ajustesSolo, true);
    }
    private JsonNode inventario(String token, boolean ajustesSolo, boolean comTalhoes) throws Exception {
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Território " + UUID.randomUUID(), "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda territorial", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                        "talhoes", List.of(Map.of("nome", "Norte", "area", "3"), Map.of("nome", "Sul", "area", "7")), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var ids = List.of(fazenda.path("talhoes").get(0).path("id").asText(), fazenda.path("talhoes").get(1).path("id").asText());
        var dados = new java.util.HashMap<String, Object>(Map.of("nome", "Safra territorial", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", comTalhoes ? "COM_TALHOES" : "SEM_TALHOES",
                "talhaoIds", comTalhoes ? ids : List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        if (ajustesSolo) {
            dados.put("solo", Map.of("ph", "6.2", "fonte", "Laudo geral"));
            dados.put("solosTalhoes", List.of(Map.of("talhaoId", ids.get(0), "solo", Map.of("ph", "5.5", "fonte", "Laudo Norte")),
                    Map.of("talhaoId", ids.get(1), "solo", Map.of("ph", "7.1", "fonte", "Laudo Sul"))));
        }
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, dados);
    }
    private ObjectNode documento(JsonNode ciclo, JsonNode inventario) {
        ObjectNode documento = ciclo.path("documento").deepCopy();
        var contexto = inventario.path("revisao").path("contexto");
        documento.put("schemaVersao", 10).put("nome", "Cultura territorial").put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        documento.put("culturaCodigo", contexto.path("catalogos").path("culturas").path("dados").get(0).path("codigo").asText());
        documento.set("area", objectMapper.valueToTree(medida("5", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("10", "t")));
        if (contexto.path("talhoes").isEmpty()) return documento;
        var ids = List.of(contexto.path("talhoes").get(0).path("id").asText(), contexto.path("talhoes").get(1).path("id").asText());
        documento.set("talhaoIds", objectMapper.valueToTree(ids));
        documento.set("areasTalhoes", objectMapper.valueToTree(List.of(Map.of("talhaoId", ids.get(0), "area", medida("2", "ha")), Map.of("talhaoId", ids.get(1), "area", medida("3", "ha")))));
        return documento;
    }
    private ObjectNode documentoDistribuido(JsonNode ciclo, JsonNode inventario) {
        var documento = documento(ciclo, inventario);
        ((ObjectNode) documento.path("producao")).put("valor", "");
        var parcelas = documento.putObject("producaoTerritorial").put("modo", "DISTRIBUIDA").putArray("parcelas");
        var etapa = documento.withArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação distribuída").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "DISTRIBUIDA").set("talhaoIds", documento.path("talhaoIds").deepCopy());
        etapa.putArray("entradas");
        var recortes = etapa.putArray("recortes");
        for (int i = 0; i < 2; i++) {
            String talhaoId = documento.path("talhaoIds").get(i).asText();
            parcelas.addObject().put("talhaoId", talhaoId).put("declaracao", "INFORMADO").set("quantidade", objectMapper.valueToTree(medida(i == 0 ? "1" : "4", "t")));
            var entrada = recortes.addObject().put("talhaoId", talhaoId).put("declaracao", "INFORMADO").putArray("entradas").addObject()
                    .put("id", UUID.randomUUID().toString()).put("produto", "Ureia").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
            entrada.set("quantidade", objectMapper.valueToTree(medida("100", "kg/ha")));
            entrada.putObject("mineral").put("grupo", "UREA");
        }
        return documento;
    }
    private Map<String, Object> medida(String valor, String unidade) { return Map.of("valor", valor, "unidade", unidade, "escala", 6); }
    private Map<String, Object> comando(long versao) { return Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()); }
    private Map<String, Object> salvar(JsonNode documento, long versao) { return Map.of("documento", documento, "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID(), "sessaoEdicao", UUID.randomUUID()); }
}
