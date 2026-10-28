package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Fronteira HTTP do bloco canônico de Operações Agrícolas no Documento schema 8. */
@org.junit.jupiter.api.Disabled("Família congelada por decisão de produto; contrato ativo coberto em Issue56ProducaoIntegrationTest.")
class Issue31OperacoesIntegrationTest extends IntegrationTestSupport {

    @Test
    void persisteIdEstavelCalculaResumoEPublicaSnapshotDeOperacoes() throws Exception {
        String token = tokenUsuario("issue31-operacoes-resumo@agricycle.local");
        JsonNode inventario = criarInventario(token, "Operações resumo", false);
        String revisaoId = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String cicloPath = "/api/trabalho/ciclos/" + ciclo.path("id").asText();

        UUID resumoId = UUID.randomUUID();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10)
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos")
                        .path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01")
                .put("dataFinal", "2026-12-31");
        ((ObjectNode) documento.path("area")).put("valor", "10");
        ((ObjectNode) documento.path("producao")).put("valor", "20");
        documento.set("operacoes", objectMapper.valueToTree(Map.of(
                "modo", "RESUMIDO",
                "modoAlocacao", "SIMPLES",
                "resumo", Map.of(
                        "id", resumoId,
                        "consumo", Map.of("valor", "100", "unidade", "L/ha", "escala", 6),
                        "fracaoBiodiesel", "0.20",
                        "fonte", "Input Data!C923; C926"
                ),
                "operacoes", List.of()
        )));

        JsonNode salvo = putOk(cicloPath + "/documento", token, Map.of(
                "documento", documento,
                "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()
        ));
        assertThat(salvo.path("documento").path("operacoes").path("resumo").path("id").asText())
                .isEqualTo(resumoId.toString());

        JsonNode conclusao = postOk(cicloPath + "/conclusao", token, Map.of(
                "versaoEsperada", 2,
                "revisaoVersaoEsperada", 3,
                "chaveIdempotente", UUID.randomUUID()
        ));
        assertThat(conclusao.path("lote").path("versaoGrafo").asText()).isEqualTo("consumidores-ciclo-v1");

        JsonNode previa = getOk("/api/trabalho/revisoes/" + revisaoId + "/previa", token);
        JsonNode motor = resultadoDoMotor(previa.path("motores"), "OPERACOES_AGRICOLAS");
        assertThat(motor.path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(motor.path("snapshotAtual").path("documento").path("operacoes").path("resumo").path("id").asText())
                .isEqualTo(resumoId.toString());
        assertThat(motor.path("snapshotAtual").path("resultado").path("dieselKgHa").decimalValue())
                .isEqualByComparingTo("68.000000000000");
        JsonNode bx = motor.path("snapshotAtual").path("adaptacao").path("mapeamentoDieselBx");
        assertThat(bx.path("projecaoLegada").asText()).isEqualTo("VALIDADA_EM_MASSA");
        assertThat(bx.path("massaKgHa").decimalValue()).isEqualByComparingTo("85.6");
        assertThat(bx.path("massaKgCiclo").decimalValue()).isEqualByComparingTo("856");
        assertThat(bx.path("massaKgPorKgProduto").decimalValue()).isEqualByComparingTo("0.0428");
        assertThat(bx.path("legado").path("volumeLHa").decimalValue()).isEqualByComparingTo("100");
        assertThat(bx.path("legado").path("unidadeEfetiva").asText()).isEqualTo("L/ha");
        assertThat(bx.path("origemIds")).hasSize(1);
        assertThat(bx.path("origemIds").get(0).asText()).isEqualTo(resumoId.toString());
        assertThat(previa.path("bloqueiosPublicacao")).noneMatch(b -> "MAPEAMENTO_DIESEL_BX_PENDENTE".equals(b.asText()));
        assertThat(previa.path("contribuicoes")).filteredOn(c -> "CONSUMO".equals(c.path("tipo").asText())).hasSize(2);
        assertThat(previa.path("contribuicoes")).anyMatch(c -> "OPERACOES_AGRICOLAS".equals(c.path("motor").asText()));
        assertThat(previa.path("contribuicoes")).anySatisfy(c -> {
            assertThat(c.path("codigoFluxo").asText()).isEqualTo("OPERACOES_RESUMIDO_DIESEL_CARBON_DIOXIDE_FOSSIL");
            assertThat(c.path("fontesOperacao").get(0).path("id").asText()).isEqualTo(resumoId.toString());
        });
    }

    @Test
    void calculaDetalhadoManualComMassaEProjetaBxSemIncluirTier3() throws Exception {
        String token = tokenUsuario("issue31-operacoes-detalhado@agricycle.local");
        JsonNode inventario = criarInventario(token, "Operações detalhadas", false);
        String revisaoId = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String cicloPath = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        UUID operacaoId = UUID.randomUUID();

        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10)
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos")
                        .path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01")
                .put("dataFinal", "2026-12-31");
        ((ObjectNode) documento.path("area")).put("valor", "10");
        ((ObjectNode) documento.path("producao")).put("valor", "20");
        documento.set("operacoes", objectMapper.valueToTree(Map.of(
                "modo", "DETALHADO",
                "modoAlocacao", "MANUAL",
                "operacoes", List.of(Map.of(
                        "id", operacaoId,
                        "nomeOperacao", "Aplicação de cobertura",
                        "tier", "TIER_2",
                        "consumo", Map.of("valor", "100", "unidade", "kg/ha", "escala", 6),
                        "fracaoBiodiesel", "0.10",
                        "fatorAlocacao", "0.5",
                        "equipamento", "Trator 01",
                        "fonte", "Ficha de campo 31-A"
                ), Map.of("id", UUID.randomUUID(), "nomeOperacao", "Colheita", "tier", "TIER_3",
                        "consumo", Map.of("valor", "100", "unidade", "L/ha", "escala", 6),
                        "fracaoBiodiesel", "0", "fatorAlocacao", "1", "fonte", "Horímetro 31-B"))
        )));

        putOk(cicloPath + "/documento", token, Map.of(
                "documento", documento,
                "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()
        ));
        postOk(cicloPath + "/conclusao", token, Map.of(
                "versaoEsperada", 2,
                "revisaoVersaoEsperada", 3,
                "chaveIdempotente", UUID.randomUUID()
        ));

        JsonNode previa = getOk("/api/trabalho/revisoes/" + revisaoId + "/previa", token);
        JsonNode motor = resultadoDoMotor(previa.path("motores"), "OPERACOES_AGRICOLAS");
        JsonNode resultado = motor.path("snapshotAtual").path("resultado");
        assertThat(motor.path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(resultado.path("dieselKgHa").decimalValue()).isEqualByComparingTo("45.000000000000");
        assertThat(resultado.path("biodieselKgHa").decimalValue()).isEqualByComparingTo("5.000000000000");
        JsonNode bx = motor.path("snapshotAtual").path("adaptacao").path("mapeamentoDieselBx");
        assertThat(bx.path("escopo").asText()).isEqualTo("TIER_2");
        assertThat(bx.path("massaKgHa").decimalValue()).isEqualByComparingTo("50");
        assertThat(bx.path("massaKgCiclo").decimalValue()).isEqualByComparingTo("500");
        assertThat(bx.path("massaKgPorKgProduto").decimalValue()).isEqualByComparingTo("0.025");
        assertThat(bx.path("legado").path("volumeLHa").decimalValue()).isEqualByComparingTo("58.622994652406");
        assertThat(bx.path("origemIds")).hasSize(1);
        assertThat(bx.path("origemIds").get(0).asText()).isEqualTo(operacaoId.toString());
        assertThat(previa.path("contribuicoes")).filteredOn(c -> "CONSUMO".equals(c.path("tipo").asText())).hasSize(4);
        assertThat(motor.path("snapshotAtual").path("adaptacao").path("origensOperacoes").get(0).path("id").asText())
                .isEqualTo(operacaoId.toString());
        assertThat(previa.path("contribuicoes")).anySatisfy(c -> {
            assertThat(c.path("codigoFluxo").asText()).isEqualTo("OPERACOES_TIER_2_DIESEL_CONSUMO");
            assertThat(c.path("operacaoId").asText()).isEqualTo(operacaoId.toString());
            assertThat(c.path("tipo").asText()).isEqualTo("CONSUMO");
            assertThat(c.path("direcao").asText()).isEqualTo("ENTRADA");
            assertThat(c.path("compartimento").asText()).isEqualTo("TECNOSFERA");
            assertThat(c.path("alocacao").asText()).isEqualTo("MANUAL");
        });
    }

    @Test
    void calculaAlocacaoAvancadaEExponeResultadoDoSistemaNoSnapshot() throws Exception {
        String token = tokenUsuario("issue31-operacoes-avancada@agricycle.local");
        JsonNode inventario = criarInventario(token, "Operações avançadas", false);
        String revisaoId = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String cicloPath = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        UUID operacaoId = UUID.randomUUID();
        List<Map<String, Object>> culturas = List.of(
                Map.of("id", UUID.randomUUID(), "nomeCultura", "Doa", "fracaoArea", "1", "diasInformados", "100", "tratamento", "DONATE_LOADS"),
                Map.of("id", UUID.randomUUID(), "nomeCultura", "Neutra", "fracaoArea", "1", "diasInformados", "100", "tratamento", "NEUTRAL"),
                Map.of("id", UUID.randomUUID(), "nomeCultura", "Recebe", "fracaoArea", "1", "diasInformados", "100", "tratamento", "RECEIVE_LOADS")
        );
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10)
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos")
                        .path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01")
                .put("dataFinal", "2026-12-31");
        ((ObjectNode) documento.path("area")).put("valor", "10");
        ((ObjectNode) documento.path("producao")).put("valor", "20");
        documento.set("operacoes", objectMapper.valueToTree(Map.of(
                "modo", "DETALHADO",
                "modoAlocacao", "AVANCADA",
                "operacoes", List.of(Map.of(
                        "id", operacaoId,
                        "nomeOperacao", "Colheita compartilhada",
                        "tier", "TIER_2",
                        "consumo", Map.of("valor", "100", "unidade", "L/ha", "escala", 6),
                        "fracaoBiodiesel", "0",
                        "alvoAlocacao", "Recebe",
                        "anosOperacao", "2",
                        "fonte", "Plano agrícola 31-C"
                )),
                "alocacao", Map.of(
                        "anosSistema", "1",
                        "culturas", culturas
                )
        )));

        putOk(cicloPath + "/documento", token, Map.of(
                "documento", documento,
                "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()
        ));
        postOk(cicloPath + "/conclusao", token, Map.of(
                "versaoEsperada", 2,
                "revisaoVersaoEsperada", 3,
                "chaveIdempotente", UUID.randomUUID()
        ));

        JsonNode previa = getOk("/api/trabalho/revisoes/" + revisaoId + "/previa", token);
        JsonNode motor = resultadoDoMotor(previa.path("motores"), "OPERACOES_AGRICOLAS");
        JsonNode adaptacao = motor.path("snapshotAtual").path("adaptacao");
        assertThat(motor.path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(motor.path("snapshotAtual").path("resultado").path("dieselKgHa").decimalValue())
                .isEqualByComparingTo("30.856164383550");
        assertThat(adaptacao.path("alocacaoCalculada").path("anosTotais").decimalValue())
                .isEqualByComparingTo("1.000000000000");
        assertThat(adaptacao.path("alocacaoCalculada").path("culturas")).hasSize(3);
        assertThat(adaptacao.path("mapeamentoDieselBx").path("massaKgHa").decimalValue())
                .isEqualByComparingTo("30.856164383550");
        assertThat(adaptacao.path("mapeamentoDieselBx").path("legado").path("volumeLHa").decimalValue())
                .isEqualByComparingTo("36.301369863000");
        JsonNode recebe = adaptacao.path("origensOperacoes").get(0);
        assertThat(recebe.path("fatorAlocacaoCalculado").decimalValue()).isEqualByComparingTo("0.726027397260");
        assertThat(recebe.path("ajusteTemporal").decimalValue()).isEqualByComparingTo("0.500000000000");
        assertThat(recebe.path("fatorAlocacaoEfetivo").decimalValue()).isEqualByComparingTo("0.363013698630");
        assertThat(previa.path("contribuicoes")).anySatisfy(c -> {
            assertThat(c.path("codigoFluxo").asText()).isEqualTo("OPERACOES_TIER_2_DIESEL_CONSUMO");
            assertThat(c.path("alocacao").asText()).isEqualTo("AVANCADA");
        });
    }

    @Test
    void aceitaRascunhoSemFracaoMasBloqueiaConclusaoComPendenciaClara() throws Exception {
        String token = tokenUsuario("issue31-operacoes-fracao-pendente@agricycle.local");
        JsonNode inventario = criarInventario(token, "Operações pendentes", false);
        String revisaoId = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String cicloPath = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10)
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos")
                        .path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01")
                .put("dataFinal", "2026-12-31");
        ((ObjectNode) documento.path("area")).put("valor", "10");
        ((ObjectNode) documento.path("producao")).put("valor", "20");
        documento.set("operacoes", objectMapper.valueToTree(Map.of(
                "modo", "RESUMIDO",
                "modoAlocacao", "SIMPLES",
                "resumo", Map.of(
                        "id", UUID.randomUUID(),
                        "consumo", Map.of("valor", "100", "unidade", "L/ha", "escala", 6),
                        "fonte", "Rascunho sem fração"
                ),
                "operacoes", List.of()
        )));
        JsonNode salvo = putOk(cicloPath + "/documento", token, Map.of(
                "documento", documento,
                "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()
        ));
        assertThat(salvo.path("pendencias")).anySatisfy(p -> {
            assertThat(p.path("campo").asText()).isEqualTo("operacoes.resumo.fracaoBiodiesel");
            assertThat(p.path("mensagem").asText()).contains("decimal");
        });
        assertThat(postResponse(cicloPath + "/conclusao", token, Map.of(
                "versaoEsperada", 2,
                "revisaoVersaoEsperada", 3,
                "chaveIdempotente", UUID.randomUUID()
        )).getStatusCode().value()).isEqualTo(422);
    }

    @Test
    void aceitaRascunhoComCasasAcimaDaEscalaMasBloqueiaConclusaoSemArredondar() throws Exception {
        String token = tokenUsuario("issue31-operacoes-escala-pendente@agricycle.local");
        JsonNode inventario = criarInventario(token, "Operações escala", false);
        String revisaoId = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String cicloPath = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10)
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos")
                        .path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01")
                .put("dataFinal", "2026-12-31");
        ((ObjectNode) documento.path("area")).put("valor", "10");
        ((ObjectNode) documento.path("producao")).put("valor", "20");
        documento.set("operacoes", objectMapper.valueToTree(Map.of(
                "modo", "DETALHADO",
                "modoAlocacao", "SIMPLES",
                "operacoes", List.of(Map.of(
                        "id", UUID.randomUUID(),
                        "nomeOperacao", "Aplicação fora da escala",
                        "tier", "TIER_2",
                        "consumo", Map.of("valor", "1.234", "unidade", "L/h", "escala", 2),
                        "rendimento", Map.of("valor", "1.234", "unidade", "ha/h", "escala", 2),
                        "fracaoBiodiesel", "0",
                        "fonte", "Ficha de campo escala"
                ))
        )));

        JsonNode salvo = putOk(cicloPath + "/documento", token, Map.of(
                "documento", documento,
                "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()
        ));
        assertThat(salvo.path("pendencias")).anySatisfy(p -> {
            assertThat(p.path("campo").asText()).isEqualTo("operacoes.operacoes[0].consumo");
            assertThat(p.path("mensagem").asText()).contains("casas");
        });
        assertThat(salvo.path("pendencias")).anySatisfy(p -> {
            assertThat(p.path("campo").asText()).isEqualTo("operacoes.operacoes[0].rendimento");
            assertThat(p.path("mensagem").asText()).contains("casas");
        });
        assertThat(postResponse(cicloPath + "/conclusao", token, Map.of(
                "versaoEsperada", 2,
                "revisaoVersaoEsperada", 3,
                "chaveIdempotente", UUID.randomUUID()
        )).getStatusCode().value()).isEqualTo(422);
    }

    @Test
    void preservaIdentidadesDeDuasOperacoesTier3ComMesmoNome() throws Exception {
        String token = tokenUsuario("issue31-operacoes-identidade-tier3@agricycle.local");
        JsonNode inventario = criarInventario(token, "Operações Tier 3", false);
        String revisaoId = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String cicloPath = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        UUID primeiraId = UUID.randomUUID();
        UUID segundaId = UUID.randomUUID();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10)
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos")
                        .path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01")
                .put("dataFinal", "2026-12-31");
        ((ObjectNode) documento.path("area")).put("valor", "10");
        ((ObjectNode) documento.path("producao")).put("valor", "20");
        documento.set("operacoes", objectMapper.valueToTree(Map.of(
                "modo", "DETALHADO",
                "modoAlocacao", "SIMPLES",
                "operacoes", List.of(
                        Map.of("id", primeiraId, "nomeOperacao", " Pulverização ", "tier", "TIER_3",
                                "consumo", Map.of("valor", "20", "unidade", "L/h", "escala", 6),
                                "rendimento", Map.of("valor", "2", "unidade", "t/h", "escala", 6),
                                "fracaoBiodiesel", "0", "fonte", "Fonte Tier 3 A"),
                        Map.of("id", segundaId, "nomeOperacao", "Pulverização", "tier", "TIER_3",
                                "consumo", Map.of("valor", "20", "unidade", "L/h", "escala", 6),
                                "rendimento", Map.of("valor", "2", "unidade", "t/h", "escala", 6),
                                "fracaoBiodiesel", "0", "fonte", "Fonte Tier 3 B")
                )
        )));
        putOk(cicloPath + "/documento", token, Map.of(
                "documento", documento,
                "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()
        ));
        postOk(cicloPath + "/conclusao", token, Map.of(
                "versaoEsperada", 2,
                "revisaoVersaoEsperada", 3,
                "chaveIdempotente", UUID.randomUUID()
        ));

        JsonNode previa = getOk("/api/trabalho/revisoes/" + revisaoId + "/previa", token);
        var ids = new java.util.HashSet<String>();
        var idsConsumo = new java.util.HashSet<String>();
        var emissoesTier3 = new java.util.ArrayList<JsonNode>();
        previa.path("contribuicoes").forEach(contribuicao -> {
            if ("OPERACOES_TIER_3_DIESEL_CARBON_DIOXIDE_FOSSIL".equals(contribuicao.path("codigoFluxo").asText())) {
                ids.add(contribuicao.path("operacaoId").asText());
                emissoesTier3.add(contribuicao);
            }
            if ("OPERACOES_TIER_3_DIESEL_CONSUMO".equals(contribuicao.path("codigoFluxo").asText()))
                idsConsumo.add(contribuicao.path("operacaoId").asText());
        });
        assertThat(ids).containsExactlyInAnyOrder(primeiraId.toString(), segundaId.toString());
        assertThat(emissoesTier3).hasSize(2);
        assertThat(idsConsumo).containsExactlyInAnyOrder(primeiraId.toString(), segundaId.toString());
        JsonNode bx = resultadoDoMotor(previa.path("motores"), "OPERACOES_AGRICOLAS")
                .path("snapshotAtual").path("adaptacao").path("mapeamentoDieselBx");
        assertThat(bx.path("projecaoLegada").asText()).isEqualTo("NAO_APLICAVEL");
        assertThat(bx.has("massaKgHa")).isFalse();
        assertThat(bx.path("origemIds")).isEmpty();
    }

    @Test
    void rejeitaOrigemGenericaDeCombustivelQuandoBlocoCanonicoEstaAtivo() throws Exception {
        String token = tokenUsuario("issue31-operacoes-origem-duplicada@agricycle.local");
        JsonNode inventario = criarInventario(token, "Operações origem duplicada", false);
        String revisaoId = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String cicloPath = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10)
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos")
                        .path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01")
                .put("dataFinal", "2026-12-31");
        ((ObjectNode) documento.path("area")).put("valor", "10");
        ((ObjectNode) documento.path("producao")).put("valor", "20");
        ObjectNode etapa = documento.putArray("etapas").addObject()
                .put("id", UUID.randomUUID().toString()).put("tipo", "PLANTIO").put("nome", "Combustível legado")
                .put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        ObjectNode entrada = etapa.putArray("entradas").addObject()
                .put("id", UUID.randomUUID().toString()).put("produto", "Diesel legado")
                .put("tipo", "COMBUSTIVEL").put("declaracao", "INFORMADO");
        entrada.set("quantidade", objectMapper.valueToTree(Map.of("valor", "100", "unidade", "L", "escala", 6)));
        documento.set("operacoes", objectMapper.valueToTree(Map.of(
                "modo", "RESUMIDO", "modoAlocacao", "SIMPLES",
                "resumo", Map.of("id", UUID.randomUUID(),
                        "consumo", Map.of("valor", "100", "unidade", "L/ha", "escala", 6),
                        "fracaoBiodiesel", "0", "fonte", "Fonte canônica"),
                "operacoes", List.of()
        )));
        JsonNode salvo = putOk(cicloPath + "/documento", token, Map.of(
                "documento", documento,
                "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()
        ));
        assertThat(salvo.path("pendencias")).anySatisfy(p ->
                assertThat(p.path("mensagem").asText()).contains("combustíveis ou operações nas entradas da etapa"));
        assertThat(postResponse(cicloPath + "/conclusao", token, Map.of(
                "versaoEsperada", 2,
                "revisaoVersaoEsperada", 3,
                "chaveIdempotente", UUID.randomUUID()
        )).getStatusCode().value()).isEqualTo(422);
    }

    @Test
    void preservaFosforoIndependenteQuandoAdaptacaoDeOperacoesFalhaAntesDoMotor() throws Exception {
        String token = tokenUsuario("issue31-operacoes-adaptacao-invalida@agricycle.local");
        JsonNode inventario = criarInventario(token, "Operações adaptação inválida", false);
        String revisaoId = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String cicloPath = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10)
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos")
                        .path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01")
                .put("dataFinal", "2026-12-31");
        ((ObjectNode) documento.path("area")).put("valor", "10");
        ((ObjectNode) documento.path("producao")).put("valor", "20");
        documento.set("operacoes", objectMapper.valueToTree(Map.of(
                "modo", "DETALHADO",
                "modoAlocacao", "AVANCADA",
                "operacoes", List.of(Map.of(
                        "id", UUID.randomUUID(), "nomeOperacao", "Operação duplicada", "tier", "TIER_2",
                        "consumo", Map.of("valor", "100", "unidade", "L/ha", "escala", 6),
                        "fracaoBiodiesel", "0", "alvoAlocacao", "Soja", "anosOperacao", "1",
                        "fonte", "Fonte adaptação inválida"
                )),
                "alocacao", Map.of(
                        "anosSistema", "1",
                        "culturas", List.of(
                                Map.of("id", UUID.randomUUID(), "nomeCultura", "Soja", "fracaoArea", "1", "diasInformados", "100", "tratamento", "NEUTRAL"),
                                Map.of("id", UUID.randomUUID(), "nomeCultura", "soja", "fracaoArea", "1", "diasInformados", "100", "tratamento", "RECEIVE_LOADS")
                        )
                )
        )));
        putOk(cicloPath + "/documento", token, Map.of(
                "documento", documento,
                "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()
        ));
        var resposta = postResponse(cicloPath + "/conclusao", token, Map.of(
                "versaoEsperada", 2,
                "revisaoVersaoEsperada", 3,
                "chaveIdempotente", UUID.randomUUID()
        ));
        assertThat(resposta.getStatusCode().value()).isEqualTo(200);
        var lote = getOk(cicloPath + "/resultados", token).get(0);
        var operacoes = resultadoDoMotor(lote.path("avaliacoes"), "OPERACOES_AGRICOLAS");
        assertThat(operacoes.path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(operacoes.path("motivo").asText()).contains("Cultura repetida");
        assertThat(lote.path("snapshots")).noneMatch(s -> "OPERACOES_AGRICOLAS".equals(s.path("motor").asText()));
        assertThat(resultadoDoMotor(lote.path("snapshots"), "FOSFORO_AGUA").path("situacao").asText()).isEqualTo("ATUAL");
    }

    @Test
    void preservaDiagnosticoEExcluiContribuicaoQuandoAlocacaoAvancadaGeraFatorNegativo() throws Exception {
        String token = tokenUsuario("issue31-operacoes-alocacao-negativa@agricycle.local");
        JsonNode inventario = criarInventario(token, "Operações fator negativo", false);
        String revisaoId = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisaoId + "/ciclos", token, comando(1));
        String cicloPath = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        UUID operacaoId = UUID.randomUUID();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10)
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos")
                        .path("culturas").path("dados").get(0).path("codigo").asText())
                .put("dataInicial", "2026-01-01")
                .put("dataFinal", "2026-12-31");
        ((ObjectNode) documento.path("area")).put("valor", "10");
        ((ObjectNode) documento.path("producao")).put("valor", "20");
        documento.set("operacoes", objectMapper.valueToTree(Map.of(
                "modo", "DETALHADO",
                "modoAlocacao", "AVANCADA",
                "operacoes", List.of(Map.of(
                        "id", operacaoId, "nomeOperacao", "Operação fator negativo", "tier", "TIER_2",
                        "consumo", Map.of("valor", "100", "unidade", "L/ha", "escala", 6),
                        "fracaoBiodiesel", "0", "alvoAlocacao", "Recebe", "anosOperacao", "1",
                        "fonte", "Fonte fator negativo"
                )),
                "alocacao", Map.of(
                        "anosSistema", "1",
                        "culturas", List.of(
                                Map.of("id", UUID.randomUUID(), "nomeCultura", "Neutra A", "fracaoArea", "1", "diasInformados", "365", "tratamento", "NEUTRAL"),
                                Map.of("id", UUID.randomUUID(), "nomeCultura", "Neutra B", "fracaoArea", "1", "diasInformados", "365", "tratamento", "NEUTRAL"),
                                Map.of("id", UUID.randomUUID(), "nomeCultura", "Recebe", "fracaoArea", "0.1", "diasInformados", "365", "tratamento", "RECEIVE_LOADS")
                        )
                )
        )));
        putOk(cicloPath + "/documento", token, Map.of(
                "documento", documento,
                "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()
        ));
        postOk(cicloPath + "/conclusao", token, Map.of(
                "versaoEsperada", 2,
                "revisaoVersaoEsperada", 3,
                "chaveIdempotente", UUID.randomUUID()
        ));
        JsonNode previa = getOk("/api/trabalho/revisoes/" + revisaoId + "/previa", token);
        JsonNode motor = resultadoDoMotor(previa.path("motores"), "OPERACOES_AGRICOLAS");
        JsonNode snapshot = motor.path("snapshotAtual");
        assertThat(motor.path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(snapshot.path("resultado").path("dieselKgHa").decimalValue()).isNegative();
        assertThat(snapshot.path("adaptacao").path("mapeamentoDieselBx").path("projecaoLegada").asText())
                .isEqualTo("NAO_CALCULADA");
        assertThat(snapshot.path("adaptacao").path("diagnosticoResultado").path("codigo").asText())
                .isEqualTo("FATOR_ALOCACAO_NEGATIVO");
        assertThat(previa.path("contribuicoes")).noneMatch(c -> snapshot.path("id").asText().equals(c.path("snapshotId").asText()));
    }

    private Map<String, Object> comando(long versao) {
        return Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
    }

    private JsonNode criarInventario(String token, String nome, boolean comTalhoes) throws Exception {
        JsonNode projeto = postOk("/api/trabalho/projetos", token, Map.of(
                "nome", nome,
                "versaoEsperada", 0,
                "chaveIdempotente", UUID.randomUUID()));
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of(
                "nome", nome,
                "areaTotal", "120",
                "areaProdutiva", "100",
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                "talhoes", List.of(Map.of("nome", "Norte", "area", "60")),
                "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()));
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of(
                "nome", nome,
                "dataInicial", "2026-01-01",
                "dataFinal", "2026-12-31",
                "modoTerritorial", comTalhoes ? "COM_TALHOES" : "SEM_TALHOES",
                "talhaoIds", comTalhoes ? List.of(fazenda.path("talhoes").get(0).path("id").asText()) : List.of(),
                "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()));
    }
}
