package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

/** Seam HTTP: orientação do Documento salvo, sem tentativa de cálculo. */
class RequisitosCalculoIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate banco;
    @Test
    void consultaRascunhoIncompletoComVersoesSemCriarEfeitos() throws Exception {
        String token = tokenUsuario("requisitos@agricycle.local");
        var inventario = inventario(token, false, false);
        String revisao = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = caminho(ciclo);
        String auditoria = "/api/trabalho/projetos/" + inventario.path("projetoId").asText() + "/auditoria";
        var antes = getOk(auditoria, token);
        var diagnostico = getOk(caminho + "/requisitos-calculo", token);
        assertThat(diagnostico.path("cicloId")).isEqualTo(ciclo.path("id"));
        assertThat(diagnostico.path("cicloVersao").asInt()).isEqualTo(1);
        assertThat(diagnostico.path("revisaoVersao").asInt()).isEqualTo(2);
        assertThat(diagnostico.path("schemaVersao").asInt()).isEqualTo(10);
        assertThat(diagnostico.path("avaliacaoVersao").asText()).isEqualTo("requisitos-calculo-v3");
        var amonia = resultadoDoMotor(diagnostico.path("calculos"), "AMONIA");
        assertThat(amonia.path("cobertura").asText()).isEqualTo("DISPONIVEL");
        assertThat(amonia.path("aplicabilidade").asText()).isEqualTo("INDETERMINADA");
        assertThat(amonia.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(amonia.path("situacaoResultado").asText()).isEqualTo("NAO_CALCULADO");
        assertThat(amonia.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("APLICACOES");
            assertThat(r.path("destino").path("secao").asText()).isEqualTo("ETAPAS");
        });
        assertThat(diagnostico.path("calculos")).hasSize(12).allSatisfy(c -> {
            assertThat(c.path("cobertura").asText()).isEqualTo("DISPONIVEL");
            assertThat(c.path("aplicabilidade").asText()).isNotEqualTo("NAO_AVALIADA");
        });
        assertThat(diagnostico.path("declaracoes")).hasSize(1);
        assertThat(diagnostico.at("/declaracoes/0/tipo").asText()).isEqualTo("RESIDUOS_SOLIDOS");
        assertThat(diagnostico.at("/declaracoes/0/cobertura").asText()).isEqualTo("DISPONIVEL");
        assertThat(getOk(caminho + "/requisitos-calculo", token)).isEqualTo(diagnostico);
        assertThat(getOk(caminho, token)).isEqualTo(ciclo);
        assertThat(getOk(caminho + "/resultados", token)).isEmpty();
        assertThat(getOk(auditoria, token)).isEqualTo(antes);
        var previa = getOk("/api/trabalho/revisoes/" + revisao + "/previa", token);
        assertThat(previa.path("revisaoVersao").asInt()).isEqualTo(2);
        assertThat(previa.path("contribuicoes")).isEmpty();
    }

    @Test
    void mineralIncompletoColetaPendenciasEUsaReferenciaCongeladaSemInferirClima() throws Exception {
        String token = tokenUsuario("requisitos-mineral@agricycle.local");
        var inventario = inventario(token, false, false);
        var ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        var doc = documento(ciclo, inventario);
        var entrada = entrada("Produto manual", "FERTILIZANTE_MINERAL", "", "L/ha", "mineral", Map.of());
        var etapa = adicionarEtapa(doc, entrada);
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 1));
        var amonia = resultadoDoMotor(getOk(caminho(ciclo) + "/requisitos-calculo", token).path("calculos"), "AMONIA");
        assertThat(amonia.path("aplicabilidade").asText()).isEqualTo("APLICAVEL");
        assertThat(amonia.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        var requisitos = amonia.path("requisitos");
        for (String codigo : List.of("DOSE", "GRUPO_MINERAL", "DENSIDADE_MINERAL", "N_MANUAL", "P_MANUAL", "K_MANUAL", "FONTE_COMPOSICAO", "CLIMA"))
            assertThat(requisitos).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo(codigo); assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE"); });
        assertThat(requisitos).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("DOSE");
            assertThat(r.path("destino").path("etapaId")).isEqualTo(etapa.path("id"));
            assertThat(r.path("destino").path("entradaId")).isEqualTo(entrada.path("id"));
            assertThat(r.path("destino").path("campo").asText()).isEqualTo("quantidade.valor");
        });
        assertThat(requisitos).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("VALIDADE_AGRICOLA");
            assertThat(r.path("destino").path("entradaId")).isEqualTo(entrada.path("id"));
            assertThat(r.path("destino").path("campo").asText()).isEqualTo("quantidade.valor");
        });
        assertThat(requisitos).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("PH");
            assertThat(r.path("situacao").asText()).isEqualTo("DISPONIVEL");
            assertThat(r.path("origem").path("tipo").asText()).isEqualTo("REGIONAL_CONGELADO");
            assertThat(r.path("origem").path("valor").asText()).isEqualTo("5.383696842944581");
        });
    }

    @Test
    void estercoEVinhacaExplicamCondicoesEPreparamOsMesmosValoresDaConclusao() throws Exception {
        String token = tokenUsuario("requisitos-organicos@agricycle.local");
        var inventario = inventario(token, false, false);
        String revisao = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        var doc = documento(ciclo, inventario);
        var esterco = entrada("Esterco bovino", "FERTILIZANTE_ORGANICO", "1", "t/ha", "esterco", Map.of("grupoAnimal", "CATTLE", "tipo", "STAPLE_MANURE", "fatorSazonalPercentual", ""));
        var vinha = entrada("Vinhaça", "VINHACA", "120", "m3/ha", "vinhaca", Map.of("origemTeorN", ""));
        adicionarEtapa(doc, esterco, vinha);
        var salvo = putOk(caminho(ciclo) + "/documento", token, salvar(doc, 1));
        var amonia = resultadoDoMotor(getOk(caminho(ciclo) + "/requisitos-calculo", token).path("calculos"), "AMONIA");
        assertThat(amonia.path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("SAZONAL"); assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE"); });
        assertThat(amonia.path("requisitos")).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("ORIGEM_N_VINHACA"); assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE"); });
        ObjectNode corrigido = salvo.path("documento").deepCopy();
        ((ObjectNode) corrigido.at("/etapas/0/entradas/0/esterco")).put("fatorSazonalPercentual", "100");
        ((ObjectNode) corrigido.at("/etapas/0/entradas/1/vinhaca")).put("origemTeorN", "PADRAO_BR");
        putOk(caminho(ciclo) + "/documento", token, salvar(corrigido, 2));
        amonia = resultadoDoMotor(getOk(caminho(ciclo) + "/requisitos-calculo", token).path("calculos"), "AMONIA");
        assertThat(amonia.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(amonia.path("situacaoResultado").asText()).isEqualTo("NAO_CALCULADO");
        assertThat(amonia.path("requisitos")).noneSatisfy(r -> assertThat(r.path("codigo").asText()).isIn("CLIMA", "PH"));
        assertThat(amonia.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("N_VINHACA");
            assertThat(r.path("origem").path("tipo").asText()).isEqualTo("PADRAO_MODELO");
            assertThat(r.path("origem").path("valor").asText()).isEqualTo("0.38");
        });
        postOk(caminho(ciclo) + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(caminho(ciclo) + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.path("resultado").path("totalKgNh3Ha").decimalValue()).isEqualByComparingTo("17.295315");
        assertThat(snapshot.path("adaptacao").path("entrada").path("vinhacas").get(0).path("volume").decimalValue()).isEqualByComparingTo("120");
        var historico = getOk(caminho(ciclo) + "/resultados", token);
        var consultaHistorica = getOk(caminho(ciclo) + "/requisitos-calculo", token);
        assertThat(resultadoDoMotor(consultaHistorica.path("calculos"), "AMONIA").path("cobertura").asText()).isEqualTo("HISTORICO_PRESERVADO");
        assertThat(getOk(caminho(ciclo) + "/resultados", token)).isEqualTo(historico);
    }

    @Test
    void confirmaClimaNoFluxoExplicitoSemMudarContextoDuranteConsulta() throws Exception {
        String token = tokenUsuario("requisitos-clima@agricycle.local");
        var inv = inventario(token, false, false);
        String revisao = inv.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        var doc = documento(ciclo, inv);
        adicionarEtapa(doc, entrada("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha", "mineral", Map.of("grupo", "UREA")));
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 1));
        String contexto = "/api/trabalho/revisoes/" + revisao + "/atualizacoes-contexto";
        var comparacao = getOk(contexto + "?condicaoClimatica=WARM", token);
        assertThat(comparacao.path("proposto").path("condicaoClimatica").asText()).isEqualTo("WARM");
        assertThat(getOk("/api/trabalho/inventarios/" + inv.path("id").asText(), token).path("revisao").path("contexto")).isEqualTo(inv.path("revisao").path("contexto"));
        var comando = Map.of("versaoEsperada", 3, "comparacao", comparacao.path("comparacao").asText(), "condicaoClimatica", "WARM", "chaveIdempotente", UUID.randomUUID());
        var atual = postOk(contexto, token, comando);
        assertThat(postOk(contexto, token, comando)).isEqualTo(atual);
        assertThat(atual.path("contexto").path("condicaoClimatica").asText()).isEqualTo("WARM");
        var leitura = getOk(caminho(ciclo) + "/requisitos-calculo", token);
        assertThat(leitura.path("revisaoVersao").asInt()).isEqualTo(4);
        assertThat(resultadoDoMotor(leitura.path("calculos"), "AMONIA").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(getOk(caminho(ciclo) + "/resultados", token)).isEmpty();
    }

    @Test
    void leituraRespeitaEscopoAdministradorEHistoricoSemAuditarOuMigrar() throws Exception {
        String token = tokenUsuario("requisitos-escopo@agricycle.local"), admin = tokenAdmin();
        var inv = inventario(token, true, true);
        var ciclo = postOk("/api/trabalho/revisoes/" + inv.at("/revisao/id").asText() + "/ciclos", token, comando(1));
        String path = caminho(ciclo) + "/requisitos-calculo";
        String auditoria = "/api/trabalho/projetos/" + inv.path("projetoId").asText() + "/auditoria";
        var antes = getOk(auditoria, token);
        assertThat(getOk(path, admin).path("somenteLeitura").asBoolean()).isTrue();
        assertThat(getOk(path, admin)).isEqualTo(getOk(path, admin));
        assertThat(getOk(auditoria, token)).isEqualTo(antes);
        assertThat(getResponse(path, tokenUsuario("requisitos-outro@agricycle.local")).getStatusCode().value()).isEqualTo(404);
        assertThat(getResponse(path, null).getStatusCode().value()).isEqualTo(403);
        ObjectNode legado = ciclo.path("documento").deepCopy(); legado.put("schemaVersao", 9);
        // Fixture histórica: o contrato atual recusa gravar um schema anterior.
        banco.update("update documentos_ciclo set schema_versao = 9, documento = ? where ciclo_id = ?", legado.toString(), UUID.fromString(ciclo.path("id").asText()));
        var salvo = getOk(caminho(ciclo), token);
        var leitura = getOk(path, token);
        assertThat(leitura.path("schemaVersao").asInt()).isEqualTo(9);
        assertThat(leitura.path("calculos")).allSatisfy(c -> assertThat(c.path("cobertura").asText()).isEqualTo("LEGADO"));
        assertThat(getOk(caminho(ciclo), token)).isEqualTo(salvo);
    }

    @Test
    void distingueZeroAusenciaNaoOcorrenciaEInvalidosSemBloquearConclusaoAgricola() throws Exception {
        String token = tokenUsuario("requisitos-zero@agricycle.local");
        var inv = inventario(token, true, true);
        String rev = inv.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + rev + "/ciclos", token, comando(1));
        var doc = documento(ciclo, inv);
        doc.putObject("contextoCarbono").putObject("lucBrluc").set("taxa", objectMapper.valueToTree(medida("0", "tCO2/ha/ano")));
        var item = entrada("Urea", "FERTILIZANTE_MINERAL", "0", "L/ha", "mineral", Map.of("grupo", "UREA", "densidadeKgM3", "0"));
        adicionarEtapa(doc, item);
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 1));
        var requisitos = amonia(ciclo, token).path("requisitos");
        assertThat(requisito(requisitos, "DOSE").path("situacao").asText()).isEqualTo("DISPONIVEL");
        assertThat(requisito(requisitos, "DENSIDADE_MINERAL").path("situacao").asText()).isEqualTo("INVALIDO");
        // A falta do motor continua sendo uma tentativa com erro, não novo bloqueio agrícola.
        postOk(caminho(ciclo) + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caminho(ciclo) + "/resultados", token).get(0);
        assertThat(lote.path("snapshots")).noneSatisfy(s -> assertThat(s.path("motor").asText()).isEqualTo("AMONIA"));
        postOk(caminho(ciclo) + "/reabertura", token, comando(3));
        ((ObjectNode) doc.at("/etapas/0/entradas/0/mineral")).put("densidadeKgM3", "1000");
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 4));
        assertThat(amonia(ciclo, token).path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(amonia(ciclo, token).path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        postOk(caminho(ciclo) + "/conclusao", token, Map.of("versaoEsperada", 5, "revisaoVersaoEsperada", 6, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(caminho(ciclo) + "/resultados", token).get(1).path("snapshots"), "AMONIA");
        assertThat(snapshot.at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("0");
        postOk(caminho(ciclo) + "/reabertura", token, comando(6));
        ((ObjectNode) doc.at("/etapas/0")).put("declaracao", "NAO_OCORREU").putArray("entradas");
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 7));
        assertThat(amonia(ciclo, token).path("aplicabilidade").asText()).isEqualTo("NAO_APLICAVEL");
    }

    @Test
    void mineralManualEReferenciasPreservamEntradasResultadosERecalculoMinimo() throws Exception {
        String token = tokenUsuario("requisitos-equivalencia@agricycle.local");
        var inv = inventario(token, true, true);
        String rev = inv.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + rev + "/ciclos", token, comando(1));
        var doc = documento(ciclo, inv);
        adicionarEtapa(doc, entrada("Mistura comprovada", "FERTILIZANTE_MINERAL", "100", "L/ha", "mineral", Map.of("grupo", "UREA", "densidadeKgM3", "1000",
                "composicaoManual", Map.of("percentualN", "45", "percentualP2o5", "0", "percentualK2o", "0", "fonte", "Laudo da mistura"))));
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 1));
        assertThat(amonia(ciclo, token).path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        postOk(caminho(ciclo) + "/conclusao", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        var lote = getOk(caminho(ciclo) + "/resultados", token).get(0);
        var snapshot = resultadoDoMotor(lote.path("snapshots"), "AMONIA");
        // 100 L/ha * 1000 kg/m³ / 1000 * .45 kg N/kg * .21 = 9.45 kg NH3/ha.
        assertThat(snapshot.at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("9.45");
        assertThat(snapshot.at("/adaptacao/entrada/fertilizantesMinerais/0/percentualN").decimalValue()).isEqualByComparingTo("45");
        assertThat(snapshot.at("/adaptacao/entrada/contexto/phSolo").decimalValue()).isEqualByComparingTo("7.1");
        var comando = Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID());
        var recalculado = postOk(caminho(ciclo) + "/recalculos", token, comando);
        assertThat(postOk(caminho(ciclo) + "/recalculos", token, comando)).isEqualTo(recalculado);
        var depois = getOk(caminho(ciclo) + "/resultados", token);
        assertThat(depois.get(0)).isEqualTo(lote); assertThat(depois.get(1).path("snapshots")).isEmpty();
        var previa = getOk("/api/trabalho/revisoes/" + rev + "/previa", token);
        assertThat(resultadoDoMotor(previa.path("motores"), "AMONIA").path("snapshotAtual").path("adaptacao")).isEqualTo(snapshot.path("adaptacao"));
        assertThat(postResponse(caminho(ciclo) + "/recalculos", token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
    }

    @Test
    void vinhacaManualZeroNaoAcionaPadraoEDensidadeLiquidaEmMassaContinuaObrigatoria() throws Exception {
        String token = tokenUsuario("requisitos-condicoes@agricycle.local");
        var inv = inventario(token, false, false);
        String rev = inv.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + rev + "/ciclos", token, comando(1));
        var doc = documento(ciclo, inv);
        adicionarEtapa(doc, entrada("Vinhaça medida", "VINHACA", "120000", "L/ha", "vinhaca", Map.of("origemTeorN", "MANUAL", "nitrogenioTotalKgNM3", "0", "fonte", "Laudo zero")),
                entrada("Esterco líquido", "FERTILIZANTE_ORGANICO", "1000", "kg/ha", "esterco", Map.of("grupoAnimal", "CATTLE", "tipo", "LIQUID_MANURE", "fatorSazonalPercentual", "101", "densidadeKgM3", "")));
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 1));
        var requisitos = amonia(ciclo, token).path("requisitos");
        assertThat(requisito(requisitos, "N_VINHACA").path("origem").path("valor").asText()).isEqualTo("0");
        assertThat(requisito(requisitos, "N_VINHACA").path("situacao").asText()).isEqualTo("DISPONIVEL");
        assertThat(requisito(requisitos, "DENSIDADE_ESTERCO").path("situacao").asText()).isEqualTo("AUSENTE");
        assertThat(requisito(requisitos, "SAZONAL").path("situacao").asText()).isEqualTo("INVALIDO");
        ((ObjectNode) doc.at("/etapas/0/entradas/1/esterco")).put("densidadeKgM3", "1000").put("fatorSazonalPercentual", "0");
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 2));
        assertThat(amonia(ciclo, token).path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        postOk(caminho(ciclo) + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(caminho(ciclo) + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("0");
        assertThat(snapshot.at("/adaptacao/entrada/vinhacas/0/nitrogenioTotalKgNM3").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void phPorTalhaoEAjusteDeEtapaMantemPrecedenciaDestinosEEquivalenciaTerritorial() throws Exception {
        String token = tokenUsuario("requisitos-ph@agricycle.local");
        var inv = inventario(token, true, true, true);
        String rev = inv.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + rev + "/ciclos", token, comando(1));
        var doc = documento(ciclo, inv);
        var talhoes = inv.at("/revisao/contexto/talhoes");
        var ids = doc.putArray("talhaoIds"); var areas = doc.putArray("areasTalhoes");
        talhoes.forEach(t -> { ids.add(t.path("id")); var a = areas.addObject(); a.set("talhaoId", t.path("id")); a.set("area", objectMapper.valueToTree(medida("1", "ha"))); });
        var etapa = adicionarEtapa(doc);
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "DISTRIBUIDA", "talhaoIds", ids)));
        var recortes = etapa.putArray("recortes");
        for (var t : talhoes) {
            var recorte = recortes.addObject().put("declaracao", "INFORMADO"); recorte.set("talhaoId", t.path("id"));
            recorte.putArray("entradas").add(entrada("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha", "mineral", Map.of("grupo", "UREA")));
        }
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 1));
        var requisitos = amonia(ciclo, token).path("requisitos");
        assertThat(requisitos).filteredOn(r -> r.path("codigo").asText().equals("PH")).hasSize(2).allSatisfy(r -> {
            assertThat(r.path("origem").path("valor").asText()).isEqualTo("7.1");
            assertThat(r.path("origem").path("tipo").asText()).isEqualTo(r.at("/destino/talhaoId").equals(talhoes.get(0).path("id")) ? "AJUSTE_TALHAO" : "AJUSTE_REVISAO");
        });
        etapa.set("solo", objectMapper.valueToTree(Map.of("ph", "0", "fonte", "")));
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 2));
        requisitos = amonia(ciclo, token).path("requisitos");
        assertThat(requisitos).filteredOn(r -> r.path("codigo").asText().equals("PH")).allSatisfy(r -> {
            assertThat(r.path("origem").path("valor").asText()).isEqualTo("0");
            assertThat(r.path("origem").path("tipo").asText()).isEqualTo("AJUSTE_BLOCO");
        });
        assertThat(requisitos).filteredOn(r -> r.path("codigo").asText().equals("FONTE_PH")).allSatisfy(r -> {
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
            assertThat(r.at("/destino/campo").asText()).isEqualTo("solo.fonte");
        });
        etapa.set("solo", objectMapper.valueToTree(Map.of("ph", "7.1", "fonte", "Laudo da etapa")));
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 3));
        assertThat(amonia(ciclo, token).path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        postOk(caminho(ciclo) + "/conclusao", token, Map.of("versaoEsperada", 4, "revisaoVersaoEsperada", 5, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(caminho(ciclo) + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("9.45");
        assertThat(snapshot.path("subexecucoes")).hasSize(2).allSatisfy(s -> {
            assertThat(s.at("/adaptacao/entrada/contexto/phSolo").decimalValue()).isEqualByComparingTo("7.1");
            assertThat(s.at("/resultado/totalKgNh3Talhao").decimalValue()).isEqualByComparingTo("9.45");
        });
    }

    @Test
    void producaoDistribuidaIdentificaCampoEPendenciasDeCadaTalhao() throws Exception {
        String token = tokenUsuario("requisitos-parcelas@agricycle.local");
        var inv = inventario(token, true, true, true);
        String rev = inv.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + rev + "/ciclos", token, comando(1));
        var doc = documento(ciclo, inv);
        ((ObjectNode) doc.path("producao")).put("valor", "");
        var parcelas = doc.putObject("producaoTerritorial").put("modo", "DISTRIBUIDA").putArray("parcelas");
        var ids = doc.putArray("talhaoIds"); var areas = doc.putArray("areasTalhoes");
        var talhoes = inv.at("/revisao/contexto/talhoes");
        for (var t : talhoes) {
            ids.add(t.path("id")); var a = areas.addObject(); a.set("talhaoId", t.path("id")); a.set("area", objectMapper.valueToTree(medida("1", "ha")));
            var p = parcelas.addObject().put("declaracao", "AUSENTE"); p.set("talhaoId", t.path("id")); p.set("quantidade", objectMapper.valueToTree(medida("", "t")));
        }
        ((ObjectNode) parcelas.get(0)).put("declaracao", "INFORMADO");
        adicionarEtapa(doc, entrada("Urea", "FERTILIZANTE_MINERAL", "100", "kg/ha", "mineral", Map.of("grupo", "UREA")));
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 1));
        var requisitos = amonia(ciclo, token).path("requisitos");
        var quantidade = requisito(requisitos, "PRODUCAO_TALHAO");
        assertThat(quantidade.path("situacao").asText()).isEqualTo("AUSENTE");
        assertThat(quantidade.at("/destino/talhaoId")).isEqualTo(talhoes.get(0).path("id"));
        assertThat(quantidade.at("/destino/campo").asText()).isEqualTo("producao");
        var declaracao = requisito(requisitos, "DECLARACAO_PRODUCAO");
        assertThat(declaracao.at("/destino/talhaoId")).isEqualTo(talhoes.get(1).path("id"));
        assertThat(declaracao.at("/destino/campo").asText()).isEqualTo("declaracaoProducao");
        ((ObjectNode) parcelas.get(0).path("quantidade")).put("valor", "6");
        ((ObjectNode) parcelas.get(1)).put("declaracao", "NAO_OCORREU");
        putOk(caminho(ciclo) + "/documento", token, salvar(doc, 2));
        assertThat(amonia(ciclo, token).path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(requisito(amonia(ciclo, token).path("requisitos"), "PRODUCAO_TALHAO").path("id")).isEqualTo(quantidade.path("id"));
        postOk(caminho(ciclo) + "/conclusao", token, Map.of("versaoEsperada", 3, "revisaoVersaoEsperada", 4, "chaveIdempotente", UUID.randomUUID()));
        var snapshot = resultadoDoMotor(getOk(caminho(ciclo) + "/resultados", token).get(0).path("snapshots"), "AMONIA");
        assertThat(snapshot.at("/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("9.45");
    }

    private JsonNode amonia(JsonNode ciclo, String token) throws Exception { return resultadoDoMotor(getOk(caminho(ciclo) + "/requisitos-calculo", token).path("calculos"), "AMONIA"); }
    private JsonNode requisito(JsonNode itens, String codigo) { return java.util.stream.StreamSupport.stream(itens.spliterator(), false).filter(r -> codigo.equals(r.path("codigo").asText())).findFirst().orElseThrow(); }

    private ObjectNode documento(JsonNode ciclo, JsonNode inventario) {
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.put("nome", "Safra").put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31")
                .put("culturaCodigo", inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados").get(0).path("codigo").asText());
        doc.set("area", objectMapper.valueToTree(medida("2", "ha"))); doc.set("producao", objectMapper.valueToTree(medida("6", "t")));
        return doc;
    }
    private ObjectNode entrada(String produto, String tipo, String valor, String unidade, String detalhe, Object dados) {
        var item = objectMapper.createObjectNode().put("id", UUID.randomUUID().toString()).put("produto", produto).put("tipo", tipo).put("declaracao", "INFORMADO");
        item.set("quantidade", objectMapper.valueToTree(medida(valor, unidade))); item.set(detalhe, objectMapper.valueToTree(dados)); return item;
    }
    private ObjectNode adicionarEtapa(ObjectNode doc, JsonNode... entradas) {
        var etapa = doc.withArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of())));
        etapa.set("entradas", objectMapper.valueToTree(entradas)); return etapa;
    }
    private String caminho(JsonNode ciclo) { return "/api/trabalho/ciclos/" + ciclo.path("id").asText(); }
    private Map<String, Object> medida(String valor, String unidade) { return Map.of("valor", valor, "unidade", unidade, "escala", 6); }
    private Map<String, Object> comando(long versao) { return Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()); }
    private Map<String, Object> salvar(JsonNode documento, long versao) { return Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()); }
    private JsonNode inventario(String token, boolean clima, boolean solo) throws Exception {
        return inventario(token, clima, solo, false);
    }
    private JsonNode inventario(String token, boolean clima, boolean solo, boolean talhoes) throws Exception {
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Orientação", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of("nome", "Fazenda",
                "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", talhoes ? List.of(Map.of("nome", "A", "area", "5"), Map.of("nome", "B", "area", "5")) : List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var preparacao = new java.util.HashMap<String, Object>(Map.of("nome", "Inventário", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        if (clima) preparacao.put("condicaoClimatica", "WARM");
        if (solo) preparacao.put("solo", Map.of("ph", "7.1", "fonte", "Laudo do solo"));
        if (talhoes) {
            preparacao.put("modoTerritorial", "COM_TALHOES");
            preparacao.put("talhaoIds", java.util.stream.StreamSupport.stream(fazenda.path("talhoes").spliterator(), false).map(t -> t.path("id").asText()).toList());
            preparacao.put("solosTalhoes", List.of(Map.of("talhaoId", fazenda.at("/talhoes/0/id").asText(), "solo", Map.of("ph", "7.1", "fonte", "Laudo do Talhão"))));
        }
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, preparacao);
    }
}
