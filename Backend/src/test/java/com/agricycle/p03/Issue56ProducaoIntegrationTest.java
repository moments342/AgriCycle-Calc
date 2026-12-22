package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

/** Seams aprovadas: HTTP real, persistência H2 descartável e resultados observáveis. */
class Issue56ProducaoIntegrationTest extends IntegrationTestSupport {
    record Caso(String token, JsonNode ciclo, String revisaoId) { String caminho() { return "/api/trabalho/ciclos/" + ciclo.path("id").asText(); } }

    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate banco;

    @ParameterizedTest
    @ValueSource(strings = { "PASTEJO", "SOLOS_ORGANICOS", "SOLOS_ORGANICOS_INVALIDOS", "OPERACOES", "RESIDUOS" })
    void dadosCongeladosNaoBloqueiamNemAlteramNenhumCalculoOuSuaAtualidade(String grupo) throws Exception {
        var caso = preparar("maize");
        var documento = completo(caso);
        boolean pastejo = grupo.equals("PASTEJO"), operacoes = grupo.equals("OPERACOES"), residuos = grupo.equals("RESIDUOS");
        boolean agricola = operacoes || residuos;
        var alvo = agricola ? documento : (ObjectNode) documento.path("contextoAmbiental");
        var campos = operacoes ? List.of("operacoes") : residuos ? List.of("residuosSolidos")
                : pastejo ? List.of("nitrogenioPastejoCppKgN", "nitrogenioPastejoSoKgN") : List.of("areaSoloOrganicoHa", "tipoSoloOrganico");
        alvo.remove(campos);
        if (!agricola) ((ObjectNode) alvo.path("origens")).remove(campos);
        var salvo = salvar(caso, documento);
        concluir(caso, salvo);
        var previaAntes = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var snapshots = historico.get(0).path("snapshots");
        assertThat(motor(snapshots, "NITRATE_LEACHING").at("/resultado/nitrogenioPastejoKgNHa").decimalValue()).isZero();
        assertThat(motor(snapshots, "N2O_AR").at("/resultado/n2oNPastejoKg").decimalValue()).isZero();
        assertThat(motor(snapshots, "N2O_AR").at("/resultado/n2oNSolosOrganicosKg").decimalValue()).isZero();
        var atual = getOk(caso.caminho(), caso.token());
        postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        if (operacoes) {
            var bloco = alvo.putObject("operacoes").put("modo", "RESUMIDO").put("modoAlocacao", "SIMPLES");
            bloco.putArray("operacoes");
            var resumo = bloco.putObject("resumo").put("id", UUID.randomUUID().toString()).put("fracaoBiodiesel", "legado inválido");
            resumo.set("consumo", objectMapper.valueToTree(medida("999999999999", "unidade antiga")));
        } else if (residuos) {
            var legado = alvo.putArray("residuosSolidos").addObject().put("id", UUID.randomUUID().toString())
                    .put("tipoResiduo", "Registro preservado").put("natureza", "APLICADO_AO_SOLO").put("versaoReferencia", "antiga").putNull("destino").put("observacao", "");
            legado.set("quantidade", objectMapper.valueToTree(medida("999999999999", "unidade antiga")));
        } else {
            if (pastejo) {
                alvo.set(campos.get(0), objectMapper.valueToTree(medida("999999999999", "kg N")));
                alvo.set(campos.get(1), objectMapper.valueToTree(medida("legado inválido", "unidade antiga")));
            } else {
                boolean invalido = grupo.endsWith("INVALIDOS");
                alvo.set(campos.get(0), objectMapper.valueToTree(medida(invalido ? "legado inválido" : "999999999999", invalido ? "unidade antiga" : "ha")));
                alvo.put(campos.get(1), invalido ? "tipo antigo inválido" : "GRASSLAND");
            }
            alvo.withObject("/origens").putNull(campos.get(0)).put(campos.get(1), "Registro preservado");
        }
        if (operacoes) {
            var versao = getOk(caso.caminho(), caso.token()).path("versao").asLong();
            assertThat(putResponse(caso.caminho() + "/documento", caso.token(), Map.of("documento", documento,
                    "versaoEsperada", versao, "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()))
                    .getStatusCode().value()).isEqualTo(400);
            inserirLegado(caso, documento);
        }
        salvo = salvar(caso, documento);
        for (String campo : campos) assertThat((agricola ? salvo.path("documento") : salvo.at("/documento/contextoAmbiental")).path(campo)).isEqualTo(alvo.path(campo));
        var consulta = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        var calculos = consulta.path("calculos");
        assertThat(consulta.path("declaracoes")).isEmpty();
        assertThat(calculos).noneMatch(c -> c.path("motor").asText().equals("OPERACOES_AGRICOLAS"));
        for (var snapshot : snapshots) {
            var calculo = motor(calculos, snapshot.path("motor").asText());
            assertThat(calculo.path("situacaoResultado").asText()).as(snapshot.path("motor").asText()).isEqualTo("ATUAL");
        }
        for (var calculo : calculos) assertThat(calculo.path("requisitos")).noneMatch(r -> campos.contains(r.at("/destino/campo").asText()));
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
        var independente = preparar("maize");
        var documentoIndependente = completo(independente);
        var alvoIndependente = agricola ? documentoIndependente : (ObjectNode) documentoIndependente.path("contextoAmbiental");
        for (String campo : campos) alvoIndependente.set(campo, alvo.path(campo).deepCopy());
        if (operacoes) inserirLegado(independente, documentoIndependente);
        concluir(independente, salvar(independente, documentoIndependente));
        var loteIndependente = getOk(independente.caminho() + "/resultados", independente.token()).get(0);
        assertThat(loteIndependente.path("declaracoesAmbientais")).isEmpty();
        assertThat(loteIndependente.path("avaliacoes")).noneMatch(a -> a.path("motor").asText().equals("OPERACOES_AGRICOLAS"));
        var resultadosIndependentes = loteIndependente.path("snapshots");
        for (var snapshot : snapshots) assertThat(motor(resultadosIndependentes, snapshot.path("motor").asText()).path("resultado"))
                .as(snapshot.path("motor").asText()).isEqualTo(snapshot.path("resultado"));
        concluir(caso, salvo);
        var novos = getOk(caso.caminho() + "/resultados", caso.token());
        JsonNode novo = null, anterior = null;
        for (var lote : novos) {
            if (lote.path("id").equals(historico.get(0).path("id"))) anterior = lote;
            else novo = lote;
        }
        assertThat(novo).isNotNull();
        assertThat(novo.path("snapshots")).isEmpty();
        assertThat(anterior).isEqualTo(historico.get(0));
        var previaDepois = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        assertThat(previaDepois.path("subtotalValidado")).isEqualTo(previaAntes.path("subtotalValidado"));
        assertThat(previaDepois.path("declaracoesSemProjecao")).isEmpty();
        assertThat(previaDepois.path("contribuicoes")).noneMatch(c -> c.path("motor").asText().equals("OPERACOES_AGRICOLAS") || c.path("tipo").asText().equals("RESIDUO_SOLIDO"));
    }

    @Test
    void compatibilidadeDeSnapshotSemAssinaturaIgnoraFamiliasCongeladas() throws Exception {
        var caso = preparar("maize");
        concluir(caso, salvar(caso, completo(caso)));
        var previaAntes = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        ObjectNode avaliacao = motor(lote.path("avaliacoes"), "AMONIA").deepCopy();
        avaliacao.remove("assinatura");
        ObjectNode snapshot = motor(lote.path("snapshots"), "AMONIA").deepCopy();
        var documentoHistorico = (ObjectNode) snapshot.path("documento");
        documentoHistorico.putObject("operacoes").put("combustivelLegado", "100");
        documentoHistorico.putArray("residuosSolidos").addObject().put("registroLegado", "preservado");
        ((ObjectNode) documentoHistorico.path("etapas").get(0)).putObject("solo").put("ph", "99").put("fonte", "Ajuste antigo da etapa");
        banco.update("update avaliacoes_aplicabilidade set dados = ? where lote_id = ? and motor = 'AMONIA'", avaliacao.toString(), UUID.fromString(lote.path("id").asText()));
        banco.update("update snapshots_motor set dados = ? where id = ?", snapshot.toString(), UUID.fromString(snapshot.path("id").asText()));
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var depois = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        assertThat(motor(depois.path("motores"), "AMONIA").path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(depois.path("contribuicoes")).isEqualTo(previaAntes.path("contribuicoes"));
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
    }

    @Test
    void lotesHistoricosDeOperacoesEResiduosNaoEntramNaPreviaAtualNemSaoReescritos() throws Exception {
        var caso = preparar("maize");
        concluir(caso, salvar(caso, completo(caso)));
        var previaAntes = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        UUID loteId = UUID.fromString(lote.path("id").asText()), snapshotId = UUID.randomUUID(), contribuicaoId = UUID.randomUUID();
        ObjectNode snapshot = lote.path("snapshots").get(0).deepCopy();
        snapshot.put("id", snapshotId.toString()).put("motor", "OPERACOES_AGRICOLAS");
        ObjectNode avaliacao = lote.path("avaliacoes").get(0).deepCopy();
        avaliacao.put("motor", "OPERACOES_AGRICOLAS").put("situacao", "ATUAL").put("snapshotId", snapshotId.toString());
        ObjectNode contribuicao = previaAntes.path("contribuicoes").get(0).deepCopy();
        contribuicao.put("id", contribuicaoId.toString()).put("motor", "OPERACOES_AGRICOLAS").put("snapshotId", snapshotId.toString());
        banco.update("insert into snapshots_motor (id, lote_id, motor, dados) values (?, ?, ?, ?)", snapshotId, loteId, "OPERACOES_AGRICOLAS", snapshot.toString());
        banco.update("insert into avaliacoes_aplicabilidade (lote_id, motor, dados) values (?, ?, ?)", loteId, "OPERACOES_AGRICOLAS", avaliacao.toString());
        banco.update("insert into contribuicoes_resultado (id, snapshot_id, dados) values (?, ?, ?)", contribuicaoId, snapshotId, contribuicao.toString());
        ObjectNode loteAntigo = lote.deepCopy();
        var residuo = contribuicao.deepCopy().put("tipo", "RESIDUO_SOLIDO");
        residuo.remove(List.of("motor", "snapshotId"));
        loteAntigo.putArray("declaracoesAmbientais").addObject().set("contribuicao", residuo);
        banco.update("update lotes_calculo set dados = ? where id = ?", loteAntigo.toString(), loteId);
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var previaDepois = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        assertThat(previaDepois.path("contribuicoes")).isEqualTo(previaAntes.path("contribuicoes"));
        assertThat(previaDepois.path("subtotalValidado")).isEqualTo(previaAntes.path("subtotalValidado"));
        assertThat(previaDepois.path("motores")).noneMatch(m -> m.path("motor").asText().equals("OPERACOES_AGRICOLAS"));
        assertThat(previaDepois.path("declaracoesSemProjecao")).isEmpty();
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
    }

    @Test
    void endpointsAvulsosCongeladosRejeitamNovosDadosSemAlterarResultadoExistente() throws Exception {
        var caso = preparar("maize");
        var cultura = primeiraCultura(caso.token()).path("id").asText();
        var fazenda = criarFazenda(caso.token(), "Legado", java.math.BigDecimal.TEN, java.math.BigDecimal.TEN, java.math.BigDecimal.TEN);
        var talhao = criarTalhao(caso.token(), fazenda.path("id").asText(), "Campo", java.math.BigDecimal.TEN, cultura);
        var cadastro = criarCadastro(caso.token(), talhao.path("id").asText(), java.time.LocalDate.of(2026, 10, 20));
        String path = "/api/emissoes/cadastros/" + cadastro.path("id").asText();
        var antes = postOk(path + "/calcular-amonia", caso.token(), entradaAmoniaSomenteVinhaca(java.math.BigDecimal.TEN));
        var operacoes = Map.of("combustivelTotalLHa", "100", "fracaoBiodiesel", "0.2");
        var residuos = Map.of("tipoResiduo", "Embalagem", "quantidadeKgHa", "10", "tratamentoOuDestino", "Solo");
        assertThat(putResponse(path + "/entrada-operacoes-agricolas", caso.token(), operacoes).getStatusCode().value()).isEqualTo(422);
        assertThat(postResponse(path + "/calcular-operacoes-agricolas", caso.token(), operacoes).getStatusCode().value()).isEqualTo(422);
        assertThat(putResponse(path + "/entrada-residuos-solidos", caso.token(), residuos).getStatusCode().value()).isEqualTo(422);
        for (String tipo : List.of("OPERACOES_AGRICOLAS", "RESIDUOS_SOLIDOS"))
            assertThat(putResponse(path + "/entradas/" + tipo, caso.token(), tipo.equals("RESIDUOS_SOLIDOS") ? residuos : operacoes).getStatusCode().value()).isEqualTo(422);
        assertThat(getOk(path, caso.token())).isEqualTo(antes);
    }

    @ParameterizedTest
    @ValueSource(strings = { "AUSENTE", "NULO", "VAZIO" })
    void massaFrescaAutomaticaEmTodosOsConsumidoresSemConfirmacao(String estado) throws Exception {
        var caso = preparar("maize");
        var documento = completo(caso);
        var ambiente = (ObjectNode) documento.path("contextoAmbiental");
        switch (estado) {
            case "AUSENTE" -> ambiente.remove("baseProducao");
            case "NULO" -> ambiente.putNull("baseProducao");
            default -> ambiente.put("baseProducao", "");
        }
        var salvo = salvar(caso, documento);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "METAIS_PESADOS")) {
            assertThat(motor(calculos, codigo).path("requisitos")).as(codigo).anySatisfy(r -> {
                assertThat(r.path("codigo").asText()).startsWith("BASE_PRODUCAO");
                assertThat(r.path("situacao").asText()).isEqualTo("DISPONIVEL");
                assertThat(r.at("/origem/tipo").asText()).isEqualTo("REGRA_SISTEMA");
                assertThat(r.at("/origem/valor").asText()).isEqualTo("MASSA_FRESCA");
            });
        }
        concluir(caso, salvo);
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "N2O_AR", "METAIS_PESADOS")) {
            assertThat(motor(lote.path("snapshots"), codigo).hasNonNull("resultado")).as(codigo).isTrue();
        }
        assertThat(motor(lote.path("snapshots"), "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("9091.500000");
    }

    @Test
    void retirarMarcacaoLegadaNaoInvalidaResultadosNemReescreveHistorico() throws Exception {
        var caso = preparar("maize");
        var documento = completo(caso);
        var salvo = salvar(caso, documento);
        concluir(caso, salvo);
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var atual = getOk(caso.caminho(), caso.token());
        postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        ((ObjectNode) documento.path("contextoAmbiental")).remove("baseProducao");
        salvar(caso, documento);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "N2O_AR", "METAIS_PESADOS")) {
            assertThat(motor(calculos, codigo).path("situacaoResultado").asText()).as(codigo).isEqualTo("ATUAL");
        }
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
    }

    @Test
    void modoAutomaticoIgnoraFracoesGuardadasSemApagarMetadados() throws Exception {
        var caso = preparar("maize");
        ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("50", "%")));
        a.putObject("origens").put("fracaoMateriaSecaManual", "Laudo histórico");
        a.withObject("/personalizacaoProducao").putArray("campos").add("fracaoMateriaSecaManual").add("fracaoCarbonoMateriaSeca");
        documento.putObject("contextoCarbono").set("fracaoCarbonoMateriaSeca", objectMapper.valueToTree(medida("0.4", "fracao")));
        var salvo = salvar(caso, documento);
        var consulta = motor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "CARBON_UPTAKE");
        assertThat(consulta.path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("MATERIA_SECA_EFETIVA"); assertThat(r.at("/origem/valor").asText()).isEqualTo("0.87"); });
        assertThat(salvo.at("/documento/contextoAmbiental/fracaoMateriaSecaManual/valor").asText()).isEqualTo("50");
        assertThat(salvo.at("/documento/contextoAmbiental/origens/fracaoMateriaSecaManual").asText()).isEqualTo("Laudo histórico");
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", salvo.path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        assertThat(motor(lote.path("snapshots"), "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("9091.500000");
    }
    private void inserirLegado(Caso caso, ObjectNode documento) {
        var id = UUID.fromString(caso.ciclo().path("id").asText());
        assertThat(banco.update("""
                update documentos_ciclo set documento = ? where ciclo_id = ?
                and versao = (select documento_versao from ciclos where id = ?)
                """, documento.toString(), id, id)).isEqualTo(1);
    }

    private JsonNode salvar(Caso caso, ObjectNode documento) throws Exception {
        var atual = getOk(caso.caminho(), caso.token());
        return putOk(caso.caminho() + "/documento", caso.token(), Map.of("documento", documento, "versaoEsperada", atual.path("versao").asLong(), "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
    }

    @Test
    void ajusteSelecionadoVazioPermanecePendenteNosTresConsumidores() throws Exception {
        var caso = preparar("maize");
        ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        a.withObject("/personalizacaoProducao").put("ativo", true).putArray("campos").add("fracaoMateriaSecaManual");
        salvar(caso, documento);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "METAIS_PESADOS")) {
            assertThat(motor(calculos, codigo).path("requisitos")).as(codigo).anySatisfy(r -> {
                assertThat(r.at("/destino/campo").asText()).contains("fracaoMateriaSecaManual");
                assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
                assertThat(r.at("/origem/tipo").asText()).isEqualTo("AJUSTE_CICLO");
            });
        }
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @Test
    void migracaoExplicitaMesmoNoSchema11PreservaIncompletosPhEIdempotencia() throws Exception {
        var caso = preparar("maize", false);
        ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        a.putObject("origens").put("fracaoMateriaSecaManual", "Laudo anterior incompleto");
        documento.putObject("contextoCarbono").set("fracaoCarbonoMateriaSeca", objectMapper.valueToTree(medida("0", "fracao")));
        var solo = ((ObjectNode) documento.path("etapas").get(0)).putObject("solo").put("ph", "7.1");
        solo.putObject("personalizacao").put("ativo", false).putArray("campos").add("ph");
        var salvo = salvar(caso, documento);
        var comando = Map.of("versaoEsperada", salvo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID());
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), comando);
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/ativo").asBoolean()).isTrue();
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/campos").toString()).isEqualTo("[\"fracaoMateriaSecaManual\",\"fracaoCarbonoMateriaSeca\"]");
        assertThat(migrado.at("/documento/contextoAmbiental/fracaoMateriaSecaManual")).isEqualTo(a.path("fracaoMateriaSecaManual"));
        assertThat(migrado.at("/documento/contextoAmbiental/origens/fracaoMateriaSecaManual").asText()).isEqualTo("Laudo anterior incompleto");
        assertThat(migrado.at("/documento/etapas/0/solo/personalizacao/ativo").asBoolean()).isFalse();
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), comando)).isEqualTo(migrado);
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", migrado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()))).isEqualTo(migrado);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @Test
    void backupInativoNaoDesatualizaECarbonoAtivoAfetaSomenteRemocao() throws Exception {
        var caso = preparar("maize");
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        a.withObject("/personalizacaoProducao").putArray("campos").add("fracaoMateriaSecaManual").add("fracaoCarbonoMateriaSeca");
        documento.putObject("contextoCarbono").set("fracaoCarbonoMateriaSeca", objectMapper.valueToTree(medida("0.4", "fracao")));
        salvar(caso, documento);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        assertThat(motor(calculos, "CARBON_UPTAKE").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(motor(calculos, "AMONIA").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        a.withObject("/personalizacaoProducao").put("ativo", true).putArray("campos").add("fracaoCarbonoMateriaSeca");
        salvar(caso, documento);
        calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        assertThat(motor(calculos, "CARBON_UPTAKE").path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        assertThat(motor(calculos, "AMONIA").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
        assertThat(getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token()).path("contribuicoes")).noneMatch(c -> "CARBON_UPTAKE".equals(c.path("motor").asText()));
    }

    @Test
    void clienteSchema11AnteriorNaoApagaControlePersistido() throws Exception {
        var caso = preparar("maize");
        ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        ((ObjectNode) documento.path("contextoAmbiental")).remove("personalizacaoProducao");
        var comando = Map.of("documento", documento, "versaoEsperada", 2, "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID());
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), comando).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caso.caminho(), caso.token())).isEqualTo(caso.ciclo());
    }

    @Test
    void migracaoDeCampoRestantePreservaModoExplicitamenteDesativado() throws Exception {
        var caso = preparar("maize"); ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        var modo = a.withObject("/personalizacaoProducao"); modo.putArray("campos").add("fracaoMateriaSecaManual"); modo.putArray("camposConvertidos").add("fracaoMateriaSecaManual");
        documento.putObject("contextoCarbono").set("fracaoCarbonoMateriaSeca", objectMapper.valueToTree(medida("0.4", "fracao")));
        var salvo = salvar(caso, documento);
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", salvo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/ativo").asBoolean()).isFalse();
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/camposConvertidos").toString()).isEqualTo("[\"fracaoMateriaSecaManual\",\"fracaoCarbonoMateriaSeca\"]");
        assertThat(migrado.at("/documento/contextoAmbiental/fracaoMateriaSecaManual/valor").asText()).isEmpty();
        assertThat(motor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "CARBON_UPTAKE").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
    }

    @Test
    void culturaSemReferenciaIgnoraBackupInativoEUsaSomenteDadoNecessarioExplicito() throws Exception {
        var caso = preparar("cana-de-acucar");
        ObjectNode documento = caso.ciclo().path("documento").deepCopy();
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("0.3", "fracao")));
        a.withObject("/personalizacaoProducao").putArray("campos").add("fracaoMateriaSecaManual");
        salvar(caso, documento);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "METAIS_PESADOS")) assertThat(motor(calculos, codigo).path("requisitos")).as(codigo).anySatisfy(r -> {
            assertThat(r.at("/destino/campo").asText()).contains("fracaoMateriaSecaNecessaria");
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
        });
        a.set("fracaoMateriaSecaNecessaria", objectMapper.valueToTree(medida("0", "fracao")));
        salvar(caso, documento);
        calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "METAIS_PESADOS")) assertThat(motor(calculos, codigo).path("requisitos")).as(codigo).anySatisfy(r -> {
            assertThat(r.at("/destino/campo").asText()).contains("fracaoMateriaSecaNecessaria");
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
        });
        a.set("fracaoMateriaSecaNecessaria", objectMapper.valueToTree(medida("20", "%")));
        var salvo = salvar(caso, documento);
        calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "METAIS_PESADOS")) assertThat(motor(calculos, codigo).path("requisitos")).as(codigo).anySatisfy(r -> {
            assertThat(r.at("/destino/campo").asText()).contains("fracaoMateriaSecaNecessaria");
            assertThat(r.at("/origem/valor").asText()).isEqualTo("0.20");
            assertThat(r.at("/origem/tipo").asText()).isEqualTo("DADO_NECESSARIO");
        });
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", salvo.path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        assertThat(motor(lote.path("snapshots"), "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("2090.000000");
        assertThat(getOk(caso.caminho(), caso.token()).at("/documento/contextoAmbiental/fracaoMateriaSecaManual/valor").asText()).isEqualTo("0.3");
    }

    @Test
    void producaoFrescaSemCitacaoUsaCatalogoCongeladoSemExecutarNaConsulta() throws Exception {
        var caso = preparar("maize");
        var requisitos = motor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "CARBON_UPTAKE");
        assertThat(requisitos.path("requisitos")).noneMatch(r -> r.path("codigo").asText().startsWith("FONTE_"));
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        var concluido = postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", caso.ciclo().path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        assertThat(motor(lote.path("snapshots"), "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("9091.500000");
        assertThat(concluido.at("/ciclo/estado").asText()).isEqualTo("CONCLUIDO");
    }
    @Test
    void fracaoCompartilhadaInvalidaSomenteConsumidoresERecalculaNumerosConhecidos() throws Exception {
        var caso = preparar("maize"); var documento = completo(caso);
        var salvo = salvar(caso, documento); concluir(caso, salvo);
        var original = getOk(caso.caminho() + "/resultados", caso.token());
        postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", salvo.path("versao").asLong() + 1, "chaveIdempotente", UUID.randomUUID()));
        var a = (ObjectNode) documento.path("contextoAmbiental");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("50", "%")));
        a.withObject("/personalizacaoProducao").putArray("campos").add("fracaoMateriaSecaManual");
        salvar(caso, documento);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "N2O_AR", "METAIS_PESADOS")) assertThat(motor(calculos, codigo).path("situacaoResultado").asText()).as(codigo).isEqualTo("ATUAL");
        a.withObject("/personalizacaoProducao").put("ativo", true);
        salvo = salvar(caso, documento);
        calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String codigo : List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "N2O_AR", "METAIS_PESADOS")) assertThat(motor(calculos, codigo).path("situacaoResultado").asText()).as(codigo).isEqualTo("DESATUALIZADO");
        for (String codigo : List.of("AMONIA", "NO2", "FOSFORO_AGUA", "CO2_FOSSIL", "LUC_BRLUC")) assertThat(motor(calculos, codigo).path("situacaoResultado").asText()).as(codigo).isEqualTo("ATUAL");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(original);
        concluir(caso, salvo);
        var lotes = getOk(caso.caminho() + "/resultados", caso.token());
        assertThat(lotes).hasSize(2);
        var ultimo = lotes.get(1).path("snapshots");
        assertThat(motor(ultimo, "CARBON_UPTAKE").at("/resultado/co2CapturadoKgTalhao").decimalValue()).isEqualByComparingTo("5225.000000");
        assertThat(motor(ultimo, "NITRATE_LEACHING").at("/adaptacao/entrada/fracaoMateriaSecaManual").decimalValue()).isEqualByComparingTo("0.5");
        assertThat(motor(ultimo, "METAIS_PESADOS").at("/resultado/rendimentoMateriaSecaKgHaAno").decimalValue()).isEqualByComparingTo("1500");
        assertThat(motor(ultimo, "METAIS_PESADOS").at("/resultado/retiradaColheitaMgHaAno/cd").decimalValue()).isEqualByComparingTo("150");
    }
    @Test
    void copiaCorretivaPreservaModosBackupsCatalogoEOficialSemCopiarResultados() throws Exception {
        var caso = preparar("maize"); var documento = completo(caso);
        var a = (ObjectNode) documento.path("contextoAmbiental");
        var nitrogenio = a.putObject("personalizacaoNitrogenio").put("ativo", false); nitrogenio.putArray("campos"); nitrogenio.putArray("camposConvertidos").add("fracaoAreaRenovadaAnualmente");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        a.withObject("/origens").put("fracaoMateriaSecaManual", "Laudo incompleto preservado");
        a.withObject("/personalizacaoProducao").putArray("campos").add("fracaoMateriaSecaManual");
        a.withObject("/personalizacaoProducao").putArray("camposConvertidos").add("fracaoMateriaSecaManual").add("fracaoCarbonoMateriaSeca");
        var salvo = salvar(caso, documento); concluir(caso, salvo);
        String revisaoPath = "/api/trabalho/revisoes/" + caso.revisaoId();
        var pronta = getOk(revisaoPath + "/prontidao", caso.token());
        assertThat(pronta.path("bloqueios")).as(pronta.toPrettyString()).isEmpty();
        var oficial = postOk(revisaoPath + "/finalizacao", caso.token(), Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(), "versoesCiclos", pronta.path("versoesCiclos"), "chaveIdempotente", UUID.randomUUID()));
        var revisao = getOk(revisaoPath, caso.token());
        String inventarioPath = "/api/trabalho/inventarios/" + revisao.path("inventarioId").asText();
        var inventario = getOk(inventarioPath, caso.token());
        var copia = postOk(inventarioPath + "/revisoes", caso.token(), Map.of("origemRevisaoId", caso.revisaoId(), "versaoEsperada", inventario.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var copiado = getOk("/api/trabalho/revisoes/" + copia.at("/revisao/id").asText() + "/ciclos", caso.token()).path("ciclos").get(0);
        var documentoCopiado = (ObjectNode) copiado.path("documento").deepCopy();
        assertThat(documentoCopiado.at("/erosao/consolidada/personalizacao/ativo").asBoolean()).isTrue();
        assertThat(documentoCopiado.at("/erosao/consolidada/personalizacao/campos").toString()).isEqualTo("[\"soloErodidoMedidoKgHaAno\"]");
        assertThat(documentoCopiado.at("/erosao/consolidada/personalizacao/camposConvertidos")).extracting(JsonNode::asText)
                .containsExactly("soloErodidoMedidoKgHaAno", "kErodibilidade", "lsDeclividade", "c1FatorCultura", "c2FatorPreparoSolo", "fatorPraticaConservacionista", "rErosividade", "teorFosforoTopsoilKgPKgSolo", "fatorEnriquecimentoFosforo", "fracaoSoloErodidoChegaRio", "fatorAcumulacaoMetais", "fatorErosaoMetais");
        ((ObjectNode) documentoCopiado.at("/erosao/consolidada")).remove("personalizacao");
        assertThat(documentoCopiado.at("/erosao/consolidada/dadosNecessarios").isObject()).isTrue();
        assertThat(documentoCopiado.at("/erosao/consolidada/dadosNecessarios")).isEmpty();
        ((ObjectNode) documentoCopiado.at("/erosao/consolidada")).remove("dadosNecessarios");
        assertThat(documentoCopiado).isEqualTo(salvo.path("documento"));
        assertThat(copiado.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(copia.at("/revisao/contexto/catalogos")).isEqualTo(revisao.at("/contexto/catalogos"));
        assertThat(getOk("/api/trabalho/ciclos/" + copiado.path("id").asText() + "/resultados", caso.token())).isEmpty();
        assertThat(getOk(revisaoPath + "/resultado-finalizado", caso.token())).isEqualTo(oficial);
        assertThat(postResponse(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", salvo.path("versao").asLong() + 1, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
    }
    private void concluir(Caso caso, JsonNode ciclo) throws Exception {
        var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        postOk(caso.caminho() + "/conclusao", caso.token(), Map.of("versaoEsperada", ciclo.path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
    }
    /** Fixture agrícola já exercitada por Issue37, com citação preservada somente nas outras famílias. */
    private ObjectNode completo(Caso caso) {
        ObjectNode doc = caso.ciclo().path("documento").deepCopy(); var a = (ObjectNode) doc.path("contextoAmbiental");
        a.put("tipoSoloOrganico", "SELECT"); var origens = a.putObject("origens").put("tipoSoloOrganico", "Fixture agrícola");
        for (String[] dado : List.of(new String[]{"irrigacaoMmAno", "0", "mm/ano"}, new String[]{"profundidadeRaizM", "1", "m"}, new String[]{"nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha"}, new String[]{"nitrogenioPastejoCppKgN", "0", "kg N"}, new String[]{"nitrogenioPastejoSoKgN", "0", "kg N"}, new String[]{"fracaoResiduosRemovida", "0", "fracao"}, new String[]{"fracaoAreaRenovadaAnualmente", "1", "fracao"}, new String[]{"perdaCarbonoSoloTC", "0", "t C"}, new String[]{"relacaoCnMateriaOrganicaSolo", "15", "C/N"}, new String[]{"areaSoloOrganicoHa", "0", "ha"})) {
            a.set(dado[0], objectMapper.valueToTree(medida(dado[1], dado[2]))); origens.put(dado[0], "Fixture agrícola independente Issue37");
        }
        var queima = doc.putObject("queima").put("modo", "CONSOLIDADA"); queima.putArray("recortes"); queima.putObject("consolidada").put("id", UUID.randomUUID().toString()).put("declaracao", "NAO_OCORREU").put("fonte", "Fixture agrícola");
        doc.putObject("contextoCarbono").putObject("lucBrluc").set("taxa", objectMapper.valueToTree(medida("0", "tCO2/ha/ano")));
        var erosao = doc.putObject("erosao").put("modo", "CONSOLIDADA"); erosao.putArray("recortes"); var e = erosao.putObject("consolidada"); e.set("soloErodidoMedidoKgHaAno", objectMapper.valueToTree(medida("1000", "kg solo/ha/ano"))); e.putObject("origens").put("soloErodidoMedidoKgHaAno", "Fixture anual independente Issue37");
        var metais = doc.putObject("metais").put("anoReferencia", "2026").put("baseAnualConfirmada", true).put("fontePeriodo", "Fixture anual independente Issue37"); metais.set("teoresColheita", teores("mg/kg MS", "0.1"));
        ((ObjectNode) doc.at("/etapas/0/entradas/0")).set("quantidade", objectMapper.valueToTree(medida("1000", "kg/ha")));
        ((ObjectNode) doc.at("/etapas/0/entradas/0")).putObject("metais").set("teores", teores("mg/kg produto", "1"));
        return doc;
    }
    private JsonNode teores(String unidade, String valor) { return objectMapper.valueToTree(Map.of("unidade", unidade, "fonte", "Fixture independente Issue30", "valores", Map.of("cd", valor, "cu", valor, "pb", valor, "cr", valor, "hg", valor, "as", valor))); }
    private JsonNode motor(JsonNode itens, String codigo) { for (var item : itens) if (codigo.equals(item.path("motor").asText())) return item; throw new AssertionError(codigo + " ausente: " + itens); }
    private Caso preparar(String cultura) throws Exception { return preparar(cultura, true); }
    private Caso preparar(String cultura, boolean controle) throws Exception {
        String token = tokenUsuario("producao56-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Produção", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of("nome", "Produção", "areaTotal", "10", "areaProdutiva", "10", "talhoes", List.of(), "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of("nome", "Safra produção", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 11).put("nome", "Ciclo produção").put("culturaCodigo", cultura).put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("2", "ha"))); documento.set("producao", objectMapper.valueToTree(medida("6", "t")));
        documento.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA").putObject("personalizacaoProducao").put("ativo", false).putArray("campos");
        if (!controle) ((ObjectNode) documento.path("contextoAmbiental")).remove("personalizacaoProducao");
        var etapa = documento.putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Ureia").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        var entrada = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        entrada.set("quantidade", objectMapper.valueToTree(medida("100", "kg/ha"))); entrada.putObject("mineral").put("grupo", "UREA");
        ciclo = putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token, Map.of("documento", documento, "versaoEsperada", 1, "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
        return new Caso(token, ciclo, revisao);
    }
    private Map<String, Object> medida(String valor, String unidade) { return Map.of("valor", valor, "unidade", unidade, "escala", 6); }
}
