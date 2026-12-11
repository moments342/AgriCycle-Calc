package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

class ConclusaoCicloIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate banco;

    @Test
    void previaMantemCicloEmRascunhoVisivelComoPendenteSemSnapshot() throws Exception {
        String token = tokenUsuario("conclusao-previa-pendente@agricycle.local");
        JsonNode inventario = inventario(token, "Revisão com rascunho");
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        var previa = getOk("/api/trabalho/revisoes/" + revisao + "/previa", token);
        assertThat(previa.path("resumoCiclos")).hasSize(1);
        var resumo = previa.path("resumoCiclos").get(0);
        assertThat(resumo.path("id")).isEqualTo(ciclo.path("id"));
        assertThat(resumo.path("estado").asText()).isEqualTo("RASCUNHO");
        var motor = resultadoDoMotor(previa.path("motores"), "AMONIA");
        assertThat(motor.path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(motor.path("motivo").asText()).contains("rascunho");
        assertThat(motor.path("orientacao").asText()).contains("Conclua");
        assertThat(motor.hasNonNull("snapshotAtual")).isFalse();
        assertThat(previa.path("contribuicoes")).isEmpty();
        assertThat(previa.path("bloqueiosPublicacao")).anySatisfy(b -> assertThat(b.asText()).isEqualTo("CICLOS_EM_RASCUNHO"));
    }

    @org.junit.jupiter.params.ParameterizedTest(name = "{0}")
    @org.junit.jupiter.params.provider.MethodSource("unidadesAgricolas")
    void preservaRegressaoNumericaDaUnidadeAgricola(String caso, String tipo, String quantidade, String unidade, String detalhe,
                                                  Map<String, String> campos, String esperado) throws Exception {
        String token = tokenUsuario("conclusao-unidade-" + caso + "@agricycle.local");
        JsonNode inventario = inventario(token, caso);
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = documento(ciclo, inventario);
        var item = entrada("FERTILIZANTE_MINERAL".equals(tipo) ? "Urea" : caso, tipo, quantidade, unidade, detalhe, campos);
        adicionarEtapa(documento, item);
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, conclusao(2, 3));
        var previa = getOk("/api/trabalho/revisoes/" + revisao + "/previa", token);
        var snapshot = resultadoDoMotor(previa.path("motores"), "AMONIA").path("snapshotAtual");
        assertThat(snapshot.path("resultado").path("totalKgNh3Ha").decimalValue()).isEqualByComparingTo(esperado);
        assertThat(snapshot.path("documento").path("etapas").get(0).path("entradas").get(0)).isEqualTo(item);
        assertThat(previa.path("contribuicoes")).filteredOn(c -> "AMONIA".equals(c.path("motor").asText())).hasSize(1);
        assertThat(previa.path("bloqueiosPublicacao")).noneSatisfy(b -> assertThat(b.asText()).isEqualTo("SEM_CONTRIBUICOES_NUMERICAS"));
    }

    static java.util.stream.Stream<org.junit.jupiter.params.provider.Arguments> unidadesAgricolas() {
        var solido = Map.of("grupoAnimal", "CATTLE", "tipo", "STAPLE_MANURE", "fatorSazonalPercentual", "100", "densidadeKgM3", "1000");
        var liquido = Map.of("grupoAnimal", "PIGS", "tipo", "LIQUID_MANURE", "fatorSazonalPercentual", "100", "densidadeKgM3", "1000");
        return java.util.stream.Stream.of(
                org.junit.jupiter.params.provider.Arguments.of("vinhaca-litros", "VINHACA", "120000", "L/ha", "vinhaca", Map.of("origemTeorN", "PADRAO_BR"), "16.611429"),
                org.junit.jupiter.params.provider.Arguments.of("vinhaca-lamina", "VINHACA", "12", "mm", "vinhaca", Map.of("origemTeorN", "PADRAO_BR"), "16.611429"),
                org.junit.jupiter.params.provider.Arguments.of("vinhaca-manual", "VINHACA", "100", "m3/ha", "vinhaca", Map.of("origemTeorN", "MANUAL", "nitrogenioTotalKgNM3", "0.5", "fonte", "Laudo informado"), "18.214286"),
                org.junit.jupiter.params.provider.Arguments.of("esterco-kg", "FERTILIZANTE_ORGANICO", "1000", "kg/ha", "esterco", solido, "0.683886"),
                org.junit.jupiter.params.provider.Arguments.of("esterco-volume", "FERTILIZANTE_ORGANICO", "1", "m3/ha", "esterco", solido, "0.683886"),
                org.junit.jupiter.params.provider.Arguments.of("suino-litros", "FERTILIZANTE_ORGANICO", "2000", "L/ha", "esterco", liquido, "3.048935"),
                org.junit.jupiter.params.provider.Arguments.of("suino-volume", "FERTILIZANTE_ORGANICO", "2", "m3/ha", "esterco", liquido, "3.048935"),
                org.junit.jupiter.params.provider.Arguments.of("aves-solido", "FERTILIZANTE_ORGANICO", "1", "t/ha", "esterco", Map.of("grupoAnimal", "POULTRY", "tipo", "BROILER_MANURE", "fatorSazonalPercentual", "100"), "6.472143"),
                org.junit.jupiter.params.provider.Arguments.of("zero-calculado", "FERTILIZANTE_MINERAL", "0", "kg/ha", "mineral", Map.of("grupo", "UREA"), "0.000000")
        );
    }

    @Test
    void protegeConclusaoContraOutroResponsavelAdministradorEVersaoConcorrente() throws Exception {
        String token = tokenUsuario("conclusao-protegida@agricycle.local"), outro = tokenUsuario("conclusao-outro@agricycle.local"), admin = tokenAdmin();
        JsonNode inventario = inventario(token, "Conclusão protegida");
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = documento(ciclo, inventario);
        adicionarEtapa(documento, entrada("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha", "mineral", Map.of("grupo", "UREA")));
        putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(postResponse(caminho + "/conclusao", outro, conclusao(2, 3)).getStatusCode().value()).isEqualTo(404);
        assertThat(postResponse(caminho + "/conclusao", admin, conclusao(2, 3)).getStatusCode().value()).isEqualTo(403);
        assertThat(getResponse(caminho + "/resultados", outro).getStatusCode().value()).isEqualTo(404);
        assertThat(getResponse("/api/trabalho/revisoes/" + revisao + "/previa", outro).getStatusCode().value()).isEqualTo(404);
        assertThat(postResponse(caminho + "/conclusao", token, conclusao(1, 3)).getStatusCode().value()).isEqualTo(409);
        assertThat(postResponse(caminho + "/conclusao", token, conclusao(2, 2)).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
        var comando = conclusao(2, 3);
        postOk(caminho + "/conclusao", token, comando);
        var modificado = new java.util.HashMap<>(comando); modificado.put("versaoEsperada", 3);
        assertThat(postResponse(caminho + "/conclusao", token, modificado).getStatusCode().value()).isEqualTo(409);
        assertThat(putResponse(caminho + "/documento", token, salvar(documento, 3)).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caminho + "/resultados", token)).hasSize(1);
    }

    @Test
    void falhaDeBancoReverteTudoEPermiteRepetirMesmaChave() throws Exception {
        String token = tokenUsuario("conclusao-rollback@agricycle.local");
        JsonNode inventario = inventario(token, "Rollback integral");
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = documento(ciclo, inventario);
        adicionarEtapa(documento, entrada("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha", "mineral", Map.of("grupo", "UREA")));
        putOk(caminho + "/documento", token, salvar(documento, 1));
        // Falha real na borda do banco, compatível com H2 e PostgreSQL e restrita a este Ciclo.
        UUID cicloId = UUID.fromString(ciclo.path("id").asText());
        banco.execute("ALTER TABLE auditoria_trabalho ADD CONSTRAINT falha_conclusao CHECK (acao <> 'CONCLUIR_CICLO' OR agregado_id <> CAST('" + cicloId + "' AS UUID))");
        var comando = conclusao(2, 3);
        try {
            assertThat(postResponse(caminho + "/conclusao", token, comando).getStatusCode().value()).isEqualTo(500);
        } finally {
            banco.execute("ALTER TABLE auditoria_trabalho DROP CONSTRAINT falha_conclusao");
        }
        assertThat(getOk(caminho, token).path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(getOk(caminho, token).path("versao").asInt()).isEqualTo(2);
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
        assertThat(getOk("/api/trabalho/revisoes/" + revisao + "/previa", token).path("contribuicoes")).isEmpty();
        var resposta = postOk(caminho + "/conclusao", token, comando);
        assertThat(postOk(caminho + "/conclusao", token, comando)).isEqualTo(resposta);
        assertThat(getOk(caminho + "/resultados", token)).hasSize(1);
        assertThat(getOk("/api/trabalho/projetos/" + inventario.path("projetoId").asText() + "/auditoria", token))
                .filteredOn(a -> a.path("acao").asText().equals("CONCLUIR_CICLO")).hasSize(1);
    }

    @Test
    void rejeitaConclusaoSemContribuicaoCalculavelSemCriarSnapshot() throws Exception {
        String token = tokenUsuario("conclusao-sem-motor@agricycle.local");
        JsonNode inventario = inventario(token, "Capacidade ainda não integrada");
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = documento(ciclo, inventario);
        documento.put("culturaCodigo", "cana-de-acucar"); // Sem referência de matéria seca nem ajuste para calcular a remoção.
        ObjectNode semente = entrada("Semente", "SEMENTE", "10", "kg/ha", "mineral", Map.of()); semente.remove("mineral");
        adicionarEtapa(documento, semente);
        var erosao = documento.putObject("erosao").put("modo", "CONSOLIDADA"); erosao.putArray("recortes");
        erosao.putObject("consolidada").set("soloErodidoMedidoKgHaAno", objectMapper.valueToTree(medida("", "kg solo/ha/ano")));
        putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(postResponse(caminho + "/conclusao", token, conclusao(2, 3)).getStatusCode().value()).isEqualTo(422);
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
        assertThat(getOk(caminho, token).path("estado").asText()).isEqualTo("RASCUNHO");
        var previa = getOk("/api/trabalho/revisoes/" + revisao + "/previa", token);
        assertThat(previa.path("contribuicoes")).isEmpty();
        assertThat(previa.path("motores")).filteredOn(m -> "AMONIA".equals(m.path("motor").asText())).hasSize(1);
        assertThat(resultadoDoMotor(previa.path("motores"), "AMONIA").path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(resultadoDoMotor(previa.path("motores"), "AMONIA").hasNonNull("snapshotAtual")).isFalse();
        assertThat(previa.path("capacidadesNaoIntegradas")).isEmpty();
        assertThat(previa.path("bloqueiosPublicacao")).anySatisfy(b -> assertThat(b.asText()).isEqualTo("SEM_CONTRIBUICOES_NUMERICAS"));
    }
    @Test
    void registraErroDeterministicoDaExecucaoSemInventarContribuicao() throws Exception {
        String token = tokenUsuario("conclusao-erro@agricycle.local");
        JsonNode inventario = inventario(token, "Erro do motor");
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = documento(ciclo, inventario);
        var item = entrada("Esterco incompatível", "FERTILIZANTE_ORGANICO", "1", "t/ha", "esterco", Map.of("grupoAnimal", "CATTLE", "tipo", "PULLET_LITTER", "fatorSazonalPercentual", "100"));
        adicionarEtapa(documento, item);
        putOk(caminho + "/documento", token, salvar(documento, 1));
        var comando = conclusao(2, 3);
        var resposta = postOk(caminho + "/conclusao", token, comando);
        assertThat(resposta.path("ciclo").path("estado").asText()).isEqualTo("CONCLUIDO");
        assertThat(postOk(caminho + "/conclusao", token, comando)).isEqualTo(resposta);
        var historico = getOk(caminho + "/resultados", token);
        assertThat(historico).hasSize(1);
        assertThat(historico.get(0).path("snapshots")).filteredOn(s -> "AMONIA".equals(s.path("motor").asText())).hasSize(1);
        var snapshot = resultadoDoMotor(historico.get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(snapshot.path("erro").path("mensagem").asText()).contains("combinação de grupo animal");
        assertThat(snapshot.has("resultado")).isFalse();
        assertThat(historico.get(0).path("avaliacoes").get(0).path("decisao").asText()).isEqualTo("EXECUTADO");
        var previa = getOk("/api/trabalho/revisoes/" + revisao + "/previa", token);
        assertThat(previa.path("contribuicoes")).noneMatch(c -> "AMONIA".equals(c.path("motor").asText()));
        assertThat(resultadoDoMotor(previa.path("motores"), "FOSFORO_AGUA").path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(resultadoDoMotor(previa.path("motores"), "AMONIA").path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(previa.path("bloqueiosPublicacao")).anySatisfy(v -> assertThat(v.asText()).isEqualTo("MOTOR_COM_ERRO"));
    }

    private void adicionarEtapa(ObjectNode documento, JsonNode... entradas) {
        var etapa = documento.putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        etapa.set("entradas", objectMapper.valueToTree(entradas));
    }
    @Test
    void retomaAplicacoesCombinadasEExpoeParcelasComProveniencia() throws Exception {
        String token = tokenUsuario("conclusao-combinada@agricycle.local");
        JsonNode inventario = inventario(token, "Aplicações combinadas");
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = documento(ciclo, inventario);
        var entradas = objectMapper.createArrayNode();
        entradas.add(entrada("Ureia", "FERTILIZANTE_MINERAL", "100", "kg/ha", "mineral", Map.of("grupo", "UREA")));
        entradas.add(entrada("AN", "FERTILIZANTE_MINERAL", "150", "L/ha", "mineral", Map.of("grupo", "AMMONIUM_NITRATE_AN", "densidadeKgM3", "1200")));
        entradas.add(entrada("Mistura NPK", "FERTILIZANTE_MINERAL", "100", "kg/ha", "mineral", Map.of("grupo", "NPK_FERTILIZER", "composicaoManual",
                Map.of("percentualN", "10", "percentualP2o5", "20", "percentualK2o", "30", "fonte", "Laudo da mistura"))));
        entradas.add(entrada("Esterco bovino", "FERTILIZANTE_ORGANICO", "1", "t/ha", "esterco", Map.of("grupoAnimal", "CATTLE", "tipo", "STAPLE_MANURE", "fatorSazonalPercentual", "100")));
        entradas.add(entrada("Vinhaça", "VINHACA", "120", "m3/ha", "vinhaca", Map.of("origemTeorN", "PADRAO_BR")));
        var etapa = documento.putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Aplicações").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of()))); etapa.set("entradas", entradas);
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postResponse("/api/autenticacao/sair", token, Map.of());
        token = entrar("conclusao-combinada@agricycle.local", "SenhaFinalP03!").path("token").asText();
        assertThat(getOk(caminho, token).path("documento")).isEqualTo(documento);
        postOk(caminho + "/conclusao", token, conclusao(2, 3));
        JsonNode previa = getOk("/api/trabalho/revisoes/" + revisao + "/previa", token);
        JsonNode snapshot = resultadoDoMotor(previa.path("motores"), "AMONIA").path("snapshotAtual");
        var componentes = snapshot.path("resultado").path("componentes");
        assertThat(componentes.path("fertilizantesMineraisKgNh3Ha").decimalValue()).isEqualByComparingTo("12.981600");
        assertThat(componentes.path("manureKgNh3Ha").decimalValue()).isEqualByComparingTo("0.683886");
        assertThat(componentes.path("vinhacaKgNh3Ha").decimalValue()).isEqualByComparingTo("16.611429");
        assertThat(snapshot.path("resultado").path("totalKgNh3Ha").decimalValue()).isEqualByComparingTo("30.276915");
        assertThat(previa.path("contribuicoes")).filteredOn(c -> "AMONIA".equals(c.path("motor").asText())).hasSize(1);
        assertThat(resultadoDoMotor(previa.path("contribuicoes"), "AMONIA").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("60.553830");
        assertThat(snapshot.path("aplicacoesNormalizadas")).hasSize(5);
        assertThat(snapshot.path("aplicacoesNormalizadas")).anySatisfy(a -> {
            assertThat(a.path("entradaId").asText()).isEqualTo(entradas.get(1).path("id").asText());
            assertThat(a.path("valores").path("doseKgHa").decimalValue()).isEqualByComparingTo("180");
            assertThat(a.path("valores").path("kgNHa").decimalValue()).isEqualByComparingTo("57.6");
        });
        assertThat(snapshot.path("adaptacao").path("aplicacoes")).anySatisfy(a -> {
            assertThat(a.path("tipo").asText()).isEqualTo("VINHACA");
            assertThat(a.path("origemTeorN").asText()).isEqualTo("PADRAO_BR");
            assertThat(a.path("unidadeTeorN").asText()).isEqualTo("kg N/m3");
        });
    }

    private ObjectNode entrada(String produto, String tipo, String quantidade, String unidade, String detalhe, Object dados) {
        var entrada = objectMapper.createObjectNode().put("id", UUID.randomUUID().toString()).put("produto", produto).put("tipo", tipo).put("declaracao", "INFORMADO");
        entrada.set("quantidade", objectMapper.valueToTree(medida(quantidade, unidade))); entrada.set(detalhe, objectMapper.valueToTree(dados)); return entrada;
    }
    @Test
    void usaPhRegionalCongeladoQuandoRevisaoNaoTemAjuste() throws Exception {
        String token = tokenUsuario("conclusao-regional-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, "Solo regional", false);
        String revisao = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var documento = documento(ciclo, inventario);
        adicionarEtapa(documento, entrada("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha", "mineral", Map.of("grupo", "UREA")));
        putOk(caminho + "/documento", token, salvar(documento, 1));
        postOk(caminho + "/conclusao", token, conclusao(2, 3));
        var snapshot = resultadoDoMotor(getOk(caminho + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.path("adaptacao").path("entrada").path("contexto").path("phSolo").decimalValue()).isEqualByComparingTo("5.383696842944581");
        assertThat(snapshot.path("adaptacao").path("phOrigem").asText()).startsWith("REGIONAL:");
        assertThat(snapshot.path("resultado").path("totalKgNh3Ha").decimalValue()).isEqualByComparingTo("8.910000");
    }
    @Test
    void concluiUreiaEConsultaTotalCanonicoSemDuplicarComponentes() throws Exception {
        String token = tokenUsuario("conclusao-ureia-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode inventario = inventario(token, "Ureia");
        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = documento(ciclo, inventario);
        documento.putArray("etapas").add(objectMapper.valueToTree(Map.of("id", UUID.randomUUID(), "tipo", "FERTILIZACAO_BASE",
                "nome", "Adubação", "declaracao", "INFORMADO", "fonte", Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of()),
                "entradas", List.of(Map.of("id", UUID.randomUUID(), "produto", "Urea", "tipo", "FERTILIZANTE_MINERAL",
                        "declaracao", "INFORMADO", "quantidade", medida("100", "kg/ha"), "mineral", Map.of("grupo", "UREA"))))));
        putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
        JsonNode conclusao = postOk(caminho + "/conclusao", token, conclusao(2, 3));
        assertThat(conclusao.path("ciclo").path("estado").asText()).isEqualTo("CONCLUIDO");
        assertThat(conclusao.path("lote").path("versoesCatalogos").path("fertilizantes")).isEqualTo(inventario.path("revisao").path("contexto").path("catalogos").path("fertilizantes").path("versao"));
        JsonNode previa = getOk("/api/trabalho/revisoes/" + revisao + "/previa", token);
        assertThat(previa.path("contribuicoes")).filteredOn(c -> "AMONIA".equals(c.path("motor").asText())).hasSize(1);
        JsonNode fluxo = resultadoDoMotor(previa.path("contribuicoes"), "AMONIA");
        assertThat(fluxo.path("codigoFluxo").asText()).isEqualTo("NH3_AR");
        assertThat(fluxo.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("18.900000");
        assertThat(fluxo.path("unidade").asText()).isEqualTo("kg");
        assertThat(fluxo.path("baseTemporal").asText()).isEqualTo("CICLO");
        assertThat(fluxo.path("mapeamento").asText()).isEqualTo("VALIDADO");
        JsonNode atual = resultadoDoMotor(previa.path("motores"), "AMONIA").path("snapshotAtual");
        assertThat(atual.path("resultado").path("totalKgNh3Ha").decimalValue()).isEqualByComparingTo("9.450000");
        assertThat(atual.path("resultado").path("porToneladaKgNh3").decimalValue()).isEqualByComparingTo("3.150000");
        assertThat(atual.path("adaptacao").path("aplicacoes").get(0).path("origemComposicao").asText()).isEqualTo("CATALOGO_CONGELADO");
        assertThat(atual.path("contextoRevisao")).isEqualTo(inventario.path("revisao").path("contexto"));
        assertThat(previa.path("capacidadesNaoIntegradas")).isEmpty();
        assertThat(getOk(caminho, token).path("documento")).isEqualTo(documento);
        String admin = tokenAdmin();
        assertThat(getOk("/api/trabalho/revisoes/" + revisao + "/previa", admin)).isEqualTo(previa);
        assertThat(getOk(caminho + "/resultados", admin)).hasSize(1);
    }

    private ObjectNode documento(JsonNode ciclo, JsonNode inventario) {
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "Safra").put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados").get(0).path("codigo").asText());
        documento.set("area", objectMapper.valueToTree(medida("2", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("6", "t")));
        return documento;
    }
    private Map<String, Object> medida(String valor, String unidade) { return Map.of("valor", valor, "unidade", unidade, "escala", 6); }
    private Map<String, Object> comando(long versao) { return Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()); }
    private Map<String, Object> conclusao(long ciclo, long revisao) { return Map.of("versaoEsperada", ciclo, "revisaoVersaoEsperada", revisao, "chaveIdempotente", UUID.randomUUID()); }
    private Map<String, Object> salvar(JsonNode documento, long versao) { return Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()); }
    private JsonNode inventario(String token, String nome) throws Exception {
        return inventario(token, nome, true);
    }
    private JsonNode inventario(String token, String nome, boolean ajusteSolo) throws Exception {
        JsonNode projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", nome, "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of("nome", nome,
                "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var preparacao = new java.util.HashMap<String, Object>(Map.of("nome", nome,
                "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(),
                "condicaoClimatica", "WARM", "solo", Map.of("ph", "7.1", "fonte", "Análise de solo informada pelo Assistente"), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        if (!ajusteSolo) preparacao.remove("solo");
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, preparacao);
    }
}
