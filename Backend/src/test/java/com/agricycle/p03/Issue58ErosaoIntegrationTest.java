package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

/** HTTP público em H2. Literais de MotorFosforoAguaTest e do cenário bibliográfico de metais. */
class Issue58ErosaoIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate banco;
    @Test
    void necessarioSeparadoConservaAjusteDesligadoEFonteSemContornarPendencia() throws Exception {
        var caso = preparar(false); configurarMetais(caso);
        var dados = bloco(caso); controlar(dados, false, "kErodibilidade");
        dados.set("kErodibilidade", medida("0.02", "t h/MJ/mm"));
        dados.putObject("origens").put("kErodibilidade", "Laudo antigo K");
        dados.putObject("dadosNecessarios").set("kErodibilidade", medida("0.03", "t h/MJ/mm"));
        salvar(caso);
        var contexto = (ObjectNode) getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token()).path("contexto");
        var incompleto = contexto.deepCopy(); ((ObjectNode) incompleto.path("fatoresRegionais")).remove("erodibilityFactor");
        banco.update("update revisoes set contexto = ? where id = ?", incompleto.toString(), UUID.fromString(caso.revisaoId()));
        var salvo = getOk(caso.caminho(), caso.token());
        assertThat(salvo.at("/documento/erosao/consolidada/dadosNecessarios/kErodibilidade/valor").asText()).isEqualTo("0.03");
        assertThat(salvo.at("/documento/erosao/consolidada/kErodibilidade/valor").asText()).isEqualTo("0.02");
        for (String motor : List.of("FOSFORO_AGUA", "METAIS_PESADOS")) {
            var requisitos = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), motor).path("requisitos");
            assertThat(requisitos).anySatisfy(r -> {
                assertThat(r.path("codigo").asText()).isEqualTo("EROSAO_kErodibilidade");
                assertThat(r.at("/origem/tipo").asText()).isEqualTo("DADO_NECESSARIO");
                assertThat(r.at("/origem/valor").asText()).isEqualTo("0.03");
                assertThat(r.at("/origem/fonte").asText()).doesNotContain("Laudo antigo K");
            });
        }
        var lote = concluir(caso);
        assertThat(resultadoDoMotor(lote.path("snapshots"), "FOSFORO_AGUA").at("/adaptacao/recortes/0/entrada/kErodibilidade").decimalValue()).isEqualByComparingTo("0.03");
        var atual = getOk(caso.caminho(), caso.token()); postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        dados.withObject("kErodibilidade").put("valor", "0.025"); salvar(caso); assertSituacoes(caso, "ATUAL", "ATUAL");
        dados.withObject("/dadosNecessarios/kErodibilidade").put("valor", "0.04"); salvar(caso); assertSituacoes(caso, "DESATUALIZADO", "DESATUALIZADO");
        dados.withObject("kErodibilidade").put("valor", "0.02"); dados.withObject("/dadosNecessarios/kErodibilidade").put("valor", "0.03"); salvar(caso); assertSituacoes(caso, "ATUAL", "ATUAL");
        controlar(dados, true, "kErodibilidade"); salvar(caso);
        assertThat(resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA").path("requisitos"))
                .anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("EROSAO_kErodibilidade"); assertThat(r.at("/origem/valor").asText()).isEqualTo("0.02"); assertThat(r.at("/origem/fonte").asText()).isEqualTo("Laudo antigo K"); });
        dados.withObject("kErodibilidade").put("valor", ""); salvar(caso);
        for (String motor : List.of("FOSFORO_AGUA", "METAIS_PESADOS")) assertThat(resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), motor).path("situacaoDados").asText()).isEqualTo("PENDENTES");
        controlar(dados, false, "kErodibilidade"); salvar(caso);
        banco.update("update revisoes set contexto = ? where id = ?", contexto.toString(), UUID.fromString(caso.revisaoId()));
        assertThat(resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA").path("requisitos"))
                .anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("EROSAO_kErodibilidade"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("REGIONAL_CONGELADO"); });
        assertThat(getOk(caso.caminho(), caso.token()).at("/documento/erosao/consolidada/dadosNecessarios/kErodibilidade/valor").asText()).isEqualTo("0.03");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).hasSize(1);
    }
    @Test
    void calculaPorReferenciasCongeladasSemBlocoNemConfirmacaoRegional() throws Exception {
        var caso = preparar(false);
        salvar(caso);
        var antes = getOk(caso.caminho(), caso.token());
        var p = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA");
        assertThat(p.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(p.path("requisitos")).noneMatch(r -> r.path("codigo").asText().contains("FONTE_EROSAO") || r.path("codigo").asText().contains("CONFIRMACAO"));
        assertThat(getOk(caso.caminho(), caso.token())).isEqualTo(antes);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
        var lote = concluir(caso);
        var snapshot = resultadoDoMotor(lote.path("snapshots"), "FOSFORO_AGUA");
        assertThat(snapshot.path("resultado").path("soloErodidoKgHaAno").decimalValue()).isEqualByComparingTo("246.886241");
        assertThat(snapshot.path("resultado").path("fosforoAguaKgPHaAno").decimalValue()).isEqualByComparingTo("0.050513");
        assertThat(snapshot.path("documento").has("erosao")).isFalse();
    }
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"kErodibilidade,erodibilityFactor,t h/MJ/mm", "lsDeclividade,slopeFactor,fracao", "c1FatorCultura,cropFactor,fracao", "c2FatorPreparoSolo,tillageFactor,fracao", "rErosividade,erosivityFactor,MJ mm/ha/h/ano"})
    void fatoresRegionaisGuardamNecessarioEAjustePorTalhaoERejeitamClienteAnterior(String campo, String regional, String unidade) throws Exception {
        var caso = preparar(true);
        var recortes = caso.documento().putObject("erosao").put("modo", "DISTRIBUIDA").putArray("recortes");
        ObjectNode primeiro = null;
        for (var talhao : caso.documento().path("talhaoIds")) {
            var dados = recortes.addObject().put("talhaoId", talhao.asText()).putObject("dados");
            controlar(dados, false, campo); dados.set(campo, medida("0.02", unidade));
            dados.putObject("origens").put(campo, "Fonte do ajuste anterior");
            dados.putObject("dadosNecessarios").set(campo, medida("0.03", unidade));
            if (primeiro == null) primeiro = dados;
        }
        salvar(caso);
        var contexto = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token()).path("contexto").deepCopy();
        ((ObjectNode) contexto.path("fatoresRegionais")).remove(regional);
        banco.update("update revisoes set contexto = ? where id = ?", contexto.toString(), UUID.fromString(caso.revisaoId()));
        var salvo = getOk(caso.caminho(), caso.token());
        var requisitos = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA").path("requisitos");
        assertThat(requisitos).filteredOn(r -> ("EROSAO_" + campo).equals(r.path("codigo").asText())).hasSize(2)
                .allSatisfy(r -> { assertThat(r.at("/origem/valor").asText()).isEqualTo("0.03"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("DADO_NECESSARIO"); });
        var cliente = caso.documento().deepCopy(); ((ObjectNode) cliente.at("/erosao/recortes/0/dados")).remove("dadosNecessarios");
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), Map.of("documento", cliente, "versaoEsperada", salvo.path("versao").asLong(), "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caso.caminho(), caso.token())).isEqualTo(salvo);
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", salvo.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        assertThat(migrado.at("/documento/erosao")).isEqualTo(salvo.at("/documento/erosao"));
        controlar(primeiro, true, campo); salvar(caso);
        assertThat(resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA").path("requisitos"))
                .filteredOn(r -> ("EROSAO_" + campo).equals(r.path("codigo").asText())).extracting(r -> r.at("/origem/valor").asText()).containsExactly("0.02", "0.03");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @Test
    void migracaoDoMarcadorNecessarioAntigoPreservaNumeroCompartilhadoEFontes() throws Exception {
        var caso = preparar(false); var dados = bloco(caso); controlar(dados, false, "kErodibilidade");
        dados.set("kErodibilidade", medida("0.03", "t h/MJ/mm")); dados.putArray("camposNecessarios").add("kErodibilidade");
        dados.putObject("origens").put("kErodibilidade", "Fonte histórica compartilhada"); salvar(caso);
        var atual = getOk(caso.caminho(), caso.token()); var comando = Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID());
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), comando);
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), comando)).isEqualTo(migrado);
        assertThat(migrado.at("/documento/erosao/consolidada/kErodibilidade")).isEqualTo(dados.path("kErodibilidade"));
        assertThat(migrado.at("/documento/erosao/consolidada/dadosNecessarios/kErodibilidade")).isEqualTo(dados.path("kErodibilidade"));
        assertThat(migrado.at("/documento/erosao/consolidada/origens")).isEqualTo(dados.path("origens"));
        assertThat(migrado.at("/documento/erosao/consolidada/personalizacao/ativo").asBoolean()).isFalse();
        assertThat(migrado.at("/documento/erosao/consolidada/personalizacao/campos")).isEqualTo(dados.at("/personalizacao/campos"));
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }
    @Test
    void clienteAnteriorNaoApagaNecessarioMesmoSemControlePersonalizado() throws Exception {
        var caso = preparar(false); var dados = bloco(caso);
        dados.putObject("dadosNecessarios").set("kErodibilidade", medida("0.03", "t h/MJ/mm")); salvar(caso);
        var salvo = getOk(caso.caminho(), caso.token());
        var cliente = caso.documento().deepCopy(); ((ObjectNode) cliente.at("/erosao/consolidada")).remove("dadosNecessarios");
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), Map.of("documento", cliente, "versaoEsperada", salvo.path("versao").asLong(), "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caso.caminho(), caso.token())).isEqualTo(salvo);
    }

    @Test
    void medicaoZeroSemCitacaoDispensaFatorSelecionadoIncompleto() throws Exception {
        var caso = preparar(false);
        var dados = bloco(caso);
        dados.set("soloErodidoMedidoKgHaAno", medida("0", "kg solo/ha/ano"));
        dados.set("kErodibilidade", medida("", "t h/MJ/mm"));
        controlar(dados, true, "soloErodidoMedidoKgHaAno", "kErodibilidade");
        salvar(caso);
        var p = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA");
        assertThat(p.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(p.path("requisitos")).noneMatch(r -> "erosao.kErodibilidade".equals(r.at("/destino/campo").asText()));
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "FOSFORO_AGUA");
        assertThat(snapshot.at("/resultado/soloErodidoKgHaAno").decimalValue()).isZero();
        assertThat(snapshot.at("/resultado/fosforoAguaKgPHaAno").decimalValue()).isZero();
        assertThat(snapshot.path("adaptacao").toString()).contains("MANUAL", "soloErodidoMedidoKgHaAno").doesNotContain("FONTE_PENDENTE");
    }
    @Test
    void backupInativoETextoHistoricoNaoInvalidamMasMedicaoAtivaAfetaAmbos() throws Exception {
        var caso = preparar(false); configurarMetais(caso);
        var dados = bloco(caso);
        dados.set("soloErodidoMedidoKgHaAno", medida("1000", "kg solo/ha/ano"));
        dados.set("kErodibilidade", medida("abc", "t h/MJ/mm"));
        controlar(dados, false, "soloErodidoMedidoKgHaAno", "kErodibilidade");
        salvar(caso); concluir(caso);
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var atual = getOk(caso.caminho(), caso.token());
        postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        dados.withObject("soloErodidoMedidoKgHaAno").put("valor", "2000");
        dados.putObject("origens").put("soloErodidoMedidoKgHaAno", "Origem histórica alterada");
        salvar(caso);
        for (String motor : List.of("FOSFORO_AGUA", "METAIS_PESADOS")) assertThat(resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), motor).path("situacaoResultado").asText()).isEqualTo("ATUAL");
        controlar(dados, true, "soloErodidoMedidoKgHaAno", "kErodibilidade");
        salvar(caso);
        for (String motor : List.of("FOSFORO_AGUA", "METAIS_PESADOS")) assertThat(resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), motor).path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
    }
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"vazio", "nulo"})
    void migracaoIncrementalDeSchemaOnzePreservaPhFontesPendencia(String estado) throws Exception {
        var caso = preparar(true); configurarMetais(caso);
        var etapa = (ObjectNode) caso.documento().at("/etapas/0");
        var solo = etapa.putObject("solo").put("ph", "7.1").put("fonte", "Origem histórica de pH");
        solo.putObject("personalizacao").put("ativo", false).putArray("camposConvertidos").add("ph");
        solo.withObject("personalizacao").putArray("campos").add("ph");
        var recortes = caso.documento().putObject("erosao").put("modo", "DISTRIBUIDA").putArray("recortes");
        var primeiro = recortes.addObject().put("talhaoId", caso.documento().path("talhaoIds").get(0).asText()).putObject("dados");
        primeiro.set("soloErodidoMedidoKgHaAno", medida("", "kg solo/ha/ano"));
        primeiro.putObject("origens").put("soloErodidoMedidoKgHaAno", "Medição histórica incompleta");
        recortes.addObject().put("talhaoId", caso.documento().path("talhaoIds").get(1).asText()).putObject("dados");
        salvar(caso);
        if (estado.equals("nulo")) {
            primeiro.putNull("soloErodidoMedidoKgHaAno");
            banco.update("update documentos_ciclo set documento = ? where ciclo_id = ? and versao = 2", caso.documento().toString(), UUID.fromString(caso.caminho().substring(caso.caminho().lastIndexOf('/') + 1)));
        }
        var comando = Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID());
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), comando);
        assertThat(migrado.path("versao").asLong()).isEqualTo(3);
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), comando)).isEqualTo(migrado);
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()))).isEqualTo(migrado);
        assertThat(migrado.at("/documento/etapas/0/solo")).isEqualTo(solo);
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/ativo").asBoolean()).isTrue();
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/campos").toString()).isEqualTo("[\"fracaoMateriaSecaManual\"]");
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/camposConvertidos").toString()).isEqualTo("[\"fracaoMateriaSecaManual\",\"fracaoCarbonoMateriaSeca\"]");
        assertThat(migrado.at("/documento/contextoAmbiental/fracaoMateriaSecaManual")).isEqualTo(caso.documento().at("/contextoAmbiental/fracaoMateriaSecaManual"));
        assertThat(migrado.at("/documento/contextoAmbiental/origens")).isEqualTo(caso.documento().at("/contextoAmbiental/origens"));
        for (int i = 0; i < 2; i++) {
            assertThat(migrado.at("/documento/erosao/recortes/" + i + "/dados/personalizacao/ativo").asBoolean()).isTrue();
            assertThat(migrado.at("/documento/erosao/recortes/" + i + "/dados/personalizacao/campos").toString()).isEqualTo("[\"soloErodidoMedidoKgHaAno\"]");
        }
        assertThat(migrado.at("/documento/erosao/recortes/0/dados/origens")).isEqualTo(primeiro.path("origens"));
        var p = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA");
        assertThat(p.path("requisitos")).filteredOn(r -> "EROSAO_soloErodidoMedidoKgHaAno".equals(r.path("codigo").asText()) && "AUSENTE".equals(r.path("situacao").asText())).hasSize(2);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }
    @Test
    void ajusteInvalidoExclusivoDeFosforoPermanecePendenteSemBloquearMetais() throws Exception {
        var caso = preparar(false); configurarMetais(caso);
        var dados = bloco(caso); controlar(dados, true, "soloErodidoMedidoKgHaAno", "teorFosforoTopsoilKgPKgSolo");
        dados.set("soloErodidoMedidoKgHaAno", medida("1000", "kg solo/ha/ano"));
        dados.set("teorFosforoTopsoilKgPKgSolo", medida("abc", "kg P/kg solo"));
        salvar(caso);
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        assertThat(resultadoDoMotor(calculos, "FOSFORO_AGUA").path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(resultadoDoMotor(calculos, "METAIS_PESADOS").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(resultadoDoMotor(calculos, "METAIS_PESADOS").path("dependencias")).isEmpty();
        var lote = concluir(caso);
        assertThat(lote.path("snapshots")).noneMatch(s -> "FOSFORO_AGUA".equals(s.path("motor").asText()));
        assertThat(resultadoDoMotor(lote.path("snapshots"), "METAIS_PESADOS").at("/resultado/erosaoAguaSuperficialKgTalhaoAno/cd").decimalValue()).isEqualByComparingTo("0.000324");
    }
    @Test
    void clienteSchemaOnzeSemControleNaoApagaSelecaoPersistida() throws Exception {
        var caso = preparar(false); var dados = bloco(caso); controlar(dados, false, "kErodibilidade");
        dados.set("kErodibilidade", medida("0.02", "t h/MJ/mm")); salvar(caso);
        var antes = getOk(caso.caminho(), caso.token());
        var cliente = caso.documento().deepCopy(); ((ObjectNode) cliente.at("/erosao/consolidada")).remove("personalizacao");
        var comando = Map.of("documento", cliente, "versaoEsperada", 2, "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID());
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), comando).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caso.caminho(), caso.token())).isEqualTo(antes);
        assertThat(putResponse(caso.caminho() + "/documento", tokenAdmin(), comando).getStatusCode().value()).isEqualTo(403);
    }
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"ausente", "abc", "-1"})
    void referenciaAusenteNaoPromoveBackupEDadoNecessarioNaoReativaPersonalizacao(String estado) throws Exception {
        var caso = preparar(false); var dados = bloco(caso); controlar(dados, false, "kErodibilidade");
        dados.set("kErodibilidade", medida("0.02", "t h/MJ/mm")); salvar(caso);
        var contexto = (ObjectNode) getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token()).path("contexto");
        var incompleto = contexto.deepCopy();
        if (estado.equals("ausente")) ((ObjectNode) incompleto.path("fatoresRegionais")).remove("erodibilityFactor");
        else ((ObjectNode) incompleto.path("fatoresRegionais")).put("erodibilityFactor", estado);
        banco.update("update revisoes set contexto = ? where id = ?", incompleto.toString(), UUID.fromString(caso.revisaoId()));
        var p = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA");
        assertThat(p.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(p.path("requisitos")).anySatisfy(r -> { assertThat(r.at("/destino/campo").asText()).isEqualTo("erosao.kErodibilidade"); assertThat(r.at("/origem/valor").asText()).isEqualTo(estado.equals("ausente") ? "" : estado); });
        dados.putArray("camposNecessarios").add("kErodibilidade"); salvar(caso);
        var salvo = getOk(caso.caminho(), caso.token());
        assertThat(salvo.at("/documento/erosao/consolidada/personalizacao/ativo").asBoolean()).isFalse();
        assertThat(salvo.at("/documento/erosao/consolidada/personalizacao/campos").toString()).isEqualTo("[\"kErodibilidade\"]");
        p = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA");
        assertThat(p.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(p.path("requisitos")).anySatisfy(r -> { assertThat(r.at("/destino/campo").asText()).isEqualTo("erosao.kErodibilidade"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("DADO_NECESSARIO"); });
        var snapshot = resultadoDoMotor(concluir(caso).path("snapshots"), "FOSFORO_AGUA");
        assertThat(snapshot.at("/adaptacao/recortes/0/entrada/kErodibilidade").decimalValue()).isEqualByComparingTo("0.02");
        banco.update("update revisoes set contexto = ? where id = ?", contexto.toString(), UUID.fromString(caso.revisaoId()));
        assertThat(resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA").path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        assertThat(getOk(caso.caminho(), caso.token()).at("/documento/erosao/consolidada/personalizacao/ativo").asBoolean()).isFalse();
    }
    @Test
    void fatoresExclusivosEIgnoradosInvalidamSomenteConsumidoresEfetivos() throws Exception {
        var caso = preparar(false); configurarMetais(caso);
        var dados = bloco(caso); controlar(dados, true, "soloErodidoMedidoKgHaAno"); dados.set("soloErodidoMedidoKgHaAno", medida("1000", "kg solo/ha/ano")); salvar(caso); concluir(caso);
        var atual = getOk(caso.caminho(), caso.token()); postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", atual.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        dados.putObject("origens").put("soloErodidoMedidoKgHaAno", "Texto histórico sem mudança numérica"); salvar(caso);
        assertSituacoes(caso, "ATUAL", "ATUAL");
        dados.set("teorFosforoTopsoilKgPKgSolo", medida("", "kg P/kg solo")); controlar(dados, true, "soloErodidoMedidoKgHaAno", "teorFosforoTopsoilKgPKgSolo"); salvar(caso);
        assertSituacoes(caso, "DESATUALIZADO", "ATUAL");
        dados.set("fatorAcumulacaoMetais", medida("2", "fracao")); controlar(dados, true, "soloErodidoMedidoKgHaAno", "fatorAcumulacaoMetais"); salvar(caso);
        assertSituacoes(caso, "ATUAL", "DESATUALIZADO");
        dados.set("kErodibilidade", medida("abc", "t h/MJ/mm")); controlar(dados, true, "soloErodidoMedidoKgHaAno", "kErodibilidade"); salvar(caso);
        assertSituacoes(caso, "ATUAL", "ATUAL");
        assertThat(getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token()).path("contribuicoes")).isEmpty();
    }
    private void assertSituacoes(Caso caso, String fosforo, String metais) throws Exception {
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        assertThat(resultadoDoMotor(calculos, "FOSFORO_AGUA").path("situacaoResultado").asText()).isEqualTo(fosforo);
        assertThat(resultadoDoMotor(calculos, "METAIS_PESADOS").path("situacaoResultado").asText()).isEqualTo(metais);
    }
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
    void normalizaMarcadorSemReativarBackupOuCriarSelecaoAusente(boolean ativo) throws Exception {
        var caso = preparar(false); var dados = bloco(caso); dados.set("kErodibilidade", medida("0.02", "t h/MJ/mm"));
        controlar(dados, ativo, ativo ? new String[]{} : new String[]{"kErodibilidade"}); dados.withObject("personalizacao").remove("camposConvertidos"); salvar(caso);
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        assertThat(migrado.at("/documento/erosao/consolidada/personalizacao/ativo").asBoolean()).isEqualTo(ativo);
        assertThat(migrado.at("/documento/erosao/consolidada/personalizacao/campos").toString()).isEqualTo(ativo ? "[]" : "[\"kErodibilidade\"]");
        assertThat(migrado.at("/documento/erosao/consolidada/kErodibilidade")).isEqualTo(dados.path("kErodibilidade"));
        var p = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "FOSFORO_AGUA");
        assertThat(p.path("requisitos")).anySatisfy(r -> { assertThat(r.at("/destino/campo").asText()).isEqualTo("erosao.kErodibilidade"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("REGIONAL_CONGELADO"); });
    }
    private void configurarMetais(Caso caso) {
        var ambiente = caso.documento().putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA");
        ambiente.set("fracaoMateriaSecaManual", medida("50", "%")); ambiente.putObject("origens").put("baseProducao", "Balança sintética").put("fracaoMateriaSecaManual", "Análise sintética MS");
        caso.documento().putObject("metais").put("anoReferencia", "2026").put("baseAnualConfirmada", true).put("fontePeriodo", "Totais anuais sintéticos").set("teoresColheita", teores("mg/kg MS", "0.1"));
        var etapa = caso.documento().withArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entrada = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        entrada.set("quantidade", medida("2", "t")); entrada.putObject("mineral").put("grupo", "UREA"); entrada.putObject("metais").set("teores", teores("mg/kg produto", "1"));
    }
    private ObjectNode teores(String unidade, String valor) {
        var teores = objectMapper.createObjectNode().put("unidade", unidade).put("fonte", "Análise sintética; não é catálogo");
        var valores = teores.putObject("valores"); List.of("cd", "cu", "pb", "cr", "hg", "as").forEach(m -> valores.put(m, valor)); return teores;
    }
    private ObjectNode bloco(Caso caso) {
        var erosao = caso.documento().putObject("erosao").put("modo", "CONSOLIDADA"); erosao.putArray("recortes"); return erosao.putObject("consolidada");
    }
    private void controlar(ObjectNode dados, boolean ativo, String... campos) {
        var controle = dados.putObject("personalizacao").put("ativo", ativo);
        controle.set("campos", objectMapper.valueToTree(campos));
        controle.set("camposConvertidos", objectMapper.valueToTree(List.of("soloErodidoMedidoKgHaAno", "kErodibilidade", "lsDeclividade", "c1FatorCultura", "c2FatorPreparoSolo", "rErosividade", "fatorPraticaConservacionista", "teorFosforoTopsoilKgPKgSolo", "fatorEnriquecimentoFosforo", "fracaoSoloErodidoChegaRio", "fatorAcumulacaoMetais", "fatorErosaoMetais")));
    }
    private Caso preparar(boolean territorial) throws Exception {
        String token = tokenUsuario("erosao58-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Erosão", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda", "areaTotal", "10", "areaProdutiva", "10", "talhoes", territorial ? List.of(Map.of("nome", "Norte", "area", "1"), Map.of("nome", "Sul", "area", "1")) : List.of(),
                        "regiaoId", "MESORREGIAO:AGRESTE ALAGOANO", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var ids = new java.util.ArrayList<String>(); fazenda.path("talhoes").forEach(t -> ids.add(t.path("id").asText()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "Anual", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", territorial ? "COM_TALHOES" : "SEM_TALHOES", "talhaoIds", ids,
                        "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = inventario.at("/revisao/id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.put("schemaVersao", 11).put("nome", "Seis meses").put("culturaCodigo", "maize").put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        doc.set("area", medida("2", "ha")); doc.set("producao", medida("6", "t"));
        if (territorial) { doc.set("talhaoIds", objectMapper.valueToTree(ids)); var areas = doc.putArray("areasTalhoes"); ids.forEach(id -> areas.addObject().put("talhaoId", id).set("area", medida("1", "ha"))); }
        return new Caso(token, revisao, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), doc);
    }
    private JsonNode salvar(Caso caso) throws Exception {
        var atual = getOk(caso.caminho(), caso.token());
        return putOk(caso.caminho() + "/documento", caso.token(), Map.of("documento", caso.documento(), "versaoEsperada", atual.path("versao").asLong(), "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
    }
    private JsonNode concluir(Caso caso) throws Exception {
        var atual = getOk(caso.caminho(), caso.token()); var revisao = getOk("/api/trabalho/revisoes/" + caso.revisaoId(), caso.token());
        var comando = Map.of("versaoEsperada", atual.path("versao").asLong(), "revisaoVersaoEsperada", revisao.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID());
        var resposta = postResponse(caso.caminho() + "/conclusao", caso.token(), comando);
        assertThat(resposta.getStatusCode().value()).as(resposta.getBody()).isEqualTo(200);
        assertThat(postOk(caso.caminho() + "/conclusao", caso.token(), comando)).isEqualTo(body(resposta));
        return getOk(caso.caminho() + "/resultados", caso.token()).get(0);
    }
    private ObjectNode medida(String valor, String unidade) { return objectMapper.valueToTree(Map.of("valor", valor, "unidade", unidade, "escala", 6)); }
    private record Caso(String token, String revisaoId, String caminho, ObjectNode documento) { }
}
