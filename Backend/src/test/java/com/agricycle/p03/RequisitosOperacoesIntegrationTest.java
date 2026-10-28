package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

/** HTTP real: orientação não executa alocação, motores ou gravações. */
@org.junit.jupiter.api.Disabled("Família congelada por decisão de produto; contrato ativo coberto em Issue56ProducaoIntegrationTest.")
class RequisitosOperacoesIntegrationTest extends IntegrationTestSupport {
    @Test
    void resumoIncompletoColetaCamposECorrigeSemCalcularNaConsulta() throws Exception {
        var f = preparar(false);
        var id = UUID.randomUUID();
        f.documento.set("operacoes", objectMapper.valueToTree(Map.of("modo", "RESUMIDO", "modoAlocacao", "SIMPLES",
                "resumo", Map.of("id", id, "consumo", medida("100", "L/ha"), "fracaoBiodiesel", "", "fonte", ""), "operacoes", List.of())));
        salvar(f, 1);
        var antes = getOk(f.path, f.token);
        var avaliacao = consultar(f);
        assertThat(avaliacao.path("cobertura").asText()).isEqualTo("DISPONIVEL");
        assertThat(avaliacao.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        for (String codigo : List.of("FRACAO_BIODIESEL"))
            assertThat(avaliacao.path("requisitos")).anySatisfy(r -> {
                assertThat(r.path("codigo").asText()).isEqualTo(codigo);
                assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
                assertThat(r.at("/destino/entradaId").asText()).isEqualTo(id.toString());
            });
        assertThat(getOk(f.path, f.token)).isEqualTo(antes);
        assertThat(getOk(f.path + "/resultados", f.token)).isEmpty();
        ((ObjectNode) f.documento.at("/operacoes/resumo")).put("fracaoBiodiesel", "0.1").put("fonte", "Controle de abastecimento");
        salvar(f, 2);
        assertThat(consultar(f).path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(consultar(f).path("situacaoResultado").asText()).isEqualTo("NAO_CALCULADO");
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(f.path + "/resultados", f.token).get(0).path("snapshots"), "OPERACOES_AGRICOLAS");
        assertThat(snapshot.at("/adaptacao/mapeamentoDieselBx/massaKgHa").decimalValue()).isEqualByComparingTo("85.3");
        assertThat(snapshot.at("/adaptacao/mapeamentoDieselBx/massaKgCiclo").decimalValue()).isEqualByComparingTo("170.6");
        assertThat(snapshot.at("/adaptacao/mapeamentoDieselBx/massaKgPorKgProduto").decimalValue()).isEqualByComparingTo("0.028433333333");
        assertThat(consultar(f).path("cobertura").asText()).isEqualTo("HISTORICO_PRESERVADO");
    }

    @Test
    void detalheManualOrientaRendimentoEFatorZeroNosDoisTiersComTalhao() throws Exception {
        var f = preparar(true);
        UUID id = UUID.randomUUID();
        f.documento.set("operacoes", objectMapper.valueToTree(Map.of("modo", "DETALHADO", "modoAlocacao", "MANUAL", "operacoes", List.of(
                Map.of("id", id, "nomeOperacao", "Colheita", "tier", "TIER_3", "consumo", medida("20", "L/h"), "fracaoBiodiesel", "0", "fatorAlocacao", "", "fonte", "")))));
        salvar(f, 1);
        var r = consultar(f).path("requisitos");
        for (String codigo : List.of("RENDIMENTO", "FATOR_ALOCACAO")) assertThat(r).anySatisfy(item -> {
            assertThat(item.path("codigo").asText()).isEqualTo(codigo);
            assertThat(item.path("situacao").asText()).isEqualTo("AUSENTE");
            assertThat(item.at("/destino/entradaId").asText()).isEqualTo(id.toString());
        });
        ObjectNode op = (ObjectNode) f.documento.at("/operacoes/operacoes/0");
        op.set("rendimento", objectMapper.valueToTree(medida("2", "t/h")));
        op.put("fatorAlocacao", "0").put("fonte", "Horímetro e produção colhida");
        salvar(f, 2);
        assertThat(consultar(f).path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(consultar(f).path("requisitos")).noneSatisfy(item -> assertThat(item.path("codigo").asText()).isIn("CULTURA_ALVO", "ANOS_OPERACAO", "HORAS", "POTENCIA"));
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(f.path + "/resultados", f.token).get(0).path("snapshots"), "OPERACOES_AGRICOLAS");
        assertThat(snapshot.path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(snapshot.at("/adaptacao/mapeamentoDieselBx/projecaoLegada").asText()).isEqualTo("NAO_APLICAVEL");
        assertThat(snapshot.at("/resultado/consumos/0/dieselKgHa").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void avancadaColetaSistemaAlvoEPeriodoSemExecutarFormulaSingularNoGet() throws Exception {
        var f = preparar(false);
        UUID culturaId = UUID.randomUUID();
        f.documento.set("operacoes", objectMapper.valueToTree(Map.of("modo", "DETALHADO", "modoAlocacao", "AVANCADA", "operacoes", List.of(
                Map.of("id", UUID.randomUUID(), "nomeOperacao", "Plantio", "tier", "TIER_2", "consumo", medida("100", "L/ha"), "fracaoBiodiesel", "0", "fonte", "Registro")),
                "alocacao", Map.of("culturas", List.of(Map.of("id", culturaId, "nomeCultura", "Recebe", "fracaoArea", "", "diasInformados", "0", "tratamento", "RECEIVE_LOADS"))))));
        salvar(f, 1);
        for (String codigo : List.of("CULTURA_ALVO", "ANOS_OPERACAO", "PERIODO_SISTEMA", "FRACAO_AREA")) assertThat(consultar(f).path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo(codigo);
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
        });
        ((ObjectNode) f.documento.at("/operacoes/alocacao")).put("anosSistema", "1");
        ((ObjectNode) f.documento.at("/operacoes/alocacao/culturas/0")).put("fracaoArea", "1");
        ((ObjectNode) f.documento.at("/operacoes/operacoes/0")).put("alvoAlocacao", "Recebe").put("anosOperacao", "1");
        salvar(f, 2);
        var antes = getOk(f.path, f.token);
        var leitura = getOk(f.path + "/requisitos-calculo", f.token);
        assertThat(leitura.path("cicloVersao").asInt()).isEqualTo(3);
        assertThat(leitura.path("revisaoVersao").asInt()).isEqualTo(4);
        assertThat(resultadoDoMotor(leitura.path("calculos"), "OPERACOES_AGRICOLAS").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(getOk(f.path, f.token)).isEqualTo(antes);
        assertThat(getOk(f.path + "/resultados", f.token)).isEmpty();
        // Receive com zero dias e duração positiva causa divisão por zero SOMENTE no comando de cálculo.
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(f.path + "/resultados", f.token).get(0);
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "OPERACOES_AGRICOLAS").path("situacao").asText()).isEqualTo("PENDENTE");
        assertThat(lote.path("snapshots")).noneMatch(s -> "OPERACOES_AGRICOLAS".equals(s.path("motor").asText()));
        assertThat(resultadoDoMotor(lote.path("snapshots"), "FOSFORO_AGUA").path("situacao").asText()).isEqualTo("ATUAL");
    }

    @Test
    void ausenciaIncompatibilidadesEscalaEPermissoesContinuamExplicitasSemPerderRascunho() throws Exception {
        var f = preparar(false);
        assertThat(consultar(f).path("aplicabilidade").asText()).isEqualTo("INDETERMINADA");
        UUID id = UUID.randomUUID();
        f.documento.set("operacoes", objectMapper.valueToTree(Map.of("modo", "RESUMIDO", "modoAlocacao", "MANUAL", "resumo", Map.of(
                "id", id, "consumo", Map.of("valor", "1.234", "unidade", "L/ha", "escala", 2), "fracaoBiodiesel", "1.1", "fonte", "Registro"),
                "operacoes", List.of(Map.of("id", UUID.randomUUID(), "nomeOperacao", "Preservar alternativa", "tier", "TIER_2", "consumo", medida("1", "L/ha"))))));
        salvar(f, 1);
        var salvo = getOk(f.path, f.token);
        var diagnostico = consultar(f);
        assertThat(diagnostico.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(diagnostico.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("CONSUMO");
            assertThat(r.path("situacao").asText()).isEqualTo("INVALIDO");
            assertThat(r.at("/destino/campo").asText()).isEqualTo("consumo.valor");
        });
        assertThat(diagnostico.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("FRACAO_BIODIESEL");
            assertThat(r.path("situacao").asText()).isEqualTo("INVALIDO");
        });
        assertThat(getOk(f.path, f.token)).isEqualTo(salvo);
        assertThat(salvo.at("/documento/operacoes/operacoes/0/nomeOperacao").asText()).isEqualTo("Preservar alternativa");
        assertThat(getResponse(f.path + "/requisitos-calculo", null).getStatusCode().value()).isEqualTo(403);
        assertThat(getResponse(f.path + "/requisitos-calculo", tokenUsuario("operacoes-outro@agricycle.local")).getStatusCode().value()).isEqualTo(404);
        assertThat(getOk(f.path + "/requisitos-calculo", tokenAdmin()).path("somenteLeitura").asBoolean()).isTrue();
        assertThat(putResponse(f.path + "/documento", f.token, Map.of("documento", f.documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
    }

    @Test
    void pendenciasAgricolasIdentificamCamposDasOperacoesSemDependerDoTexto() throws Exception {
        var f = preparar(false);
        UUID id = UUID.randomUUID();
        f.documento.set("operacoes", objectMapper.valueToTree(Map.of("modo", "DETALHADO", "modoAlocacao", "MANUAL", "operacoes", List.of(
                Map.of("id", id, "nomeOperacao", "", "consumo", medida("20", "L/h"), "fracaoBiodiesel", "0", "fatorAlocacao", "", "fonte", "")))));
        salvar(f, 1);
        var salvo = getOk(f.path, f.token);
        var requisitos = consultar(f).path("requisitos");
        for (String campo : List.of("nomeOperacao", "tier", "fatorAlocacao")) {
            assertThat(salvo.path("pendencias")).anySatisfy(p -> assertThat(p.path("campo").asText()).isEqualTo("operacoes.operacoes[0]." + campo));
            assertThat(requisitos).anySatisfy(r -> {
                assertThat(r.at("/destino/campo").asText()).isEqualTo(campo);
                assertThat(r.at("/destino/entradaId").asText()).isEqualTo(id.toString());
                assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
            });
        }
        assertThat(getOk(f.path, f.token)).isEqualTo(salvo);
        assertThat(getOk(f.path + "/resultados", f.token)).isEmpty();
    }

    @Test
    void somaDaProducaoDosTalhoesNaoRecebeLimiteDeDigitacaoDeCadaParcela() throws Exception {
        var f = preparar(true, true);
        ((ObjectNode) f.documento.path("producao")).put("valor", "");
        var parcelas = objectMapper.createArrayNode();
        for (var id : f.documento.path("talhaoIds")) parcelas.add(objectMapper.valueToTree(Map.of("talhaoId", id.asText(),
                "declaracao", "INFORMADO", "quantidade", medida("900000000000000000", "t"))));
        f.documento.set("producaoTerritorial", objectMapper.createObjectNode().put("modo", "DISTRIBUIDA").set("parcelas", parcelas));
        f.documento.set("operacoes", objectMapper.valueToTree(Map.of("modo", "RESUMIDO", "modoAlocacao", "SIMPLES",
                "resumo", Map.of("id", UUID.randomUUID(), "consumo", medida("100", "L/ha"), "fracaoBiodiesel", "0", "fonte", "Registro"), "operacoes", List.of())));
        salvar(f, 1);
        assertThat(getOk(f.path, f.token).path("pendencias")).isEmpty();
        var avaliacao = consultar(f);
        assertThat(avaliacao.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(avaliacao.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("PRODUCAO");
            assertThat(r.at("/origem/tipo").asText()).isEqualTo("DERIVADA");
            assertThat(r.at("/origem/valor").asText()).isEqualTo("1800000000000000000");
        });
        postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(f.path + "/resultados", f.token).get(0).path("snapshots"), "OPERACOES_AGRICOLAS");
        assertThat(snapshot.path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(snapshot.at("/adaptacao/producaoTon").decimalValue()).isEqualByComparingTo("1800000000000000000");
        assertThat(snapshot.at("/adaptacao/mapeamentoDieselBx/massaKgCiclo").decimalValue()).isEqualByComparingTo("170");
    }

    private JsonNode consultar(Fixture f) throws Exception { return resultadoDoMotor(getOk(f.path + "/requisitos-calculo", f.token).path("calculos"), "OPERACOES_AGRICOLAS"); }
    private void salvar(Fixture f, long v) throws Exception { putOk(f.path + "/documento", f.token, Map.of("documento", f.documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", v, "chaveIdempotente", UUID.randomUUID())); }
    private Map<String, Object> medida(String v, String u) { return Map.of("valor", v, "unidade", u, "escala", 6); }
    private Fixture preparar(boolean talhoes) throws Exception { return preparar(talhoes, false); }
    private Fixture preparar(boolean talhoes, boolean doisTalhoes) throws Exception {
        String token = tokenUsuario("req-op-" + UUID.randomUUID() + "@agricycle.local");
        var p = postOk("/api/trabalho/projetos", token, Map.of("nome", "Orientação operações", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var faz = postOk("/api/trabalho/projetos/" + p.path("id").asText() + "/fazendas", token, Map.of("nome", "Campo", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", doisTalhoes ? List.of(Map.of("nome", "Norte", "area", "5"), Map.of("nome", "Sul", "area", "5")) : List.of(Map.of("nome", "Norte", "area", "10")), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var idsTalhoes = new ArrayList<String>();
        if (talhoes) faz.path("talhoes").forEach(t -> idsTalhoes.add(t.path("id").asText()));
        var inv = postOk("/api/trabalho/fazendas/" + faz.path("id").asText() + "/inventarios", token, Map.of("nome", "Operações", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", talhoes ? "COM_TALHOES" : "SEM_TALHOES", "talhaoIds", idsTalhoes, "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var ciclo = postOk("/api/trabalho/revisoes/" + inv.at("/revisao/id").asText() + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.put("schemaVersao", 10).put("culturaCodigo", inv.at("/revisao/contexto/catalogos/culturas/dados/0/codigo").asText()).put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        ((ObjectNode) doc.path("area")).put("valor", "2");
        ((ObjectNode) doc.path("producao")).put("valor", "6");
        if (talhoes) {
            doc.set("talhaoIds", objectMapper.valueToTree(idsTalhoes));
            doc.set("areasTalhoes", objectMapper.valueToTree(idsTalhoes.stream().map(tid -> Map.of("talhaoId", tid, "area", medida(doisTalhoes ? "1" : "2", "ha"))).toList()));
        }
        return new Fixture(token, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), doc);
    }
    private record Fixture(String token, String path, ObjectNode documento) { }
}
