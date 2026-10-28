package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

/** Fronteiras aprovadas: comandos e consultas HTTP reais, com H2 descartável. */
class Issue54PhIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate banco;

    @Test
    void alterarAjusteLegadoDaEtapaNaoInvalidaResultadosNemCriaPendencias() throws Exception {
        String token = tokenUsuario("ph-herdado-atualidade-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, Map.of("ph", "7.1"));
        var ciclo = cicloMineral(token, inventario.path("revisao"));
        postOk(caminho(ciclo) + "/conclusao", token, Map.of("versaoEsperada", ciclo.path("versao").asLong(), "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var historico = getOk(caminho(ciclo) + "/resultados", token);
        var antes = getOk(caminho(ciclo) + "/requisitos-calculo", token);
        ciclo = getOk(caminho(ciclo), token);
        ciclo = postOk(caminho(ciclo) + "/reabertura", token, Map.of("versaoEsperada", ciclo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        ObjectNode documento = ciclo.path("documento").deepCopy();
        var solo = ((ObjectNode) documento.path("etapas").get(0)).putObject("solo").put("ph", "99").put("phNecessario", "8").put("fonte", "Laudo histórico preservado");
        solo.putObject("personalizacao").put("ativo", true).putArray("campos").add("ph");
        ciclo = salvar(token, ciclo, documento);
        assertThat(ciclo.path("pendencias")).noneMatch(p -> p.path("mensagem").asText().contains("pH"));
        assertThat(ciclo.at("/documento/etapas/0/solo")).isEqualTo(solo);
        var depois = getOk(caminho(ciclo) + "/requisitos-calculo", token);
        for (String motor : List.of("AMONIA", "NO2", "N2O_AR")) {
            assertThat(resultadoDoMotor(depois.path("calculos"), motor).path("situacaoResultado"))
                    .as(motor).isEqualTo(resultadoDoMotor(antes.path("calculos"), motor).path("situacaoResultado"));
        }
        assertPh(token, ciclo, "AJUSTE_REVISAO", "7.1");
        assertThat(getOk(caminho(ciclo) + "/resultados", token)).isEqualTo(historico);
    }

    @Test
    void selecaoEstruturalNulaRetornaErroDeCampoSemAlterarContexto() throws Exception {
        String token = tokenUsuario("ph-selecao54-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, Map.of("ph", "7.1"));
        String endpoint = "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText() + "/personalizacao";
        ObjectNode comando = objectMapper.valueToTree(Map.of("schemaVersao", 2, "solo", Map.of("personalizacao", Map.of("ativo", true, "campos", List.of("ph"))),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ((ObjectNode) comando.at("/solo/personalizacao")).putArray("campos").addNull();
        assertThat(putResponse(endpoint, token, comando).getStatusCode().value()).isEqualTo(400);
        ((ObjectNode) comando.at("/solo/personalizacao")).putArray("campos").add("ph");
        ((ObjectNode) comando.at("/solo/personalizacao")).putArray("camposConvertidos").addNull();
        assertThat(putResponse(endpoint, token, comando).getStatusCode().value()).isEqualTo(400);
        var real = getOk("/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText(), token);
        assertThat(real.path("versao").asInt()).isEqualTo(1);
        assertThat(real.path("contexto")).isEqualTo(inventario.at("/revisao/contexto"));
    }

    @Test
    void phNuloLegadoNaRevisaoETalhaoPermaneceSelecionadoEPendente() throws Exception {
        String token = tokenUsuario("ph-contexto-nulo54-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, null, true);
        var revisao = inventario.path("revisao");
        var ciclo = cicloMineral(token, revisao);
        String talhaoId = revisao.at("/contexto/talhoes/0/id").asText();
        ObjectNode contexto = revisao.path("contexto").deepCopy();
        contexto.putObject("solo").putNull("ph").put("fonte", "Ajuste geral iniciado");
        ((ObjectNode) contexto.path("talhoes").get(0)).putObject("solo").putNull("ph").put("fonte", "Ajuste territorial iniciado");
        banco.update("update revisoes set schema_versao = 1, contexto = ? where id = ?", contexto.toString(), UUID.fromString(revisao.path("id").asText()));
        assertPhPendente(token, ciclo, "AJUSTE_REVISAO");
        var migrada = postOk("/api/trabalho/revisoes/" + revisao.path("id").asText() + "/migracao-personalizacao", token,
                Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        for (String caminho : List.of("/contexto/solo", "/contexto/talhoes/0/solo")) {
            assertThat(migrada.at(caminho + "/ph").isNull()).isTrue();
            assertThat(migrada.at(caminho + "/personalizacao/ativo").asBoolean()).isTrue();
            assertThat(migrada.at(caminho + "/personalizacao/campos").toString()).isEqualTo("[\"ph\"]");
        }
        assertThat(migrada.at("/contexto/solo/fonte").asText()).isEqualTo("Ajuste geral iniciado");
        assertThat(migrada.at("/contexto/talhoes/0/solo/fonte").asText()).isEqualTo("Ajuste territorial iniciado");
        assertPhPendente(token, ciclo, "AJUSTE_REVISAO");
        ObjectNode documento = ciclo.path("documento").deepCopy();
        ObjectNode etapa = (ObjectNode) documento.path("etapas").get(0);
        var entradas = etapa.path("entradas").deepCopy();
        etapa.withObject("/fonte").put("modo", "DISTRIBUIDA").putArray("talhaoIds").add(talhaoId);
        etapa.putArray("entradas");
        etapa.putArray("recortes").addObject().put("talhaoId", talhaoId).put("declaracao", "INFORMADO").set("entradas", entradas);
        ciclo = salvar(token, ciclo, documento);
        assertPhPendente(token, ciclo, "AJUSTE_TALHAO");
        assertThat(getOk(caminho(ciclo) + "/resultados", token)).isEmpty();
    }
    private void assertPhPendente(String token, JsonNode ciclo, String origem) throws Exception {
        var amonia = resultadoDoMotor(getOk(caminho(ciclo) + "/requisitos-calculo", token).path("calculos"), "AMONIA");
        assertThat(amonia.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("PH");
            assertThat(r.at("/origem/tipo").asText()).isEqualTo(origem);
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
        });
    }

    @Test
    void mudarSomenteModoDoContextoPreservaBackupEChaveDistingueLimpezaExplicita() throws Exception {
        String token = tokenUsuario("ph-modo54-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, Map.of("ph", "7.1", "fonte", "Laudo preservado"));
        String endpoint = "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText() + "/personalizacao";
        var comando = Map.of("schemaVersao", 2, "solo", Map.of("personalizacao", Map.of("ativo", false, "campos", List.of("ph"))),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID());
        var salvo = putOk(endpoint, token, comando);
        assertThat(salvo.at("/contexto/solo/ph").asText()).isEqualTo("7.1");
        assertThat(salvo.at("/contexto/solo/fonte").asText()).isEqualTo("Laudo preservado");
        assertThat(putOk(endpoint, token, comando)).isEqualTo(salvo);
        ObjectNode limpeza = objectMapper.valueToTree(comando); ((ObjectNode) limpeza.path("solo")).putNull("ph");
        assertThat(putResponse(endpoint, token, limpeza).getStatusCode().value()).isEqualTo(409);
        limpeza.put("versaoEsperada", 2).put("chaveIdempotente", UUID.randomUUID().toString());
        assertThat(putOk(endpoint, token, limpeza).at("/contexto/solo/ph").asText()).isEmpty();
    }

    @Test
    void preservaPhNuloDaEtapaSemUsaLoNoLugarDaRevisao() throws Exception {
        String token = tokenUsuario("ph-nulo54-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, Map.of("ph", "7.1"));
        var ciclo = cicloMineral(token, inventario.path("revisao"));
        ObjectNode documento = ciclo.path("documento").deepCopy();
        ((ObjectNode) documento.path("etapas").get(0)).putObject("solo").putNull("ph").put("fonte", "Ajuste iniciado anteriormente");
        var salvo = salvar(token, ciclo, documento);
        assertThat(salvo.at("/documento/etapas/0/solo/ph").isNull()).isTrue();
        var relido = getOk(caminho(ciclo), token);
        assertThat(relido.at("/documento/etapas/0/solo/ph").isNull()).isTrue();
        assertThat(relido.at("/documento/etapas/0/solo/fonte").asText()).isEqualTo("Ajuste iniciado anteriormente");
        var amonia = resultadoDoMotor(getOk(caminho(ciclo) + "/requisitos-calculo", token).path("calculos"), "AMONIA");
        assertThat(amonia.path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("PH"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("AJUSTE_REVISAO"); assertThat(r.path("situacao").asText()).isEqualTo("DISPONIVEL"); });
    }

    @Test
    void fonteHistoricaSozinhaNaEtapaNaoCriaAjusteNaMigracao() throws Exception {
        String token = tokenUsuario("ph-fonte54-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, null);
        var ciclo = cicloMineral(token, inventario.path("revisao"));
        ObjectNode legado = ciclo.path("documento").deepCopy(); legado.put("schemaVersao", 10);
        ((ObjectNode) legado.path("etapas").get(0)).putObject("solo").put("fonte", "Metadado anterior sem ajuste");
        banco.update("update documentos_ciclo set documento = ?, schema_versao = 10 where ciclo_id = ? and versao = 2", legado.toString(), UUID.fromString(ciclo.path("id").asText()));
        assertPh(token, ciclo, "REGIONAL_CONGELADO", "5.383696842944581");
        var migrado = postOk(caminho(ciclo) + "/migracao", token, Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        assertThat(migrado.at("/documento/etapas/0/solo/personalizacao/ativo").asBoolean()).isFalse();
        assertThat(migrado.at("/documento/etapas/0/solo/fonte").asText()).isEqualTo("Metadado anterior sem ajuste");
        assertPh(token, ciclo, "REGIONAL_CONGELADO", "5.383696842944581");
    }

    @Test
    void herdaTalhaoRevisaoRegionalIgnorandoAjusteLegadoDaEtapa() throws Exception {
        String token = tokenUsuario("ph-territorial54-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, Map.of("ph", "6.5"), true);
        var revisao = inventario.path("revisao");
        String talhaoId = revisao.at("/contexto/talhoes/0/id").asText();
        var ciclo = cicloMineral(token, revisao);
        assertPh(token, ciclo, "AJUSTE_REVISAO", "6.5");
        ObjectNode documento = ciclo.path("documento").deepCopy();
        ObjectNode etapa = (ObjectNode) documento.path("etapas").get(0);
        var entradas = etapa.path("entradas").deepCopy();
        etapa.withObject("/fonte").put("modo", "DISTRIBUIDA").putArray("talhaoIds").add(talhaoId);
        etapa.putArray("entradas");
        var recorte = etapa.putArray("recortes").addObject().put("talhaoId", talhaoId).put("declaracao", "INFORMADO"); recorte.set("entradas", entradas);
        ciclo = salvar(token, ciclo, documento);
        assertPh(token, ciclo, "AJUSTE_TALHAO", "7.1");
        String endpoint = "/api/trabalho/revisoes/" + revisao.path("id").asText() + "/personalizacao";
        putOk(endpoint, token, Map.of("schemaVersao", 2, "solosTalhoes", List.of(Map.of("talhaoId", talhaoId,
                "solo", Map.of("ph", "99", "personalizacao", Map.of("ativo", false, "campos", List.of("ph"))))), "versaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        assertPh(token, ciclo, "AJUSTE_REVISAO", "6.5");
        var solo = etapa.putObject("solo").put("ph", "8"); solo.putObject("personalizacao").put("ativo", true).putArray("campos").add("ph");
        ciclo = salvar(token, ciclo, documento);
        assertPh(token, ciclo, "AJUSTE_REVISAO", "6.5");
        solo.withObject("/personalizacao").put("ativo", false);
        ciclo = salvar(token, ciclo, documento);
        assertPh(token, ciclo, "AJUSTE_REVISAO", "6.5");
        putOk(endpoint, token, Map.of("schemaVersao", 2, "solo", Map.of("ph", "6.5", "personalizacao", Map.of("ativo", false, "campos", List.of("ph"))),
                "versaoEsperada", 7, "chaveIdempotente", UUID.randomUUID()));
        assertPh(token, ciclo, "REGIONAL_CONGELADO", "5.383696842944581");
        var concluido = postOk(caminho(ciclo) + "/conclusao", token, Map.of("versaoEsperada", 5, "revisaoVersaoEsperada", 8, "chaveIdempotente", UUID.randomUUID()));
        assertThat(concluido.path("ciclo").path("estado").asText()).isEqualTo("CONCLUIDO");
        var amonia = resultadoDoMotor(getOk(caminho(ciclo) + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(amonia.path("subexecucoes").get(0).at("/adaptacao/entrada/contexto/phSolo").decimalValue()).isEqualByComparingTo("5.383696842944581");
        assertThat(amonia.path("resultado").path("totalKgNh3Ha").decimalValue()).isEqualByComparingTo("8.910000");
    }

    @Test
    void referenciaAusenteEncaminhaAoContextoEAjusteSelecionadoInvalidoContinuaSalvavel() throws Exception {
        String token = tokenUsuario("ph-ausente54-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, null);
        var ciclo = cicloMineral(token, inventario.path("revisao"));
        ObjectNode contexto = inventario.at("/revisao/contexto").deepCopy();
        ((ObjectNode) contexto.path("fatoresRegionais")).remove("soilPh");
        banco.update("update revisoes set contexto = ? where id = ?", contexto.toString(), UUID.fromString(inventario.at("/revisao/id").asText()));
        var amonia = resultadoDoMotor(getOk(caminho(ciclo) + "/requisitos-calculo", token).path("calculos"), "AMONIA");
        assertThat(amonia.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("PH"); assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
            assertThat(r.at("/destino/secao").asText()).isEqualTo("CONTEXTO");
        });
        var editada = putOk("/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText() + "/personalizacao", token,
                Map.of("schemaVersao", 2, "solo", Map.of("ph", "15", "personalizacao", Map.of("ativo", true, "campos", List.of("ph"))), "versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        assertThat(editada.at("/contexto/solo/ph").asText()).isEqualTo("15");
        amonia = resultadoDoMotor(getOk(caminho(ciclo) + "/requisitos-calculo", token).path("calculos"), "AMONIA");
        assertThat(amonia.path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("PH"); assertThat(r.path("situacao").asText()).isEqualTo("INVALIDO"); });
        assertThat(getOk(caminho(ciclo) + "/resultados", token)).isEmpty();
    }
    private void assertPh(String token, JsonNode ciclo, String origem, String valor) throws Exception {
        var amonia = resultadoDoMotor(getOk(caminho(ciclo) + "/requisitos-calculo", token).path("calculos"), "AMONIA");
        assertThat(amonia.path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("PH"); assertThat(r.at("/origem/tipo").asText()).isEqualTo(origem); assertThat(r.at("/origem/valor").asText()).isEqualTo(valor); });
    }

    @Test
    void migracaoExplicitaPreservaIntencaoFonteEHistoricoSemClienteAntigoApagarSelecao() throws Exception {
        String token = tokenUsuario("ph-migracao54-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, null);
        var ciclo = cicloMineral(token, inventario.path("revisao"));
        ObjectNode legado = ciclo.path("documento").deepCopy();
        legado.put("schemaVersao", 10);
        ((ObjectNode) legado.path("etapas").get(0)).putObject("solo").put("ph", "").put("fonte", "Laudo iniciado");
        ObjectNode etapaNula = legado.path("etapas").get(0).deepCopy(); etapaNula.put("id", UUID.randomUUID().toString());
        etapaNula.path("entradas").forEach(e -> ((ObjectNode) e).put("id", UUID.randomUUID().toString()));
        etapaNula.withObject("/solo").putNull("ph"); ((com.fasterxml.jackson.databind.node.ArrayNode) legado.path("etapas")).add(etapaNula);
        // Fixture de contrato anterior. Todas as observações seguintes usam HTTP.
        banco.update("update documentos_ciclo set documento = ?, schema_versao = 10 where ciclo_id = ? and versao = 2", legado.toString(), UUID.fromString(ciclo.path("id").asText()));
        var contextoAntigo = ((ObjectNode) inventario.path("revisao").path("contexto")).deepCopy();
        contextoAntigo.putObject("solo").put("fonte", "Registro antigo sem ajuste numérico");
        String revisaoId = inventario.path("revisao").path("id").asText();
        banco.update("update revisoes set schema_versao = 1, contexto = ? where id = ?", contextoAntigo.toString(), UUID.fromString(revisaoId));
        assertThat(getOk(caminho(ciclo), token).at("/documento/etapas/0/solo/ph").asText()).isEmpty();
        var comando = Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID());
        var migrado = postOk(caminho(ciclo) + "/migracao", token, comando);
        assertThat(postOk(caminho(ciclo) + "/migracao", token, comando)).isEqualTo(migrado);
        assertThat(migrado.path("documento").path("schemaVersao").asInt()).isEqualTo(11);
        assertThat(migrado.at("/documento/etapas/0/solo/personalizacao/ativo").asBoolean()).isTrue();
        assertThat(migrado.at("/documento/etapas/0/solo/personalizacao/campos").toString()).isEqualTo("[\"ph\"]");
        assertThat(migrado.at("/documento/etapas/0/solo/fonte").asText()).isEqualTo("Laudo iniciado");
        assertThat(migrado.at("/documento/etapas/1/solo/personalizacao/ativo").asBoolean()).isTrue();
        assertThat(postOk(caminho(ciclo) + "/migracao", token, Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()))).isEqualTo(migrado);
        assertThat(putResponse(caminho(ciclo) + "/documento", token, Map.of("documento", legado, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 3,
                "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        var contexto = postOk("/api/trabalho/revisoes/" + revisaoId + "/migracao-personalizacao", token,
                Map.of("versaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        assertThat(contexto.path("schemaVersao").asInt()).isEqualTo(2);
        assertThat(contexto.at("/contexto/solo/personalizacao/ativo").asBoolean()).isFalse();
        assertThat(contexto.at("/contexto/solo/fonte").asText()).isEqualTo("Registro antigo sem ajuste numérico");
        var auditoria = getOk("/api/trabalho/projetos/" + inventario.path("projetoId").asText() + "/auditoria", token).toString();
        assertThat(auditoria).contains("MIGRAR_DOCUMENTO").contains("MIGRAR_PERSONALIZACAO_CONTEXTO").contains("schemaAnterior");
        assertThat(getOk(caminho(ciclo) + "/resultados", token)).isEmpty();
    }
    @Test
    void editarBackupInativoMantemResultadoEMudarPhEfetivoInvalidaConsumidores() throws Exception {
        String token = tokenUsuario("ph-contexto54-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, null);
        var revisao = inventario.path("revisao");
        var ciclo = cicloMineral(token, revisao);
        postOk(caminho(ciclo) + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var historico = getOk(caminho(ciclo) + "/resultados", token);
        String endpoint = "/api/trabalho/revisoes/" + revisao.path("id").asText() + "/personalizacao";
        var comando = Map.of("schemaVersao", 2, "solo", Map.of("ph", "99", "personalizacao", Map.of("ativo", false, "campos", List.of("ph"))),
                "solosTalhoes", List.of(), "versaoEsperada", 4, "chaveIdempotente", UUID.randomUUID());
        var editada = putOk(endpoint, token, comando);
        assertThat(putOk(endpoint, token, comando)).isEqualTo(editada);
        assertThat(editada.path("contexto").path("catalogos")).isEqualTo(revisao.path("contexto").path("catalogos"));
        assertThat(resultadoDoMotor(getOk(caminho(ciclo) + "/requisitos-calculo", token).path("calculos"), "AMONIA").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(putResponse(endpoint, token, Map.of("schemaVersao", 2, "solo", Map.of("ph", "7.1", "personalizacao", Map.of("ativo", true, "campos", List.of("ph"))),
                "versaoEsperada", 4, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        putOk(endpoint, token, Map.of("schemaVersao", 2, "solo", Map.of("ph", "7.1", "personalizacao", Map.of("ativo", true, "campos", List.of("ph"))),
                "versaoEsperada", 5, "chaveIdempotente", UUID.randomUUID()));
        var requisitos = getOk(caminho(ciclo) + "/requisitos-calculo", token).path("calculos");
        assertThat(resultadoDoMotor(requisitos, "AMONIA").path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        assertThat(resultadoDoMotor(requisitos, "NO2").path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        assertThat(getOk(caminho(ciclo) + "/resultados", token)).isEqualTo(historico);
        assertThat(putResponse(endpoint, tokenAdmin(), Map.of("schemaVersao", 2, "solo", Map.of("ph", "6", "personalizacao", Map.of("ativo", true, "campos", List.of("ph"))),
                "versaoEsperada", 6, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(403);
        postOk(caminho(ciclo) + "/recalculos", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 6, "chaveIdempotente", UUID.randomUUID()));
        var atual = getOk(caminho(ciclo) + "/resultados", token);
        assertThat(atual).hasSize(2);
        putOk(endpoint, token, Map.of("schemaVersao", 2, "solo", Map.of("fonte", "Descrição histórica atualizada", "personalizacao", Map.of("ativo", true, "campos", List.of("ph"))),
                "versaoEsperada", 7, "chaveIdempotente", UUID.randomUUID()));
        requisitos = getOk(caminho(ciclo) + "/requisitos-calculo", token).path("calculos");
        assertThat(resultadoDoMotor(requisitos, "AMONIA").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(resultadoDoMotor(requisitos, "NO2").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(getOk(caminho(ciclo) + "/resultados", token)).isEqualTo(atual);
    }
    @Test
    void selecaoLegadaDaEtapaNaoSubstituiOPhDaRevisao() throws Exception {
        String token = tokenUsuario("ph-etapa54-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, Map.of("ph", "7.1"));
        var ciclo = cicloMineral(token, inventario.path("revisao"));
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 11);
        var solo = ((ObjectNode) documento.path("etapas").get(0)).putObject("solo").put("ph", "").put("fonte", "Laudo antigo");
        solo.putObject("personalizacao").put("ativo", false).putArray("campos").add("ph");
        ciclo = salvar(token, ciclo, documento);
        assertThat(getOk(caminho(ciclo), token).path("documento").path("etapas").get(0).path("solo")).isEqualTo(solo);
        var requisitos = getOk(caminho(ciclo) + "/requisitos-calculo", token).toString();
        assertThat(requisitos).contains("AJUSTE_REVISAO").doesNotContain("FONTE_PH");
        solo.withObject("/personalizacao").put("ativo", true);
        ciclo = salvar(token, ciclo, documento);
        requisitos = getOk(caminho(ciclo) + "/requisitos-calculo", token).toString();
        assertThat(requisitos).contains("AJUSTE_REVISAO").doesNotContain("AJUSTE_BLOCO");
        solo.withObject("/personalizacao").putArray("campos");
        ciclo = salvar(token, ciclo, documento);
        assertThat(getOk(caminho(ciclo) + "/requisitos-calculo", token).toString()).contains("AJUSTE_REVISAO");
        assertThat(getOk(caminho(ciclo), token).path("documento").path("etapas").get(0).path("solo").path("fonte").asText()).isEqualTo("Laudo antigo");
    }
    @Test
    void usaPhManualSemCitacaoNaRevisaoDiagnosticoECalculo() throws Exception {
        String token = tokenUsuario("ph54-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, Map.of("ph", "7.1"));
        var revisao = inventario.path("revisao");
        assertThat(revisao.path("schemaVersao").asInt()).isEqualTo(2);
        assertThat(revisao.path("contexto").path("solo").hasNonNull("fonte")).isFalse();
        var ciclo = cicloMineral(token, revisao);
        var requisitos = getOk(caminho(ciclo) + "/requisitos-calculo", token);
        assertThat(requisitos.toString()).doesNotContain("FONTE_PH");
        postOk(caminho(ciclo) + "/conclusao", token, Map.of("versaoEsperada", ciclo.path("versao").asLong(),
                "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var resultado = getOk(caminho(ciclo) + "/resultados", token).get(0).path("snapshots");
        assertThat(resultado).anySatisfy(s -> {
            assertThat(s.path("motor").asText()).isEqualTo("AMONIA");
            assertThat(s.path("adaptacao").path("entrada").path("contexto").path("phSolo").decimalValue()).isEqualByComparingTo("7.1");
            // Oráculo público já estabelecido: Ureia, 100 kg/ha, N 45%, clima quente e pH alto.
            assertThat(s.path("resultado").path("totalKgNh3Ha").decimalValue()).isEqualByComparingTo("9.450000");
        });
    }

    private JsonNode inventario(String token, Object solo) throws Exception {
        return inventario(token, solo, false);
    }
    private JsonNode inventario(String token, Object solo, boolean territorial) throws Exception {
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "pH", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                        "talhoes", territorial ? List.of(Map.of("nome", "Norte", "area", "10")) : List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var comando = new HashMap<String, Object>(Map.of("nome", "Safra", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        if (solo != null) comando.put("solo", solo);
        if (territorial) {
            String talhaoId = fazenda.at("/talhoes/0/id").asText();
            comando.put("modoTerritorial", "COM_TALHOES"); comando.put("talhaoIds", List.of(talhaoId));
            comando.put("solosTalhoes", List.of(Map.of("talhaoId", talhaoId, "solo", Map.of("ph", "7.1", "personalizacao", Map.of("ativo", true, "campos", List.of("ph"))))));
        }
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, comando);
    }
    private JsonNode cicloMineral(String token, JsonNode revisao) throws Exception {
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao.path("id").asText() + "/ciclos", token,
                Map.of("versaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("nome", "Safra").put("culturaCodigo", revisao.path("contexto").path("catalogos").path("culturas").path("dados").get(0).path("codigo").asText());
        documento.put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(Map.of("valor", "2", "unidade", "ha", "escala", 6)));
        documento.set("producao", objectMapper.valueToTree(Map.of("valor", "6", "unidade", "t", "escala", 6)));
        if ("COM_TALHOES".equals(revisao.path("modoTerritorial").asText())) {
            String talhaoId = revisao.at("/contexto/talhoes/0/id").asText();
            documento.putArray("talhaoIds").add(talhaoId);
            documento.putArray("areasTalhoes").add(objectMapper.valueToTree(Map.of("talhaoId", talhaoId, "area", Map.of("valor", "2", "unidade", "ha", "escala", 6))));
        }
        documento.putArray("etapas").add(objectMapper.valueToTree(Map.of("id", UUID.randomUUID(), "tipo", "FERTILIZACAO_BASE", "nome", "Adubação",
                "declaracao", "INFORMADO", "fonte", Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of()), "entradas", List.of(Map.of("id", UUID.randomUUID(),
                        "produto", "Urea", "tipo", "FERTILIZANTE_MINERAL", "declaracao", "INFORMADO", "quantidade", Map.of("valor", "100", "unidade", "kg/ha", "escala", 6), "mineral", Map.of("grupo", "UREA"))))));
        return salvar(token, ciclo, documento);
    }
    private JsonNode salvar(String token, JsonNode ciclo, ObjectNode documento) throws Exception {
        return putOk(caminho(ciclo) + "/documento", token, Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", ciclo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
    }
    private String caminho(JsonNode ciclo) { return "/api/trabalho/ciclos/" + ciclo.path("id").asText(); }
}
