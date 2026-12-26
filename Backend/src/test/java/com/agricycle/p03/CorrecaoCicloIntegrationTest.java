package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

class CorrecaoCicloIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate banco;

    @Test
    void avaliacaoSemAssinaturaPreservaCompatibilidadeDaPreviaMasExigeRecalculo() throws Exception {
        var caso = preparar();
        var antes = getOk(caso.previa(), caso.token());
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var lote = historico.get(0);
        ObjectNode avaliacao = resultadoDoMotor(lote.path("avaliacoes"), "AMONIA").deepCopy();
        avaliacao.remove("assinatura");
        // Fixture de lote anterior ao grafo seletivo; observações somente pela interface HTTP.
        banco.update("update avaliacoes_aplicabilidade set dados = ? where lote_id = ? and motor = 'AMONIA'",
                avaliacao.toString(), UUID.fromString(lote.path("id").asText()));
        var legado = getOk(caso.caminho() + "/resultados", caso.token());

        var previa = getOk(caso.previa(), caso.token());
        assertThat(motor(previa, "AMONIA").path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(motor(previa, "AMONIA").path("snapshotAtual")).isEqualTo(motor(antes, "AMONIA").path("snapshotAtual"));
        assertThat(previa.path("contribuicoes")).isEqualTo(antes.path("contribuicoes"));
        var requisitos = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        assertThat(resultadoDoMotor(requisitos.path("calculos"), "AMONIA").path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(legado);

        postOk(caso.previa().replace("/previa", "/sincronizar-calculos"), caso.token(), Map.of());
        var depois = getOk(caso.previa(), caso.token());
        assertThat(motor(depois, "AMONIA").path("snapshotAtual").path("id")).isNotEqualTo(motor(antes, "AMONIA").path("snapshotAtual").path("id"));
        assertThat(depois.path("motores")).noneMatch(m -> m.path("motor").asText().equals("OPERACOES_AGRICOLAS"));
        assertThat(getOk(caso.caminho() + "/resultados", caso.token()).get(0)).isEqualTo(legado.get(0));
    }

    @Test
    void erroRecenteNaoRecuperaSucessoAntigoNosTotaisENemNoReuso() throws Exception {
        var caso = preparar();
        var sucesso = motor(getOk(caso.previa(), caso.token()), "AMONIA").path("snapshotAtual");
        var documento = caso.documento().deepCopy();
        ObjectNode entrada = (ObjectNode) documento.at("/etapas/0/entradas/0");
        entrada.remove("mineral");
        entrada.put("produto", "Esterco incompatível").put("tipo", "FERTILIZANTE_ORGANICO");
        entrada.set("quantidade", objectMapper.valueToTree(medida("1", "t/ha")));
        entrada.set("esterco", objectMapper.valueToTree(Map.of("grupoAnimal", "CATTLE", "tipo", "PULLET_LITTER", "fatorSazonalPercentual", "100")));
        putOk(caso.caminho() + "/documento", caso.token(), salvar(documento, 2));

        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var previa = getOk(caso.previa(), caso.token());
        var amonia = motor(previa, "AMONIA");
        assertThat(amonia.path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(amonia.path("snapshotAtual").path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(amonia.path("snapshotAtual").has("resultado")).isFalse();
        assertThat(amonia.path("ultimoSucessoConhecido")).isEqualTo(sucesso);
        assertThat(previa.path("contribuicoes")).noneSatisfy(c -> assertThat(c.path("motor").asText()).isEqualTo("AMONIA"));
        var requisitos = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        assertThat(resultadoDoMotor(requisitos.path("calculos"), "AMONIA").path("situacaoResultado").asText()).isEqualTo("COM_ERRO");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);

        postOk(caso.previa().replace("/previa", "/sincronizar-calculos"), caso.token(), Map.of());
        var repetido = motor(getOk(caso.previa(), caso.token()), "AMONIA");
        assertThat(repetido.path("snapshotAtual")).isEqualTo(amonia.path("snapshotAtual"));
        assertThat(repetido.path("situacao").asText()).isEqualTo("COM_ERRO");
        assertThat(repetido.path("ultimoSucessoConhecido")).isEqualTo(sucesso);

        var reaberto = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        assertThat(resultadoDoMotor(reaberto.path("calculos"), "AMONIA").path("situacaoResultado").asText()).isEqualTo("COM_ERRO");
        assertThat(resultadoDoMotor(reaberto.path("calculos"), "N2O_AR").path("requisitos"))
                .anySatisfy(r -> assertThat(r.path("motivo").asText()).contains("Última tentativa:").contains("combinação de grupo animal"));
        assertThat(motor(getOk(caso.previa(), caso.token()), "AMONIA").path("ultimoSucessoConhecido")).isEqualTo(sucesso);
    }

    @Test
    void lotePreservaVersoesCompletasDaAdaptacaoUsadaNaAtualidade() throws Exception {
        var caso = preparar();
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        // NO2 também consome a adaptação de Nitrogênio e seu mapeamento canônico.
        assertThat(lote.path("versoesAdaptadores").path("NO2").asText())
                .isEqualTo("ciclo-no2-v1/ciclo-nitrogenio-v2/ciclo-nitrogenio-canonico-v1");
        assertThat(lote.path("versoesAdaptadores").has("OPERACOES_AGRICOLAS")).isFalse();
        assertThat(lote.path("avaliacoes")).hasSize(11);
        for (var avaliacao : lote.path("avaliacoes")) {
            String motor = avaliacao.path("motor").asText();
            assertThat(lote.path("versoesAdaptadores").path(motor))
                    .as("Proveniência da adaptação de %s", motor)
                    .isEqualTo(avaliacao.path("assinatura").path("versaoAdaptador"));
        }
    }

    @Test
    void novaVersaoDoAdaptadorInvalidaConsumidorSemAlterarSnapshotHistorico() throws Exception {
        var caso = preparar();
        var antes = getOk(caso.previa(), caso.token());
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        UUID lote = UUID.fromString(historico.get(0).path("id").asText());
        // Simula a avaliação persistida por uma versão anterior do adaptador.
        var avaliacao = objectMapper.readTree(banco.queryForObject("select dados from avaliacoes_aplicabilidade where lote_id = ? and motor = 'CARBON_UPTAKE'", String.class, lote));
        ((ObjectNode) avaliacao.path("assinatura")).put("versaoAdaptador", "ciclo-carbono-anterior");
        banco.update("update avaliacoes_aplicabilidade set dados = ? where lote_id = ? and motor = 'CARBON_UPTAKE'", avaliacao.toString(), lote);
        assertThat(motor(getOk(caso.previa(), caso.token()), "CARBON_UPTAKE").path("situacao").asText()).isEqualTo("DESATUALIZADO");
        postOk(caso.previa().replace("/previa", "/sincronizar-calculos"), caso.token(), Map.of());
        var depois = getOk(caso.previa(), caso.token());
        assertThat(motor(depois, "CARBON_UPTAKE").path("snapshotAtual").path("id")).isNotEqualTo(motor(antes, "CARBON_UPTAKE").path("snapshotAtual").path("id"));
        assertThat(motor(depois, "AMONIA").path("snapshotAtual")).isEqualTo(motor(antes, "AMONIA").path("snapshotAtual"));
        assertThat(getOk(caso.caminho() + "/resultados", caso.token()).get(0).path("snapshots")).isEqualTo(historico.get(0).path("snapshots"));
    }

    @Test
    void amoniaDesatualizadaRetiraTambemNo2EN2oAteORecalculo() throws Exception {
        var caso = preparar();
        var antes = getOk(caso.previa(), caso.token());
        var lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        // Apenas a avaliação fornecedora está obsoleta. Os consumidores ainda têm assinaturas válidas.
        ObjectNode amonia = resultadoDoMotor(lote.path("avaliacoes"), "AMONIA").deepCopy();
        ((ObjectNode) amonia.path("assinatura")).put("versaoAdaptador", "ciclo-amonia-anterior");
        banco.update("update avaliacoes_aplicabilidade set dados = ? where lote_id = ? and motor = 'AMONIA'",
                amonia.toString(), UUID.fromString(lote.path("id").asText()));

        var previa = getOk(caso.previa(), caso.token());
        var requisitos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        var afetados = Set.of("AMONIA", "NO2", "N2O_AR");
        for (String nome : afetados) {
            assertThat(motor(previa, nome).path("situacao").asText()).as(nome).isEqualTo("DESATUALIZADO");
            assertThat(motor(previa, nome).hasNonNull("snapshotAtual")).as(nome).isFalse();
            assertThat(motor(previa, nome).path("ultimoSucessoConhecido")).as(nome).isEqualTo(motor(antes, nome).path("snapshotAtual"));
            assertThat(resultadoDoMotor(requisitos, nome).path("situacaoResultado").asText()).as(nome).isEqualTo("DESATUALIZADO");
        }
        assertThat(previa.path("contribuicoes")).noneMatch(c -> afetados.contains(c.path("motor").asText()));
        assertThat(previa.path("bloqueiosPublicacao")).anyMatch(b -> "MOTORES_DESATUALIZADOS".equals(b.asText()));
        assertThat(motor(previa, "NITRATE_LEACHING")).isEqualTo(motor(antes, "NITRATE_LEACHING"));
        String revisao = caso.previa().replace("/previa", "");
        var prontidao = getOk(revisao + "/prontidao", caso.token());
        assertThat(prontidao.path("motivosPublicacao")).anyMatch(b -> "MOTORES_DESATUALIZADOS".equals(b.asText()));
        assertThat(postResponse(revisao + "/finalizacao", caso.token(), Map.of("versaoEsperada", prontidao.required("revisaoVersao").asLong(),
                "versoesCiclos", prontidao.required("versoesCiclos"), "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(422);

        postOk(caso.previa().replace("/previa", "/sincronizar-calculos"), caso.token(), Map.of());
        var depois = getOk(caso.previa(), caso.token());
        for (String nome : afetados) {
            assertThat(motor(depois, nome).path("situacao").asText()).as(nome).isEqualTo("ATUAL");
            assertThat(motor(depois, nome).at("/snapshotAtual/id")).as(nome).isNotEqualTo(motor(antes, nome).at("/snapshotAtual/id"));
        }
        assertThat(motor(depois, "NITRATE_LEACHING").path("snapshotAtual")).isEqualTo(motor(antes, "NITRATE_LEACHING").path("snapshotAtual"));
        conferirDependenciasAtuais(depois);
    }

    @Test
    void sincronizacaoSemMudancaNaoCriaLote() throws Exception {
        var caso = preparar();
        // Avaliações de não aplicabilidade sem invocação são parte do estado persistente da revisão.
        var registros = banco.queryForList("select lote_id, motor, dados from avaliacoes_aplicabilidade");
        for (var registro : registros) {
            ObjectNode avaliacao = (ObjectNode) objectMapper.readTree((String) registro.get("dados"));
            if (!"ATUAL".equals(avaliacao.path("situacao").asText())) {
                avaliacao.put("situacao", "NAO_APLICAVEL");
                banco.update("update avaliacoes_aplicabilidade set dados = ? where lote_id = ? and motor = ?", avaliacao.toString(), registro.get("lote_id"), registro.get("motor"));
            }
        }
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        postOk(caso.previa().replace("/previa", "/sincronizar-calculos"), caso.token(), Map.of());
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
    }

    @Test
    void projecoesCompostasUsamParcelasAtuaisSemReexecutarBiomassaIndependente() throws Exception {
        var caso = preparar(true);
        var antes = getOk(caso.previa(), caso.token());
        var biomassa = motor(antes, "BIOMASSA_QUEIMADA").path("snapshotAtual");
        assertThat(biomassa.path("id").asText()).isNotBlank();
        var documento = caso.documento().deepCopy();
        ((ObjectNode) documento.path("etapas").get(0).path("entradas").get(0).path("quantidade")).put("valor", "200");
        putOk(caso.caminho() + "/documento", caso.token(), salvar(documento, 2));
        var depois = getOk(caso.previa(), caso.token());
        assertThat(motor(depois, "BIOMASSA_QUEIMADA").path("snapshotAtual")).isEqualTo(biomassa);
        var composicao = motor(depois, "BIOMASSA_QUEIMADA").path("composicoesLegadas").path("D798");
        assertThat(composicao.path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(composicao.path("componentes").get(0).path("snapshotId")).isEqualTo(motor(depois, "NO2").path("snapshotAtual").path("id"));
        assertThat(composicao).isNotEqualTo(biomassa.path("adaptacao").path("composicoesLegadas").path("D798"));
        ((ObjectNode) documento.path("queima").path("consolidada").path("massaCombustivelKgHa")).put("valor", "2000");
        putOk(caso.caminho() + "/documento", caso.token(), salvar(documento, 3));
        var finalizado = getOk(caso.previa(), caso.token());
        for (String independente : List.of("NO2", "NITRATE_LEACHING", "N2O_AR"))
            assertThat(motor(finalizado, independente).path("snapshotAtual")).as(independente).isEqualTo(motor(depois, independente).path("snapshotAtual"));
        assertThat(motor(finalizado, "BIOMASSA_QUEIMADA").path("composicoesLegadas").path("D798").path("situacao").asText()).isEqualTo("ATUAL");
    }
    @Test
    void revisaoOficialPermaneceImutavelQuandoCatalogoAtualMuda() throws Exception {
        var caso = preparar();
        UUID revisao = UUID.fromString(caso.inventario().path("revisao").path("id").asText());
        // Fixture de Revisão oficial: a publicação pertence a outro ticket.
        banco.update("update revisoes set estado = 'FINALIZADA', rascunho_do_inventario = null where id = ?", revisao);
        banco.update("update inventarios set rascunho_ativo_id = null, revisao_oficial_id = ? where id = ?", revisao, UUID.fromString(caso.inventario().path("id").asText()));
        var antes = getOk(caso.previa(), caso.token());
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        banco.update("update culturas set perfil_fcr = null where perfil_fcr = 'SOYBEANS'");
        banco.update("update culturas set perfil_fcr = 'SOYBEANS' where codigo = 'maize'");
        String contexto = caso.previa().replace("/previa", "/atualizacoes-contexto");
        var comparacao = getOk(contexto, caso.token());
        assertThat(getOk(contexto, tokenAdmin()).path("comparacao")).isEqualTo(comparacao.path("comparacao"));
        assertThat(postResponse(contexto, caso.token(), adocao(comparacao)).getStatusCode().value()).isEqualTo(409);
        assertThat(postResponse(caso.previa().replace("/previa", "/sincronizar-calculos"), caso.token(), Map.of()).getStatusCode().value()).isEqualTo(409);
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 2)).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caso.previa(), caso.token())).isEqualTo(antes);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
    }
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void corrigirIrrigacaoPreservaAmoniaENo2ERefazDependentesDoNitrato(boolean pelosInsumos) throws Exception {
        var caso = preparar();
        var antes = getOk(caso.previa(), caso.token());
        var documento = caso.documento().deepCopy();
        if (pelosInsumos) {
            documento.withArray("etapas").add(objectMapper.valueToTree(Map.of("id", UUID.randomUUID(), "tipo", "IRRIGACAO",
                    "nome", "Irrigação", "declaracao", "INFORMADO", "fonte", Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of()),
                    "entradas", List.of(Map.of("id", UUID.randomUUID(), "produto", "Água de rio", "tipo", "AGUA",
                            "declaracao", "INFORMADO", "quantidade", medida("1000", "m3/ha"))))));
        } else {
            ((ObjectNode) documento.at("/contextoAmbiental/irrigacaoMmAno")).put("valor", "100");
        }
        putOk(caso.caminho() + "/documento", caso.token(), salvar(documento, 2));
        var depois = getOk(caso.previa(), caso.token());
        for (String independente : List.of("AMONIA", "NO2", "CARBON_UPTAKE"))
            assertThat(motor(depois, independente).path("snapshotAtual")).as(independente).isEqualTo(motor(antes, independente).path("snapshotAtual"));
        for (String dependente : List.of("NITRATE_LEACHING", "N2O_AR"))
            assertThat(motor(depois, dependente).path("snapshotAtual").path("id")).as(dependente).isNotEqualTo(motor(antes, dependente).path("snapshotAtual").path("id"));
    }

    @Test
    void novoCatalogoInvalidaSomenteConsumidoresDepoisDaAdocao() throws Exception {
        var caso = preparar();
        var antes = getOk(caso.previa(), caso.token());
        // Simula uma nova publicação do catálogo na borda persistente; o cenário é exercitado pela API.
        banco.update("update culturas set perfil_fcr = null where perfil_fcr = 'SOYBEANS'");
        banco.update("update culturas set perfil_fcr = 'SOYBEANS' where codigo = 'maize'");
        assertThat(getOk(caso.previa(), caso.token())).isEqualTo(antes);
        String contexto = caso.previa().replace("/previa", "/atualizacoes-contexto");
        var comparacao = getOk(contexto, caso.token());
        postOk(contexto, caso.token(), adocao(comparacao));
        var atual = getOk(caso.previa(), caso.token());
        assertThat(motor(atual, "AMONIA").path("snapshotAtual")).isEqualTo(motor(antes, "AMONIA").path("snapshotAtual"));
        assertThat(motor(atual, "CARBON_UPTAKE").path("snapshotAtual").path("id")).isNotEqualTo(motor(antes, "CARBON_UPTAKE").path("snapshotAtual").path("id"));
    }

    @Test
    void adocaoQueRompeAreaReabreCicloEPreservaOsSnapshots() throws Exception {
        var caso = preparar();
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        banco.update("update fazendas_trabalho set area_produtiva = 1 where id = ?", UUID.fromString(caso.inventario().path("fazendaId").asText()));
        String contexto = caso.previa().replace("/previa", "/atualizacoes-contexto");
        var comparacao = getOk(contexto, caso.token());
        assertThat(comparacao.path("ciclosReabertura")).hasSize(1);
        postOk(contexto, caso.token(), adocao(comparacao));
        assertThat(getOk(caso.caminho(), caso.token()).path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(getOk(caso.previa(), caso.token()).path("contribuicoes")).isEmpty();
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
    }
    @Test
    void correcaoDaDoseReexecutaConsumidoresEPreservaCarbonoIndependente() throws Exception {
        var caso = preparar();
        var antes = getOk(caso.previa(), caso.token());
        var loteOriginal = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        var carbono = motor(antes, "CARBON_UPTAKE").path("snapshotAtual");
        var documento = caso.documento().deepCopy();
        ((ObjectNode) documento.path("etapas").get(0).path("entradas").get(0).path("quantidade")).put("valor", "200");
        putOk(caso.caminho() + "/documento", caso.token(), salvar(documento, 2));

        var afetados = List.of("AMONIA", "NO2", "NITRATE_LEACHING", "N2O_AR", "CO2_FOSSIL");
        var requisitos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String nome : afetados)
            assertThat(resultadoDoMotor(requisitos, nome).path("situacaoResultado").asText()).as(nome).isEqualTo("ATUAL");
        assertThat(resultadoDoMotor(requisitos, "METAIS_PESADOS").path("situacaoResultado").asText()).isEqualTo("PENDENTE");
        assertThat(resultadoDoMotor(requisitos, "CARBON_UPTAKE").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        var depois = getOk(caso.previa(), caso.token());
        assertThat(motor(depois, "CARBON_UPTAKE").path("snapshotAtual")).isEqualTo(carbono);
        for (String nome : afetados) {
            var idAtual = motor(depois, nome).at("/snapshotAtual/id");
            assertThat(motor(depois, nome).path("situacao").asText()).as(nome).isEqualTo("ATUAL");
            assertThat(idAtual).as(nome).isNotEqualTo(motor(antes, nome).at("/snapshotAtual/id"));
            assertThat(resultadoDoMotor(depois.path("contribuicoes"), nome).path("snapshotId")).as(nome).isEqualTo(idAtual);
        }
        assertThat(resultadoDoMotor(antes.path("contribuicoes"), "AMONIA").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("18.9");
        assertThat(resultadoDoMotor(depois.path("contribuicoes"), "AMONIA").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("37.8");
        assertThat(resultadoDoMotor(depois.path("contribuicoes"), "CO2_FOSSIL").path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("293.333333");
        assertThat(motor(depois, "AMONIA").path("snapshotAtual").path("resultado").path("totalKgNh3Ha").decimalValue()).isEqualByComparingTo("18.900000");
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        assertThat(historico.get(0)).isEqualTo(loteOriginal);
        assertThat(historico.get(1).path("snapshots")).noneSatisfy(s -> assertThat(s.path("motor").asText()).isEqualTo("OPERACOES_AGRICOLAS"));
        conferirDependenciasAtuais(depois);
    }

    private void conferirDependenciasAtuais(JsonNode previa) {
        for (String consumidor : List.of("NO2", "N2O_AR")) {
            assertThat(resultadoDoMotor(motor(previa, consumidor).path("dependencias"), "AMONIA").path("snapshotId"))
                    .as(consumidor).isEqualTo(motor(previa, "AMONIA").at("/snapshotAtual/id"));
        }
        assertThat(resultadoDoMotor(motor(previa, "N2O_AR").path("dependencias"), "NITRATE_LEACHING").path("snapshotId"))
                .isEqualTo(motor(previa, "NITRATE_LEACHING").at("/snapshotAtual/id"));
    }

    @Test
    void recalculoTemRollbackIntegralERejeitaVersoesConcorrentes() throws Exception {
        var caso = preparar();
        var antes = getOk(caso.caminho() + "/resultados", caso.token());
        var documento = caso.documento().deepCopy();
        ((ObjectNode) documento.at("/etapas/0/entradas/0/quantidade")).put("valor", "200");
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), salvar(documento, 1)).getStatusCode().value()).isEqualTo(409);
        String sincronizar = caso.previa().replace("/previa", "/sincronizar-calculos");
        assertThat(postResponse(sincronizar, tokenAdmin(), Map.of()).getStatusCode().value()).isEqualTo(403);
        var outro = tokenUsuario("outro-correcao-" + UUID.randomUUID() + "@agricycle.local");
        assertThat(postResponse(sincronizar, outro, Map.of()).getStatusCode().value()).isEqualTo(404);
        var comando = salvar(documento, 2);
        UUID cicloDaFixture = UUID.fromString(caso.caminho().substring(caso.caminho().lastIndexOf('/') + 1));
        banco.execute("ALTER TABLE auditoria_trabalho ADD CONSTRAINT falha_recalculo CHECK (acao <> 'CALCULO_AUTOMATICO' OR versao_posterior < 3 OR agregado_id <> '" + cicloDaFixture + "')");
        try { assertThat(putResponse(caso.caminho() + "/documento", caso.token(), comando).getStatusCode().value()).isEqualTo(500); }
        finally { banco.execute("ALTER TABLE auditoria_trabalho DROP CONSTRAINT falha_recalculo"); }
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(antes);
        assertThat(getOk(caso.caminho(), caso.token()).path("versao").asInt()).isEqualTo(2);
        putOk(caso.caminho() + "/documento", caso.token(), comando);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).hasSize(2);
    }
    @Test
    void migracaoAceitaRascunhoIncompletoEMantemDadosAnteriores() throws Exception {
        var caso = preparar();
        var legado = caso.documento().deepCopy().put("schemaVersao", 2);
        var ambiente = (ObjectNode) legado.path("contextoAmbiental");
        ((ObjectNode) ambiente.path("areaQueimadaHa")).put("valor", "-");
        ambiente.put("tipoResiduoQueimado", "texto ainda não classificado");
        UUID id = UUID.fromString(caso.caminho().substring(caso.caminho().lastIndexOf('/') + 1));
        banco.update("update documentos_ciclo set schema_versao = 2, documento = ? where ciclo_id = ? and versao = 2", legado.toString(), id);
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), comando(2));
        assertThat(migrado.path("documento").path("queima").path("consolidada").path("areaQueimadaHa").path("valor").asText()).isEqualTo("-");
        assertThat(migrado.path("pendencias")).isNotEmpty();
        assertThat(putOk(caso.caminho() + "/documento", caso.token(), salvar(migrado.path("documento"), 3)).path("versao").asInt()).isEqualTo(4);
        assertThat(objectMapper.readTree(banco.queryForObject("select documento from documentos_ciclo where ciclo_id = ? and versao = 2", String.class, id))).isEqualTo(legado);
    }

    @Test
    void documentoAntigoExigeMigracaoExplicitaSemReescreverHistorico() throws Exception {
        var caso = preparar();
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        // Fixture de uma base anterior: somente o documento corrente é legado; observações seguem pela API.
        var legado = caso.documento().deepCopy().put("schemaVersao", 2);
        ((ObjectNode) legado.path("contextoAmbiental").path("areaQueimadaHa")).put("valor", "1");
        ((ObjectNode) legado.path("contextoAmbiental")).put("tipoResiduoQueimado", "Maize residues");
        UUID id = UUID.fromString(caso.caminho().substring(caso.caminho().lastIndexOf('/') + 1));
        banco.update("update documentos_ciclo set schema_versao = 2, documento = ? where ciclo_id = ? and versao = 2", legado.toString(), id);
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), salvar(legado, 2)).getStatusCode().value()).isEqualTo(409);
        var comando = comando(2);
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), comando);
        assertThat(migrado.path("documento").path("schemaVersao").asInt()).isEqualTo(11);
        assertThat(migrado.path("documento").path("etapas")).isEqualTo(legado.path("etapas"));
        assertThat(migrado.path("documento").path("queima").path("consolidada").path("areaQueimadaHa")).isEqualTo(legado.path("contextoAmbiental").path("areaQueimadaHa"));
        assertThat(migrado.path("documento").path("queima").path("consolidada").path("tipoResiduo").asText()).isEqualTo("MAIZE_RESIDUES");
        assertThat(migrado.path("pendencias")).anySatisfy(p -> assertThat(p.path("campo").asText()).contains("queima"));
        assertThat(migrado.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), comando)).isEqualTo(migrado);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
        assertThat(putOk(caso.caminho() + "/documento", caso.token(), salvar(migrado.path("documento"), 3)).path("versao").asInt()).isEqualTo(4);
    }
    @Test
    void contextoExigeComparacaoAtualEPreservaSnapshotsNaAdocao() throws Exception {
        var caso = preparar();
        String fazenda = "/api/trabalho/fazendas/" + caso.inventario().path("fazendaId").asText();
        String contexto = caso.previa().replace("/previa", "/atualizacoes-contexto");
        var comparacaoAnterior = getOk(contexto, caso.token());
        var cadastro = getOk(fazenda, caso.token());
        var arquivado = postOk(fazenda + "/arquivamento", caso.token(), Map.of("versaoEsperada", cadastro.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID(), "arquivado", true));
        postOk(fazenda + "/arquivamento", caso.token(), Map.of("versaoEsperada", arquivado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID(), "arquivado", false, "novoNome", "Fazenda atualizada"));
        assertThat(postResponse(contexto, caso.token(), adocao(comparacaoAnterior)).getStatusCode().value()).isEqualTo(409);
        var comparacao = getOk(contexto, caso.token());
        assertThat(comparacao.path("anterior").path("fazenda").path("nome").asText()).isEqualTo("Fazenda");
        assertThat(comparacao.path("proposto").path("fazenda").path("nome").asText()).isEqualTo("Fazenda atualizada");
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var comando = adocao(comparacao);
        var adotado = postOk(contexto, caso.token(), comando);
        assertThat(postOk(contexto, caso.token(), comando)).isEqualTo(adotado);
        assertThat(adotado.path("contexto").path("fazenda").path("nome").asText()).isEqualTo("Fazenda atualizada");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
        assertThat(motor(getOk(caso.previa(), caso.token()), "AMONIA").path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(postResponse(contexto, tokenAdmin(), adocao(comparacao)).getStatusCode().value()).isEqualTo(403);
    }
    private Map<String, Object> adocao(JsonNode comparacao) { return Map.of("versaoEsperada", comparacao.path("versaoEsperada").asLong(), "comparacao", comparacao.path("comparacao").asText(), "chaveIdempotente", UUID.randomUUID()); }
    @Test
    void recalculoPreservaConcluidoESnapshotsIndependentesAtuais() throws Exception {
        var caso = preparar();
        var antes = getOk(caso.caminho() + "/resultados", caso.token());
        var documento = caso.documento().deepCopy();
        documento.put("nome", "Outro nome");
        var comando = salvar(documento, 2);
        var recalculado = putOk(caso.caminho() + "/documento", caso.token(), comando);
        assertThat(recalculado.path("estado").asText()).isEqualTo("CONCLUIDO");
        assertThat(putOk(caso.caminho() + "/documento", caso.token(), comando)).isEqualTo(recalculado);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(antes);
        var previa = getOk(caso.previa(), caso.token());
        assertThat(motor(previa, "AMONIA").path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(motor(previa, "AMONIA").path("snapshotAtual").path("resultado").path("totalKgNh3Ha").decimalValue()).isEqualByComparingTo("9.450000");
        assertThat(previa.path("contribuicoes")).filteredOn(c -> "AMONIA".equals(c.path("motor").asText())).hasSize(1);
    }
    @Test
    void edicaoIncompletaRetiraContribuicoesPreservaHistoricoEExigeVersao() throws Exception {
        var caso = preparar();
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        assertThat(postResponse(caso.caminho() + "/descarte", caso.token(), comando(3)).getStatusCode().value()).isEqualTo(409);
        var incompleto = caso.documento().deepCopy();
        ((ObjectNode) incompleto.at("/etapas/0/entradas/0/quantidade")).put("valor", "");
        var comando = salvar(incompleto, 2);
        var reaberto = putOk(caso.caminho() + "/documento", caso.token(), comando);
        assertThat(reaberto.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(putOk(caso.caminho() + "/documento", caso.token(), comando)).isEqualTo(reaberto);
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 2)).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
        var previa = getOk(caso.previa(), caso.token());
        assertThat(previa.path("contribuicoes")).isEmpty();
        assertThat(motor(previa, "AMONIA").path("situacao").asText()).isEqualTo("DESATUALIZADO");
        assertThat(previa.path("historicoResultadosExcluidos")).isNotEmpty();
        var descartado = postOk(caso.caminho() + "/descarte", caso.token(), comando(3));
        assertThat(descartado.path("estado").asText()).isEqualTo("DESCARTADO");
        assertThat(postOk(caso.caminho() + "/restauracao", caso.token(), comando(4)).path("estado").asText()).isEqualTo("RASCUNHO");
        var restaurado = putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 5));
        assertThat(restaurado.path("estado").asText()).isEqualTo("CONCLUIDO");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
        assertThat(getOk(caso.previa(), caso.token()).path("contribuicoes")).isNotEmpty();
    }

    @Test
    void restauraApenasDescartadosEReutilizaResultadoAtual() throws Exception {
        var caso = preparar();
        var antes = getOk(caso.caminho() + "/resultados", caso.token());
        assertThat(postResponse(caso.caminho() + "/restauracao", caso.token(), comando(2)).getStatusCode().value()).isEqualTo(409);
        var descartado = postOk(caso.caminho() + "/descarte", caso.token(), comando(2));
        assertThat(descartado.path("estado").asText()).isEqualTo("DESCARTADO");
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 3)).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caso.previa(), caso.token()).path("contribuicoes")).isEmpty();
        var restaurado = postOk(caso.caminho() + "/restauracao", caso.token(), comando(3));
        assertThat(restaurado.path("estado").asText()).isEqualTo("CONCLUIDO");
        assertThat(getOk(caso.previa(), caso.token()).path("contribuicoes")).isNotEmpty();
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(antes);
    }

    @Test
    void sincronizaRascunhoValidoLegadoUmaVezSemFinalizar() throws Exception {
        var caso = preparar();
        var id = UUID.fromString(getOk(caso.caminho(), caso.token()).path("id").asText());
        var documento = caso.documento().deepCopy();
        ((ObjectNode) documento.at("/etapas/0/entradas/0/quantidade")).put("valor", "200");
        // Representa um rascunho válido que, no fluxo antigo, aguardava confirmação manual.
        banco.update("update ciclos set estado = 'RASCUNHO' where id = ?", id);
        banco.update("update documentos_ciclo set documento = ? where ciclo_id = ? and versao = 2", documento.toString(), id);
        String sincronizar = caso.previa().replace("/previa", "/sincronizar-calculos");
        var versao = postOk(sincronizar, caso.token(), Map.of());
        assertThat(versao.asLong()).isEqualTo(4);
        assertThat(postOk(sincronizar, caso.token(), Map.of())).isEqualTo(versao);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).hasSize(2);
        assertThat(motor(getOk(caso.previa(), caso.token()), "AMONIA").at("/snapshotAtual/resultado/totalKgNh3Ha").decimalValue()).isEqualByComparingTo("18.9");
        assertThat(getOk(caso.previa().replace("/previa", ""), caso.token()).path("estado").asText()).isEqualTo("RASCUNHO");
    }

    private Caso preparar() throws Exception { return preparar(false); }
    private Caso preparar(boolean queima) throws Exception {
        String token = tokenUsuario("correcao-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Correções", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "Inventário", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(),
                        "condicaoClimatica", "WARM", "solo", Map.of("ph", "7.1", "fonte", "Laudo"), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("nome", "Safra").put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31")
                .put("culturaCodigo", "maize");
        documento.set("area", objectMapper.valueToTree(medida("2", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("6", "t")));
        var ambiente = documento.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA").put("tipoSoloOrganico", "SELECT");
        var origens = ambiente.putObject("origens").put("baseProducao", "Pesagem").put("tipoSoloOrganico", "Laudo");
        for (String[] dado : List.of(new String[]{"irrigacaoMmAno", "0", "mm/ano"}, new String[]{"profundidadeRaizM", "1", "m"},
                new String[]{"nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha"}, new String[]{"nitrogenioPastejoCppKgN", "0", "kg N"},
                new String[]{"nitrogenioPastejoSoKgN", "0", "kg N"}, new String[]{"fracaoResiduosRemovida", "0", "fracao"},
                new String[]{"areaQueimadaHa", "0", "ha"}, new String[]{"fracaoAreaRenovadaAnualmente", "1", "fracao"},
                new String[]{"perdaCarbonoSoloTC", "0", "t C"}, new String[]{"relacaoCnMateriaOrganicaSolo", "15", "C/N"}, new String[]{"areaSoloOrganicoHa", "0", "ha"})) {
            ambiente.set(dado[0], objectMapper.valueToTree(medida(dado[1], dado[2]))); origens.put(dado[0], "Laudo independente");
        }
        documento.putArray("etapas").add(objectMapper.valueToTree(Map.of("id", UUID.randomUUID(), "tipo", "FERTILIZACAO_BASE", "nome", "Adubação",
                "declaracao", "INFORMADO", "fonte", Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of()), "entradas", List.of(Map.of("id", UUID.randomUUID(),
                        "produto", "Urea", "tipo", "FERTILIZANTE_MINERAL", "declaracao", "INFORMADO", "quantidade", medida("100", "kg/ha"), "mineral", Map.of("grupo", "UREA"))))));
        if (queima) {
            ambiente.remove("areaQueimadaHa"); origens.remove("areaQueimadaHa");
            documento.set("queima", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "recortes", List.of(), "consolidada",
                    Map.of("id", UUID.randomUUID(), "declaracao", "INFORMADO", "areaQueimadaHa", medida("1", "ha"),
                            "massaCombustivelKgHa", medida("1000", "kg/ha"), "tipoResiduo", "MAIZE_RESIDUES", "categoriaFatorEmissao", "AGRICULTURAL_RESIDUES", "fonte", "Caderno de campo"))));
        }
        putOk(caminho + "/documento", token, salvar(documento, 1));
        return new Caso(token, caminho, "/api/trabalho/revisoes/" + revisao + "/previa", inventario, documento);
    }
    private JsonNode motor(JsonNode previa, String motor) { for (var m : previa.path("motores")) if (motor.equals(m.path("motor").asText())) return m; throw new AssertionError(motor); }
    private Map<String, Object> medida(String valor, String unidade) { return Map.of("valor", valor, "unidade", unidade, "escala", 6); }
    private Map<String, Object> comando(long versao) { return Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()); }
    private Map<String, Object> salvar(JsonNode documento, long versao) { return Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()); }
    private record Caso(String token, String caminho, String previa, JsonNode inventario, ObjectNode documento) { }
}
