package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrato público do bloco canônico de queima do Documento agrícola schema 6. */
class Issue29QueimaAcceptanceIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate banco;

    @Test
    void calculaBiomassaQueimadaDoBlocoCanonicoSemDuplicarGases() throws Exception {
        Caso caso = prepararCicloComQueimaConsolidada();
        ((ObjectNode) caso.documento().path("queima").path("consolidada")).remove("fonte");

        JsonNode salvo = putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        JsonNode diagnostico = resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), "BIOMASSA_QUEIMADA");
        assertThat(diagnostico.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(diagnostico.path("requisitos")).noneMatch(r -> "FONTE_QUEIMA".equals(r.path("codigo").asText()));
        JsonNode documentoPersistido = getOk(caso.caminho(), caso.token()).path("documento");
        assertThat(salvo.path("documento").path("schemaVersao").asInt()).isEqualTo(10);
        assertThat(documentoPersistido.path("queima").path("modo").asText()).isEqualTo("CONSOLIDADA");
        assertThat(documentoPersistido.path("queima").path("recortes")).isEmpty();
        assertThat(documentoPersistido.path("queima").path("consolidada").path("declaracao").asText())
                .isEqualTo("INFORMADO");
        assertThat(documentoPersistido.path("queima").path("consolidada").path("areaQueimadaHa").path("unidade").asText())
                .isEqualTo("ha");
        assertThat(documentoPersistido.path("queima").path("consolidada").path("areaQueimadaHa").path("escala").asInt())
                .isEqualTo(6);
        assertThat(documentoPersistido.path("queima").path("consolidada").path("massaCombustivelKgHa").path("unidade").asText())
                .isEqualTo("kg/ha");
        assertThat(documentoPersistido.path("queima").path("consolidada").path("massaCombustivelKgHa").path("escala").asInt())
                .isEqualTo(6);

        Map<String, Object> comandoConclusao = conclusao(2, 3);
        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), comandoConclusao);
        assertThat(conclusao.getStatusCode()).withFailMessage("Conclusão retornou %s: %s",
                conclusao.getStatusCode(), conclusao.getBody()).isEqualTo(HttpStatus.OK);
        JsonNode concluido = body(conclusao);
        assertThat(postOk(caso.caminho() + "/conclusao", caso.token(), comandoConclusao)).isEqualTo(concluido);

        JsonNode lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        JsonNode snapshot = resultadoDoMotor(lote.path("snapshots"), "BIOMASSA_QUEIMADA");
        JsonNode resultado = snapshot.path("resultado");
        assertThat(resultado.path("massaQueimadaKg").decimalValue()).isEqualByComparingTo("400.000000");
        assertThat(resultado.path("emissoes").path("co2BiogenicoKg").decimalValue())
                .isEqualByComparingTo("0.000000");
        assertThat(resultado.path("emissoes").path("coKg").decimalValue()).isEqualByComparingTo("36.800000");
        assertThat(resultado.path("emissoes").path("ch4Kg").decimalValue()).isEqualByComparingTo("1.080000");
        assertThat(resultado.path("emissoes").path("n2oKg").decimalValue()).isEqualByComparingTo("0.028000");
        assertThat(resultado.path("emissoes").path("noxKg").decimalValue()).isEqualByComparingTo("1.000000");
        for (String composicao : List.of("D798", "D797")) {
            JsonNode reconciliacao = snapshot.path("adaptacao").path("composicoesLegadas")
                    .path(composicao).path("reconciliacao");
            assertThat(reconciliacao.path("validacao").asText()).isEqualTo("PENDENTE_COMPONENTE_OBRIGATORIO");
            assertThat(reconciliacao.has("quantidadeComposta")).isFalse();
        }
    }

    @Test
    void preservaRascunhoDeQueimaIncompletoMasBloqueiaConclusao() throws Exception {
        Caso caso = prepararCicloComQueimaConsolidada();
        ObjectNode consolidada = (ObjectNode) caso.documento().path("queima").path("consolidada");
        consolidada.remove("massaCombustivelKgHa");
        consolidada.remove("tipoResiduo");
        consolidada.remove("categoriaFatorEmissao");
        consolidada.remove("fonte");

        JsonNode salvo = putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        assertThat(salvo.path("estado").asText()).isEqualTo("RASCUNHO");
        JsonNode retomado = getOk(caso.caminho(), caso.token());
        assertThat(retomado.path("documento").path("queima").path("consolidada").path("declaracao").asText())
                .isEqualTo("INFORMADO");
        assertThat(retomado.path("documento").path("queima").path("consolidada").hasNonNull("massaCombustivelKgHa"))
                .isFalse();

        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        assertThat(conclusao.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(conclusao.getBody()).contains("massa seca");
        assertThat(getOk(caso.caminho(), caso.token()).path("estado").asText()).isEqualTo("RASCUNHO");
    }

    @Test
    void separaNaoOcorreuDeUmaEmissaoZero() throws Exception {
        Caso caso = prepararCicloComQueimaConsolidada();
        ObjectNode consolidada = (ObjectNode) caso.documento().path("queima").path("consolidada");
        consolidada.put("declaracao", "NAO_OCORREU");
        consolidada.remove("areaQueimadaHa");
        consolidada.remove("massaCombustivelKgHa");
        consolidada.remove("tipoResiduo");
        consolidada.remove("categoriaFatorEmissao");
        consolidada.remove("fonte");

        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        assertThat(conclusao.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        assertThat(lote.path("snapshots")).noneMatch(s -> "BIOMASSA_QUEIMADA".equals(s.path("motor").asText()));
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "BIOMASSA_QUEIMADA").path("situacao").asText())
                .isEqualTo("NAO_APLICAVEL");
    }

    @ParameterizedTest
    @ValueSource(strings = {"areaQueimadaHa", "massaCombustivelKgHa"})
    void bloqueiaZeroNumericoComoQueimaInformada(String campo) throws Exception {
        Caso caso = prepararCicloComQueimaConsolidada();
        ((ObjectNode) caso.documento().path("queima").path("consolidada").path(campo))
                .put("valor", "0");

        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        assertThat(conclusao.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(conclusao.getBody()).contains("maior que zero");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"massaCombustivelKgHa", "categoriaFatorEmissao"})
    void exigeMassaECategoriaDaOcorrenciaInformada(String campo) throws Exception {
        Caso caso = prepararCicloComQueimaConsolidada();
        ((ObjectNode) caso.documento().path("queima").path("consolidada")).remove(campo);

        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        assertThat(conclusao.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test
    void issue61CitacaoHistoricaNaoInvalidaEAlteracaoEfetivaRespeitaConsumidores() throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(true);
        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        postOk(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        var historico = getOk(caso.caminho() + "/resultados", caso.token());
        var concluido = getOk(caso.caminho(), caso.token());
        postOk(caso.caminho() + "/reabertura", caso.token(), Map.of("versaoEsperada", concluido.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var documento = (ObjectNode) getOk(caso.caminho(), caso.token()).path("documento").deepCopy();
        var recorte = (ObjectNode) documento.at("/queima/recortes/0");
        recorte.put("fonte", "Nova descrição histórica sem efeito numérico");
        salvarAtual(caso, documento);
        for (String motor : List.of("BIOMASSA_QUEIMADA", "NITRATE_LEACHING", "N2O_AR", "AMONIA", "NO2"))
            assertThat(situacao(caso, motor)).as(motor).isEqualTo("ATUAL");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);

        ((ObjectNode) recorte.path("massaCombustivelKgHa")).put("valor", "2000");
        salvarAtual(caso, documento);
        assertThat(situacao(caso, "BIOMASSA_QUEIMADA")).isEqualTo("DESATUALIZADO");
        for (String motor : List.of("NITRATE_LEACHING", "N2O_AR", "AMONIA", "NO2"))
            assertThat(situacao(caso, motor)).as(motor).isEqualTo("ATUAL");
        ((ObjectNode) recorte.path("massaCombustivelKgHa")).put("valor", "1000");
        recorte.put("categoriaFatorEmissao", "TROPICAL_FOREST");
        salvarAtual(caso, documento);
        assertThat(situacao(caso, "BIOMASSA_QUEIMADA")).isEqualTo("DESATUALIZADO");
        for (String motor : List.of("NITRATE_LEACHING", "N2O_AR", "AMONIA", "NO2"))
            assertThat(situacao(caso, motor)).as(motor).isEqualTo("ATUAL");
        recorte.put("categoriaFatorEmissao", "AGRICULTURAL_RESIDUES");
        ((ObjectNode) recorte.path("areaQueimadaHa")).put("valor", "0.4");
        salvarAtual(caso, documento);
        for (String motor : List.of("BIOMASSA_QUEIMADA", "NITRATE_LEACHING", "N2O_AR"))
            assertThat(situacao(caso, motor)).as(motor).isEqualTo("DESATUALIZADO");
        for (String motor : List.of("AMONIA", "NO2")) assertThat(situacao(caso, motor)).as(motor).isEqualTo("ATUAL");
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(historico);
    }

    private void salvarAtual(Caso caso, ObjectNode documento) throws Exception {
        var atual = getOk(caso.caminho(), caso.token());
        putOk(caso.caminho() + "/documento", caso.token(), salvar(documento, atual.path("versao").asLong()));
    }

    @Test
    void issue61AreaZeroInformadaPermaneceInvalidaTambemNoDiagnosticoNitrogenio() throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(true);
        caso.documento().at("/queima/recortes").forEach(r -> ((ObjectNode) r).remove("fonte"));
        ((ObjectNode) caso.documento().at("/queima/recortes/0/areaQueimadaHa")).put("valor", "0");
        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var calculos = getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos");
        for (String motor : List.of("BIOMASSA_QUEIMADA", "NITRATE_LEACHING"))
            assertThat(resultadoDoMotor(calculos, motor).path("requisitos")).as(motor).anySatisfy(r -> {
                assertThat(r.path("codigo").asText()).isEqualTo("AREA_QUEIMADA");
                assertThat(r.path("situacao").asText()).isEqualTo("INVALIDO");
            });
        assertThat(resultadoDoMotor(calculos, "N2O_AR").path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("RESULTADO_DERIVADO");
            assertThat(r.path("situacao").asText()).isEqualTo("FORNECEDOR_PENDENTE");
        });
        assertThat(postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3)).getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    private String situacao(Caso caso, String motor) throws Exception {
        return resultadoDoMotor(getOk(caso.caminho() + "/requisitos-calculo", caso.token()).path("calculos"), motor).path("situacaoResultado").asText();
    }

    @Test
    void issue61DistribuidaSemCitacaoMantemOraculosIdentidadesEReconciliacoes() throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(true);
        caso.documento().at("/queima/recortes").forEach(r -> ((ObjectNode) r).remove("fonte"));
        var salvo = putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var antes = getOk(caso.caminho(), caso.token());
        var diagnostico = getOk(caso.caminho() + "/requisitos-calculo", caso.token());
        assertThat(resultadoDoMotor(diagnostico.path("calculos"), "BIOMASSA_QUEIMADA").path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(getOk(caso.caminho(), caso.token())).isEqualTo(antes);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
        postOk(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        var snapshots = getOk(caso.caminho() + "/resultados", caso.token()).get(0).path("snapshots");
        var biomassa = resultadoDoMotor(snapshots, "BIOMASSA_QUEIMADA");
        assertThat(biomassa.at("/resultado/massaQueimadaKg").decimalValue()).isEqualByComparingTo("400");
        assertThat(biomassa.at("/resultado/emissoes/coKg").decimalValue()).isEqualByComparingTo("36.8");
        assertThat(biomassa.at("/resultado/emissoes/ch4Kg").decimalValue()).isEqualByComparingTo("1.08");
        assertThat(biomassa.at("/resultado/emissoes/n2oKg").decimalValue()).isEqualByComparingTo("0.028");
        assertThat(biomassa.at("/resultado/emissoes/noxKg").decimalValue()).isEqualByComparingTo("1");
        assertThat(biomassa.at("/resultado/emissoes/co2BiogenicoKg").decimalValue()).isEqualByComparingTo("0");
        assertThat(resultadoDoMotor(snapshots, "NITRATE_LEACHING").at("/resultado/nitratoTotalTecnicoKgNo3TalhaoAno").decimalValue()).isEqualByComparingTo("304.103986");
        assertThat(resultadoDoMotor(snapshots, "N2O_AR").at("/resultado/n2oTotalKg").decimalValue()).isEqualByComparingTo("5.367598");
        assertThat(biomassa.at("/adaptacao/composicoesLegadas/D798/reconciliacao/quantidadeComposta").decimalValue()).isEqualByComparingTo("7.020399");
        assertThat(biomassa.at("/adaptacao/composicoesLegadas/D797/reconciliacao/quantidadeComposta").decimalValue()).isEqualByComparingTo("5.395598");
        for (String motor : List.of("NITRATE_LEACHING", "N2O_AR")) {
            var origens = resultadoDoMotor(snapshots, motor).at("/adaptacao/origensAplicacoes");
            for (var recorte : salvo.at("/documento/queima/recortes")) assertThat(origens).anySatisfy(o -> {
                assertThat(o.path("tipo").asText()).isEqualTo("QUEIMA");
                assertThat(o.path("id")).isEqualTo(recorte.path("id"));
                assertThat(o.path("talhaoId")).isEqualTo(recorte.path("talhaoId"));
                assertThat(o.hasNonNull("fonte")).isFalse();
            });
        }
        assertThat(resultadoDoMotor(snapshots, "NO2").at("/resultado/emissaoNo2KgTalhao").decimalValue()).isEqualByComparingTo("5.487066");
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void issue61MigracaoHistoricaZeroSoConservaNaoOcorrenciaQuandoQualificada(boolean qualificada) throws Exception {
        Caso caso = prepararCicloComQueimaConsolidada();
        var legado = caso.documento(); legado.remove("queima"); legado.put("schemaVersao", 5);
        var ambiente = legado.putObject("contextoAmbiental");
        ambiente.set("areaQueimadaHa", objectMapper.valueToTree(medida("0", "ha")));
        ambiente.putObject("origens").put("areaQueimadaHa", qualificada ? "Declaração antiga sem queima" : "");
        // Fixture de documento histórico anterior ao bloco canônico. Migração e observações usam HTTP.
        banco.update("update documentos_ciclo set schema_versao=5, documento=? where ciclo_id=? and versao=1", legado.toString(), UUID.fromString(caso.caminho().substring(caso.caminho().lastIndexOf('/') + 1)));
        var comando = Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID());
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), comando);
        var ocorrencia = migrado.at("/documento/queima/consolidada");
        assertThat(ocorrencia.path("declaracao").asText()).isEqualTo(qualificada ? "NAO_OCORREU" : "INFORMADO");
        assertThat(ocorrencia.path("fonte").asText()).isEqualTo(qualificada ? "Declaração antiga sem queima" : "");
        if (!qualificada) assertThat(ocorrencia.at("/areaQueimadaHa/valor").asText()).isEqualTo("0");
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), comando)).isEqualTo(migrado);
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", migrado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()))).isEqualTo(migrado);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @Test
    void issue61MigracaoECopiaDocumento11PreservamOcorrenciaEFamiliasSemControleNovo() throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(true);
        var d = caso.documento(); d.put("schemaVersao", 11);
        var a = d.withObject("/contextoAmbiental");
        a.putObject("personalizacaoProducao").put("ativo", false).putArray("campos").add("fracaoMateriaSecaManual");
        a.set("fracaoMateriaSecaManual", objectMapper.valueToTree(medida("", "%")));
        a.putObject("personalizacaoNitrogenio").put("ativo", false).putArray("campos");
        ((ObjectNode) d.at("/etapas/0")).putObject("solo").put("ph", "").put("fonte", "Laudo antigo").putObject("personalizacao").put("ativo", false).putArray("campos").add("ph");
        putOk(caso.caminho() + "/documento", caso.token(), salvar(d, 1));
        var migrado = postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        assertThat(migrado.at("/documento/queima")).isEqualTo(d.path("queima"));
        assertThat(migrado.at("/documento/queima").has("personalizacao")).isFalse();
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/ativo").asBoolean()).isFalse();
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoNitrogenio/ativo").asBoolean()).isFalse();
        assertThat(migrado.at("/documento/etapas/0/solo/personalizacao/ativo").asBoolean()).isFalse();
        assertThat(postOk(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", migrado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()))).isEqualTo(migrado);
        String revPath = "/api/trabalho/revisoes/" + caso.revisaoId();
        var revisao = getOk(revPath, caso.token()); String invId = revisao.path("inventarioId").asText();
        // Fixture oficial histórica; a consulta preservada e a cópia corretiva são públicas.
        banco.update("update revisoes set estado='FINALIZADA',rascunho_do_inventario=null where id=?", UUID.fromString(caso.revisaoId()));
        banco.update("update inventarios set revisao_oficial_id=?,rascunho_ativo_id=null where id=?", UUID.fromString(caso.revisaoId()), UUID.fromString(invId));
        var oficial = getOk(caso.caminho(), caso.token());
        var inv = getOk("/api/trabalho/inventarios/" + invId, caso.token());
        var copia = postOk("/api/trabalho/inventarios/" + invId + "/revisoes", caso.token(), Map.of("origemRevisaoId", caso.revisaoId(), "versaoEsperada", inv.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var copiado = getOk("/api/trabalho/revisoes/" + copia.at("/revisao/id").asText() + "/ciclos", caso.token()).path("ciclos").get(0);
        assertThat(copiado.path("documento")).isEqualTo(migrado.path("documento"));
        assertThat(copia.at("/revisao/contexto")).isEqualTo(revisao.path("contexto"));
        assertThat(getOk("/api/trabalho/ciclos/" + copiado.path("id").asText() + "/resultados", caso.token())).isEmpty();
        assertThat(getOk(caso.caminho(), caso.token())).isEqualTo(oficial);
        assertThat(postResponse(caso.caminho() + "/migracao", caso.token(), Map.of("versaoEsperada", oficial.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID())).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @ParameterizedTest
    @CsvSource({"0.500,2", "abc,6"})
    void preservaDecimalIlegivelSemRetornarErroInterno(String valor, int escala) throws Exception {
        Caso caso = prepararCicloComQueimaConsolidada();
        ((ObjectNode) caso.documento().path("queima").path("consolidada").path("areaQueimadaHa"))
                .put("valor", valor).put("escala", escala);

        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        assertThat(conclusao.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test
    void validaAreaQueimadaContraAreaCanonicaDoCiclo() throws Exception {
        Caso caso = prepararCicloComQueimaConsolidada();
        ((ObjectNode) caso.documento().path("queima").path("consolidada").path("areaQueimadaHa"))
                .put("valor", "2.000001");

        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        assertThat(conclusao.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(conclusao.getBody()).contains("área do Ciclo ou do Talhão");
    }

    @Test
    void exigeOcorrenciaDeQueimaEmCadaTalhaoQuandoDistribuida() throws Exception {
        Caso caso = prepararCicloTerritorial();
        ((ArrayNode) caso.documento().path("queima").path("recortes")).remove(1);

        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        assertThat(conclusao.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(conclusao.getBody()).contains("cada Talhão");
    }

    @Test
    void validaAreaQueimadaDistribuidaContraAreaDoTalhao() throws Exception {
        Caso caso = prepararCicloTerritorial();
        ((ObjectNode) caso.documento().path("queima").path("recortes").get(0).path("areaQueimadaHa"))
                .put("valor", "1.000001");

        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        assertThat(conclusao.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(conclusao.getBody()).contains("área do Ciclo ou do Talhão");
    }

    @Test
    void conservaReferenciaDeQueimaNoRascunhoForaDoEscopoAoExcluirTalhao() throws Exception {
        String token = tokenUsuario("issue29-historico-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode projeto = postOk("/api/trabalho/projetos", token, Map.of(
                "nome", "Issue 29 histórico de queima", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of(
                "nome", "Fazenda Issue 29 histórico", "areaTotal", "10", "areaProdutiva", "10",
                "talhoes", List.of(Map.of("nome", "Talhão da queima", "area", "1")),
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()));
        String fazendaPath = "/api/trabalho/fazendas/" + fazenda.path("id").asText();
        String talhaoId = fazenda.path("talhoes").get(0).path("id").asText();

        // O Talhão permanece no cadastro, mas não entra no contexto territorial congelado da Revisão.
        JsonNode inventario = postOk(fazendaPath + "/inventarios", token, Map.of(
                "nome", "Inventário Issue 29 sem Talhões", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM",
                "precipitacao", Map.of("valor", "1000", "unidade", "mm/ano", "fonte", "Estação Issue 29"),
                "solo", Map.of("ph", "6.5", "fonte", "Laudo Issue 29",
                        "teorArgilaPercentual", Map.of("valor", "30", "unidade", "%", "fonte", "Laudo Issue 29"),
                        "carbonoOrganicoSolo", Map.of("valor", "30", "unidade", "t C/ha", "fonte", "Laudo Issue 29")),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String cicloPath = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        String culturaCodigo = java.util.stream.StreamSupport.stream(
                        inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados").spliterator(), false)
                .filter(c -> "MAIZE".equals(c.path("perfil_fcr").asText())).findFirst()
                .orElseThrow().path("codigo").asText();

        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "Rascunho de queima fora do escopo")
                .put("culturaCodigo", culturaCodigo).put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("1", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("1", "t")));
        documento.putArray("talhaoIds");
        documento.putArray("areasTalhoes");
        documento.remove("producaoTerritorial");
        documento.putArray("etapas");
        ObjectNode queima = documento.putObject("queima").put("modo", "DISTRIBUIDA");
        adicionarRecorteQueima(queima.putArray("recortes"), talhaoId, "0.25", "1000");

        putOk(cicloPath + "/documento", token, salvar(documento, 1));
        JsonNode rascunho = getOk(cicloPath, token);
        assertThat(rascunho.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(rascunho.path("pendencias")).anySatisfy(pendencia ->
                assertThat(pendencia.path("campo").asText()).isEqualTo("queima"));
        JsonNode persistido = rascunho.path("documento");
        assertThat(persistido.path("talhaoIds")).isEmpty();
        assertThat(persistido.path("areasTalhoes")).isEmpty();
        assertThat(persistido.path("producaoTerritorial").isMissingNode()).isTrue();
        assertThat(persistido.path("etapas")).isEmpty();
        assertThat(persistido.path("queima").path("recortes")).singleElement()
                .satisfies(recorte -> assertThat(recorte.path("talhaoId").asText()).isEqualTo(talhaoId));

        JsonNode fazendaAtual = getOk(fazendaPath, token);
        JsonNode talhaoAtual = fazendaAtual.path("talhoes").get(0);
        var exclusao = postResponse(fazendaPath + "/talhoes/" + talhaoId + "/exclusao", token, Map.of(
                "versaoEsperada", talhaoAtual.path("versao").asLong(),
                "versaoFazenda", fazendaAtual.path("versao").asLong(),
                "chaveIdempotente", UUID.randomUUID()));
        assertThat(exclusao.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(exclusao.getBody()).contains("Talhão", "já foi usado em um Inventário", "histórico");
        assertThat(getOk(fazendaPath, token).path("talhoes")).anySatisfy(talhao ->
                assertThat(talhao.path("id").asText()).isEqualTo(talhaoId));
    }

    @Test
    void calculaQueimaDistribuidaComProducaoConsolidadaSemRatearProducao() throws Exception {
        Caso caso = prepararCicloTerritorial();
        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        assertThat(conclusao.getStatusCode()).withFailMessage("Conclusão retornou %s: %s",
                conclusao.getStatusCode(), conclusao.getBody()).isEqualTo(HttpStatus.OK);

        JsonNode lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        JsonNode snapshot = resultadoDoMotor(lote.path("snapshots"), "BIOMASSA_QUEIMADA");
        JsonNode resultado = snapshot.path("resultado");
        assertThat(resultado.path("massaQueimadaKg").decimalValue()).isEqualByComparingTo("400.000000");
        assertThat(resultado.path("emissoes").path("coKg").decimalValue()).isEqualByComparingTo("36.800000");
        assertThat(snapshot.path("subexecucoes")).hasSize(2);
        assertThat(snapshot.path("subexecucoes")).allSatisfy(sub ->
                assertThat(sub.path("adaptacao").path("producaoTon").isNull()).isTrue());
        assertThat(snapshot.path("adaptacao").path("origensQueima")).hasSize(2);
        assertThat(snapshot.path("adaptacao").path("producaoTon").decimalValue()).isEqualByComparingTo("6");
    }

    @Test
    void issue42ReconciliaNo2AbsolutoEBaseDeMassaDaQueimaPreservandoDiagnostico() throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(true);
        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        postOk(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        JsonNode lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        JsonNode composicoes = resultadoDoMotor(lote.path("snapshots"), "BIOMASSA_QUEIMADA")
                .path("adaptacao").path("composicoesLegadas");
        JsonNode reconciliacao = composicoes.path("D798").path("reconciliacao");
        assertThat(reconciliacao.path("validacao").asText()).isEqualTo("COMPATIVEL");
        // ADR 0026: 2 ha, total canônico 5.487066 kg e 1 kg NOx como NO.
        assertThat(reconciliacao.path("quantidadeComposta").decimalValue()).isEqualByComparingTo("7.020399");
        assertThat(reconciliacao.path("baseMassa").asText()).isEqualTo("NOX_COMO_NO2");
        assertThat(reconciliacao.path("areaAtividadeHa").decimalValue()).isEqualByComparingTo("2");
        assertThat(reconciliacao.path("dataInicial").asText()).isEqualTo("2026-01-01");
        assertThat(reconciliacao.path("dataFinal").asText()).isEqualTo("2026-12-31");
        assertThat(reconciliacao.path("ocorrencias")).hasSize(2);
        assertThat(reconciliacao.path("parcelas").get(0).path("quantidadeAbsolutaFonte").decimalValue())
                .isEqualByComparingTo("5.487066");
        assertThat(reconciliacao.path("parcelas").get(1).path("quantidadeNaBaseComum").decimalValue())
                .isEqualByComparingTo("1.533333");
        assertThat(reconciliacao.path("parcelas").get(1).path("fatorNumerador").asInt()).isEqualTo(46);
        assertThat(reconciliacao.path("parcelas").get(1).path("fatorDenominador").asInt()).isEqualTo(30);
        assertThat(composicoes.path("D798").path("somaNumericaLegada").decimalValue()).isEqualByComparingTo("3.743533");
        JsonNode previa = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        assertThat(previa.path("contribuicoes")).noneMatch(c -> c.has("quantidadeComposta"));
        assertThat(previa.path("contribuicoes")).filteredOn(c -> "NO2_AR".equals(c.path("codigoFluxo").asText()))
                .singleElement().satisfies(c -> assertThat(c.path("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo("5.487066"));
    }

    @ParameterizedTest
    @ValueSource(ints = {2026, 2024})
    void issue42CompoeN2oAnualComDuasOcorrenciasSemRepetirParcelaDoSolo(int ano) throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(true, ano + "-01-01", ano + "-12-31");
        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        Map<String, Object> comando = conclusao(2, 3);
        JsonNode concluido = postOk(caso.caminho() + "/conclusao", caso.token(), comando);
        assertThat(postOk(caso.caminho() + "/conclusao", caso.token(), comando)).isEqualTo(concluido);
        JsonNode lotes = getOk(caso.caminho() + "/resultados", caso.token());
        assertThat(lotes).hasSize(1);
        JsonNode lote = lotes.get(0);
        JsonNode reconciliacao = resultadoDoMotor(lote.path("snapshots"), "BIOMASSA_QUEIMADA")
                .path("adaptacao").path("composicoesLegadas").path("D797").path("reconciliacao");
        assertThat(reconciliacao.path("validacao").asText()).isEqualTo("COMPATIVEL");
        // Solo anual 5.367598 kg + duas queimas de 0.014 kg, cada uma contada uma vez.
        assertThat(reconciliacao.path("quantidadeComposta").decimalValue()).isEqualByComparingTo("5.395598");
        assertThat(reconciliacao.path("baseMassa").asText()).isEqualTo("N2O");
        assertThat(reconciliacao.path("baseTemporal").asText()).isEqualTo("ANUAL");
        assertThat(reconciliacao.path("ocorrencias")).hasSize(2);
        assertThat(reconciliacao.path("parcelas")).hasSize(2);
        assertThat(reconciliacao.path("parcelas").get(0).path("quantidadeAbsolutaFonte").decimalValue())
                .isEqualByComparingTo("5.367598");
        assertThat(reconciliacao.path("parcelas").get(1).path("quantidadeAbsolutaFonte").decimalValue())
                .isEqualByComparingTo("0.028000");
        assertThat(reconciliacao.path("parcelas").get(0).path("snapshotId"))
                .isEqualTo(resultadoDoMotor(lote.path("snapshots"), "N2O_AR").path("id"));
        assertThat(reconciliacao.path("parcelas").get(1).path("snapshotId"))
                .isEqualTo(resultadoDoMotor(lote.path("snapshots"), "BIOMASSA_QUEIMADA").path("id"));
        // A composição pertence ao Snapshot congelado, não é recalculada na leitura do histórico.
        caso.documento().put("dataFinal", ano + "-06-30");
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 3)).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEqualTo(lotes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"id", "talhaoId"})
    void issue42RejeitaDuplicacaoDaOcorrenciaOuDoRecorteAntesDeCalcular(String campo) throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(true);
        JsonNode recortes = caso.documento().path("queima").path("recortes");
        ((ObjectNode) recortes.get(1)).set(campo, recortes.get(0).path(campo));
        assertThat(putResponse(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1)).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(getOk(caso.caminho() + "/resultados", caso.token())).isEmpty();
    }

    @Test
    void issue42IncluiRecorteSemQueimaNaCoberturaSemInventarOcorrencia() throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(true);
        ObjectNode semQueima = (ObjectNode) caso.documento().path("queima").path("recortes").get(1);
        semQueima.put("declaracao", "NAO_OCORREU");
        semQueima.remove(List.of("areaQueimadaHa", "massaCombustivelKgHa", "tipoResiduo", "categoriaFatorEmissao", "fonte"));
        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        postOk(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        JsonNode lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        JsonNode composicoes = resultadoDoMotor(lote.path("snapshots"), "BIOMASSA_QUEIMADA")
                .path("adaptacao").path("composicoesLegadas");
        for (String campo : List.of("D798", "D797")) {
            JsonNode reconciliacao = composicoes.path(campo).path("reconciliacao");
            assertThat(reconciliacao.path("validacao").asText()).isEqualTo("COMPATIVEL");
            assertThat(reconciliacao.path("areaAtividadeHa").decimalValue()).isEqualByComparingTo("2");
            assertThat(reconciliacao.path("ocorrencias")).hasSize(1);
            assertThat(reconciliacao.path("coberturaQueima")).hasSize(2);
        }
        // Mesmo NO2 absoluto 5.487066 kg, agora só 0.5 kg de NOx como NO.
        assertThat(composicoes.path("D798").path("reconciliacao").path("quantidadeComposta").decimalValue())
                .isEqualByComparingTo("6.253733");
        assertThat(composicoes.path("D797").path("reconciliacao").path("parcelas").get(1)
                .path("quantidadeAbsolutaFonte").decimalValue()).isEqualByComparingTo("0.014000");
    }

    @ParameterizedTest
    @CsvSource({"2026-01-01,2026-06-30", "2025-07-01,2026-06-30", "2025-01-01,2026-12-31"})
    void issue42NaoAnualizaCiclosCurtosOuQueAtravessamAnos(String inicio, String fim) throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(true, inicio, fim);
        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        postOk(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        JsonNode lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        JsonNode composicoes = resultadoDoMotor(lote.path("snapshots"), "BIOMASSA_QUEIMADA")
                .path("adaptacao").path("composicoesLegadas");
        JsonNode n2o = composicoes.path("D797");
        assertThat(n2o.path("somaNumericaLegada").decimalValue()).isEqualByComparingTo("5.395598");
        assertThat(n2o.path("reconciliacao").path("validacao").asText()).isEqualTo("PERIODO_ANUAL_INCOMPATIVEL");
        assertThat(n2o.path("reconciliacao").has("quantidadeComposta")).isFalse();
        assertThat(composicoes.path("D798").path("reconciliacao").path("quantidadeComposta").decimalValue())
                .isEqualByComparingTo("7.020399");
        assertThat(resultadoDoMotor(lote.path("snapshots"), "N2O_AR").path("resultado").path("n2oTotalKg").decimalValue())
                .isEqualByComparingTo("5.367598");
    }

    @Test
    void compartilhaQueimaEntreNitrogenioSemDuplicarOrigensEComposicoesLegadas() throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(true);
        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        assertThat(conclusao.getStatusCode()).withFailMessage("Conclusão retornou %s: %s",
                conclusao.getStatusCode(), conclusao.getBody()).isEqualTo(HttpStatus.OK);

        JsonNode lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        JsonNode biomassa = resultadoDoMotor(lote.path("snapshots"), "BIOMASSA_QUEIMADA");
        assertThat(biomassa.path("adaptacao").path("areaHa").decimalValue()).isEqualByComparingTo("2");
        assertThat(biomassa.path("resultado").path("massaQueimadaKg").decimalValue()).isEqualByComparingTo("400.000000");
        assertThat(biomassa.path("adaptacao").path("origensQueima")).hasSize(2)
                .allSatisfy(origem -> {
                    assertThat(origem.path("talhaoId").isTextual()).isTrue();
                    assertThat(origem.path("fonte").asText())
                            .isEqualTo("Registro de queima territorial Issue 29");
                });
        Set<String> talhoesComQueima = new java.util.HashSet<>();
        biomassa.path("adaptacao").path("origensQueima")
                .forEach(origem -> talhoesComQueima.add(origem.path("talhaoId").asText()));

        for (String motor : List.of("NITRATE_LEACHING", "N2O_AR")) {
            JsonNode snapshot = resultadoDoMotor(lote.path("snapshots"), motor);
            assertThat(snapshot.path("adaptacao").path("areaHa").decimalValue()).isEqualByComparingTo("2");
            var origensQueima = assertThat(snapshot.path("adaptacao").path("origensAplicacoes"))
                    .filteredOn(origem -> "QUEIMA".equals(origem.path("tipo").asText()))
                    .hasSize(2)
                    .allSatisfy(origem -> {
                        assertThat(origem.path("talhaoId").isTextual()).isTrue();
                        assertThat(origem.path("fonte").asText())
                                .isEqualTo("Registro de queima territorial Issue 29");
                    });
            origensQueima.extracting(origem -> origem.path("talhaoId").asText())
                    .containsExactlyInAnyOrderElementsOf(talhoesComQueima);

            if ("NITRATE_LEACHING".equals(motor)) {
                assertThat(snapshot.path("resultado").path("nitratoLciKgNo3HaAno").decimalValue())
                        .isEqualByComparingTo("130.192422");
                BigDecimal nitratoTecnicoPorTalhao = new BigDecimal("304.103985")
                        .divide(BigDecimal.valueOf(2), 6, RoundingMode.HALF_UP);
                assertThat(snapshot.path("resultado").path("nitratoTotalTecnicoKgNo3TalhaoAno").decimalValue())
                        .isEqualByComparingTo(nitratoTecnicoPorTalhao.multiply(BigDecimal.valueOf(2)));
            }
        }

        // Issue 27 documents 2 ha / 6 t and the independent NO2 oracle as 2.743533 kg/ha;
        // the canonical cycle total is 5.487066 kg, while D54 remains kg/ha in the legacy projection.
        JsonNode no2 = resultadoDoMotor(lote.path("snapshots"), "NO2");
        assertThat(no2.path("resultado").path("hectaresTalhao").decimalValue()).isEqualByComparingTo("2");
        assertThat(no2.path("resultado").path("emissaoNo2KgHa").decimalValue()).isEqualByComparingTo("2.743533");
        assertThat(no2.path("resultado").path("emissaoNo2KgTalhao").decimalValue()).isEqualByComparingTo("5.487066");
        JsonNode n2o = resultadoDoMotor(lote.path("snapshots"), "N2O_AR");
        assertThat(n2o.path("resultado").path("hectaresTalhao").decimalValue()).isEqualByComparingTo("2");
        // Each 1-ha territorial subexecution rounds at six decimals before the aggregate.
        // ADR 0030 revises the Issue 27 oracle: rounded components total 3.493814 + 1.873784 = 5.367598;
        // splitting each component over the two 1-ha recortes gives the same independent
        // per-recorte expectation, whereas the consolidated motor retains 5.367597.
        BigDecimal n2oPorTalhao = new BigDecimal("3.493814").divide(BigDecimal.valueOf(2))
                .add(new BigDecimal("1.873784").divide(BigDecimal.valueOf(2)));
        BigDecimal n2oTerritorialEsperado = n2oPorTalhao.multiply(BigDecimal.valueOf(2));
        assertThat(n2o.path("resultado").path("n2oTotalKg").decimalValue())
                .isEqualByComparingTo(n2oTerritorialEsperado);

        JsonNode composicoes = biomassa.path("adaptacao").path("composicoesLegadas");
        assertThat(composicoes.path("regraNoX").asText()).contains("NOx").doesNotContain("NO2 + NO2");
        assertThat(composicoes.path("D798").path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(composicoes.path("D798").path("validacao").asText()).isEqualTo("DIAGNOSTICO_LEGADO");
        assertThat(composicoes.path("D798").path("unidadeSoma").asText()).isEqualTo("BASES_DISTINTAS");
        assertThat(composicoes.path("D798").has("quantidadeComposta")).isFalse();
        assertThat(composicoes.path("D798").path("componentes"))
                .extracting(item -> item.path("codigoFluxo").asText())
                .containsExactlyInAnyOrder("NO2_AR", "NOX_BIOMASSA_AR");
        assertThat(composicoes.path("D798").path("componentes"))
                .extracting(item -> item.path("substancia").asText())
                .containsExactlyInAnyOrder("NO2", "NOx");
        assertThat(composicoes.path("D798").path("componentes"))
                .filteredOn(item -> "NO2_AR".equals(item.path("codigoFluxo").asText()))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.path("quantidadeFonte").decimalValue()).isEqualByComparingTo("2.743533");
                    assertThat(item.path("unidade").asText()).isEqualTo("kg/ha");
                    assertThat(item.path("campoOrigem").asText()).isEqualTo("D54");
                });
        assertThat(composicoes.path("D798").path("componentes"))
                .filteredOn(item -> "NOX_BIOMASSA_AR".equals(item.path("codigoFluxo").asText()))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.path("quantidadeFonte").decimalValue()).isEqualByComparingTo("1");
                    assertThat(item.path("unidade").asText()).isEqualTo("kg");
                    assertThat(item.path("campoOrigem").asText()).isEqualTo("G216");
                });
        assertThat(composicoes.path("D798").path("somaNumericaLegada").decimalValue())
                .isEqualByComparingTo("3.743533");
        assertThat(composicoes.path("D797").path("situacao").asText()).isEqualTo("ATUAL");
        assertThat(composicoes.path("D797").path("validacao").asText()).isEqualTo("DIAGNOSTICO_LEGADO");
        assertThat(composicoes.path("D797").path("unidadeSoma").asText()).isEqualTo("BASES_DISTINTAS");
        assertThat(composicoes.path("D797").has("quantidadeComposta")).isFalse();
        assertThat(composicoes.path("D797").path("componentes"))
                .extracting(item -> item.path("codigoFluxo").asText())
                .containsExactlyInAnyOrder("N2O_AR", "N2O_BIOMASSA_AR");
        assertThat(composicoes.path("D797").path("componentes"))
                .filteredOn(item -> "N2O_AR".equals(item.path("codigoFluxo").asText()))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.path("quantidadeFonte").decimalValue()).isEqualByComparingTo(n2oTerritorialEsperado);
                    assertThat(item.path("unidade").asText()).isEqualTo("kg");
                    assertThat(item.path("baseTemporal").asText()).isEqualTo("ANUAL");
                });
        assertThat(composicoes.path("D797").path("componentes"))
                .filteredOn(item -> "N2O_BIOMASSA_AR".equals(item.path("codigoFluxo").asText()))
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.path("quantidadeFonte").decimalValue()).isEqualByComparingTo("0.028");
                    assertThat(item.path("unidade").asText()).isEqualTo("kg");
                    assertThat(item.path("baseTemporal").asText()).isEqualTo("EVENTO");
                });
        assertThat(composicoes.path("D797").path("somaNumericaLegada").decimalValue())
                .isEqualByComparingTo(n2oTerritorialEsperado.add(new BigDecimal("0.028")));
        assertThat(composicoes.path("D798").path("alerta").asText()).contains("unidades");
        assertThat(composicoes.path("D797").path("alerta").asText()).contains("períodos de cálculo diferentes");

        JsonNode previa = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        JsonNode contribuicoes = previa.path("contribuicoes");
        assertThat(contribuicoes)
                .filteredOn(item -> "BIOMASSA_QUEIMADA".equals(item.path("motor").asText()))
                .extracting(item -> item.path("codigoFluxo").asText())
                .containsExactlyInAnyOrder("CO2_BIOMASSA_AR", "CO_BIOMASSA_AR", "CH4_BIOMASSA_AR",
                        "N2O_BIOMASSA_AR", "NOX_BIOMASSA_AR");
        assertThat(contribuicoes)
                .filteredOn(item -> "BIOMASSA_QUEIMADA".equals(item.path("motor").asText()))
                .allSatisfy(item -> {
                    assertThat(item.path("areaAtividadeHa").decimalValue()).isEqualByComparingTo("2");
                    assertThat(item.path("producaoRealTon").decimalValue()).isEqualByComparingTo("6");
                    assertThat(item.path("compartimento").asText()).isEqualTo("AR");
                    assertThat(item.path("subcompartimento").asText()).isEqualTo("NAO_ESPECIFICADO");
                    assertThat(item.path("baseTemporal").asText()).isEqualTo("EVENTO");
                });
        assertThat(contribuicoes)
                .filteredOn(item -> "NOx".equals(item.path("substancia").asText()))
                .filteredOn(item -> "NO2_AR".equals(item.path("codigoFluxo").asText()))
                .isEmpty();
    }

    @Test
    void bloqueiaEscoposSobrepostosDeQueimaDistribuidaEAplicacaoConsolidada() throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(true);
        ObjectNode etapa = (ObjectNode) caso.documento().path("etapas").get(0);
        JsonNode entradasConsolidadas = etapa.path("recortes").get(0).path("entradas").deepCopy();
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        etapa.set("entradas", entradasConsolidadas);
        etapa.remove("recortes");
        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        assertThat(postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3)).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        JsonNode lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        resultadoDoMotor(lote.path("snapshots"), "BIOMASSA_QUEIMADA");
        assertThat(lote.path("snapshots")).noneMatch(snapshot ->
                Set.of("NITRATE_LEACHING", "N2O_AR").contains(snapshot.path("motor").asText()));
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "NITRATE_LEACHING").path("motivo").asText())
                .contains("escopos", "queima");
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "N2O_AR").path("decisao").asText())
                .isEqualTo("BLOQUEADO_POR_DEPENDENCIA");
        JsonNode previa = getOk("/api/trabalho/revisoes/" + caso.revisaoId() + "/previa", caso.token());
        assertThat(previa.path("contribuicoes")).noneMatch(item ->
                Set.of("NITRATE_LEACHING", "N2O_AR").contains(item.path("motor").asText()));
    }

    @Test
    void bloqueiaNitrogenioQuandoQueimaConsolidadaPositivaSeriaReplicadaNosTalhoes() throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(false);
        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        assertThat(conclusao.getStatusCode()).withFailMessage("Conclusão retornou %s: %s",
                conclusao.getStatusCode(), conclusao.getBody()).isEqualTo(HttpStatus.OK);

        JsonNode lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        resultadoDoMotor(lote.path("snapshots"), "BIOMASSA_QUEIMADA");
        assertThat(lote.path("snapshots")).noneMatch(snapshot ->
                Set.of("NITRATE_LEACHING", "N2O_AR").contains(snapshot.path("motor").asText()));
        JsonNode nitrateAvaliacao = resultadoDoMotor(lote.path("avaliacoes"), "NITRATE_LEACHING");
        assertThat(nitrateAvaliacao.path("decisao").asText()).isEqualTo("BLOQUEADO_POR_DEPENDENCIA");
        assertThat(nitrateAvaliacao.path("motivo").asText()).contains("distribua");
        assertThat(nitrateAvaliacao.hasNonNull("snapshotId")).isFalse();
        JsonNode n2oAvaliacao = resultadoDoMotor(lote.path("avaliacoes"), "N2O_AR");
        assertThat(n2oAvaliacao.path("decisao").asText()).isEqualTo("BLOQUEADO_POR_DEPENDENCIA");
        assertThat(n2oAvaliacao.path("motivo").asText()).contains("lixiviação de nitrato");
        assertThat(n2oAvaliacao.hasNonNull("snapshotId")).isFalse();
        JsonNode composicao = resultadoDoMotor(lote.path("snapshots"), "BIOMASSA_QUEIMADA")
                .path("adaptacao").path("composicoesLegadas").path("D797").path("reconciliacao");
        assertThat(composicao.path("validacao").asText()).isEqualTo("PENDENTE_COMPONENTE_OBRIGATORIO");
        assertThat(composicao.has("quantidadeComposta")).isFalse();
    }

    @Test
    void permiteCalculoDeNitrogenioQuandoQueimaConsolidadaNaoOcorreu() throws Exception {
        Caso caso = prepararCicloTerritorialComNitrogenio(false);
        ObjectNode consolidada = (ObjectNode) caso.documento().path("queima").path("consolidada");
        consolidada.put("declaracao", "NAO_OCORREU");
        consolidada.remove("areaQueimadaHa");
        consolidada.remove("massaCombustivelKgHa");
        consolidada.remove("tipoResiduo");
        consolidada.remove("categoriaFatorEmissao");
        consolidada.remove("fonte");

        putOk(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        var conclusao = postResponse(caso.caminho() + "/conclusao", caso.token(), conclusao(2, 3));
        assertThat(conclusao.getStatusCode()).withFailMessage("Conclusão retornou %s: %s",
                conclusao.getStatusCode(), conclusao.getBody()).isEqualTo(HttpStatus.OK);

        JsonNode lote = getOk(caso.caminho() + "/resultados", caso.token()).get(0);
        resultadoDoMotor(lote.path("snapshots"), "NITRATE_LEACHING");
        resultadoDoMotor(lote.path("snapshots"), "N2O_AR");
        assertThat(resultadoDoMotor(lote.path("avaliacoes"), "BIOMASSA_QUEIMADA").path("situacao").asText())
                .isEqualTo("NAO_APLICAVEL");
    }

    @Test
    void rejeitaCamposLegadosDeQueimaQuandoBlocoCanonicoEstaPresente() throws Exception {
        Caso caso = prepararCicloComQueimaConsolidada();
        ObjectNode ambiental = caso.documento().putObject("contextoAmbiental")
                .put("tipoResiduoQueimado", "MAIZE_RESIDUES");
        ambiental.putObject("origens").put("tipoResiduoQueimado", "Registro legado Issue 29");

        var resposta = putResponse(caso.caminho() + "/documento", caso.token(), salvar(caso.documento(), 1));
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void preservaIdempotenciaVersaoEIsolamentoDoDocumentoDeQueimaPorHttp() throws Exception {
        Caso caso = prepararCicloComQueimaConsolidada();
        String outroUsuario = tokenUsuario("issue29-intruso-" + UUID.randomUUID() + "@agricycle.local");
        assertThat(getResponse(caso.caminho(), outroUsuario).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        Map<String, Object> comando = salvar(caso.documento(), 1);
        JsonNode primeiro = putOk(caso.caminho() + "/documento", caso.token(), comando);
        assertThat(primeiro.path("versao").asLong()).isEqualTo(2);
        assertThat(putOk(caso.caminho() + "/documento", caso.token(), comando)).isEqualTo(primeiro);
        assertThat(getOk(caso.caminho(), caso.token()).path("versao").asLong()).isEqualTo(2);

        Map<String, Object> versaoAntiga = salvar(caso.documento(), 1);
        var conflito = putResponse(caso.caminho() + "/documento", caso.token(), versaoAntiga);
        assertThat(conflito.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(getResponse(caso.caminho(), outroUsuario).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    private Caso prepararCicloComQueimaConsolidada() throws Exception {
        String token = tokenUsuario("issue29-queima-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode projeto = postOk("/api/trabalho/projetos", token, Map.of(
                "nome", "Issue 29 Queima", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of(
                "nome", "Fazenda Issue 29", "areaTotal", "10", "areaProdutiva", "10", "talhoes", List.of(),
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()));
        JsonNode inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of(
                "nome", "Inventário Issue 29", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM",
                "solo", Map.of("ph", "6.5", "fonte", "Laudo de solo Issue 29"),
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));

        String revisao = inventario.path("revisao").path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String culturaCodigo = java.util.stream.StreamSupport.stream(
                        inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados").spliterator(), false)
                .filter(c -> "MAIZE".equals(c.path("perfil_fcr").asText())).findFirst()
                .orElseThrow().path("codigo").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "Queima de milho")
                .put("culturaCodigo", culturaCodigo).put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        documento.set("area", objectMapper.valueToTree(medida("2", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("6", "t")));

        // Um LUC zero fornece uma contribuição independente para o ciclo durante a aceitação;
        // o comportamento sob teste continua sendo observado exclusivamente pelo grafo HTTP da queima.
        ObjectNode luc = documento.putObject("contextoCarbono").putObject("lucBrluc");
        luc.set("taxa", objectMapper.valueToTree(medida("0", "tCO2/ha/ano")));

        ObjectNode queima = documento.putObject("queima").put("modo", "CONSOLIDADA");
        queima.putArray("recortes");
        queima.putObject("consolidada").put("id", UUID.randomUUID().toString())
                .put("declaracao", "INFORMADO")
                .set("areaQueimadaHa", objectMapper.valueToTree(medida("0.5", "ha")));
        queima.with("consolidada").set("massaCombustivelKgHa", objectMapper.valueToTree(medida("1000", "kg/ha")));
        queima.with("consolidada").put("tipoResiduo", "MAIZE_RESIDUES")
                .put("categoriaFatorEmissao", "AGRICULTURAL_RESIDUES")
                .put("fonte", "Registro de queima Issue 29");

        return new Caso(token, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), documento, revisao);
    }

    private Caso prepararCicloTerritorial() throws Exception {
        return prepararCicloTerritorial("2026-01-01", "2026-12-31");
    }

    private Caso prepararCicloTerritorial(String inicio, String fim) throws Exception {
        String token = tokenUsuario("issue29-territorial-" + UUID.randomUUID() + "@agricycle.local");
        JsonNode projeto = postOk("/api/trabalho/projetos", token, Map.of(
                "nome", "Issue 29 Queima territorial", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of(
                "nome", "Fazenda Issue 29 territorial", "areaTotal", "10", "areaProdutiva", "10",
                "talhoes", List.of(Map.of("nome", "Norte", "area", "1"), Map.of("nome", "Sul", "area", "1")),
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "versaoEsperada", 1,
                "chaveIdempotente", UUID.randomUUID()));
        List<String> talhaoIds = fazenda.path("talhoes").findValuesAsText("id");
        Map<String, Object> inventarioComando = new java.util.HashMap<>();
        inventarioComando.put("nome", "Inventário Issue 29 territorial");
        inventarioComando.put("dataInicial", inicio);
        inventarioComando.put("dataFinal", fim);
        inventarioComando.put("modoTerritorial", "COM_TALHOES");
        inventarioComando.put("talhaoIds", talhaoIds);
        inventarioComando.put("condicaoClimatica", "WARM");
        inventarioComando.put("precipitacao", Map.of("valor", "1000", "unidade", "mm/ano", "fonte", "Estação Issue 29"));
        inventarioComando.put("solo", Map.of("ph", "6.5", "fonte", "Laudo Issue 29",
                "teorArgilaPercentual", Map.of("valor", "30", "unidade", "%", "fonte", "Laudo Issue 29"),
                "carbonoOrganicoSolo", Map.of("valor", "30", "unidade", "t C/ha", "fonte", "Laudo Issue 29")));
        inventarioComando.put("versaoEsperada", 1);
        inventarioComando.put("chaveIdempotente", UUID.randomUUID());
        JsonNode inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, inventarioComando);

        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String culturaCodigo = java.util.stream.StreamSupport.stream(
                        inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados").spliterator(), false)
                .filter(c -> "MAIZE".equals(c.path("perfil_fcr").asText())).findFirst()
                .orElseThrow().path("codigo").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "Queima territorial de milho")
                .put("culturaCodigo", culturaCodigo).put("dataInicial", inicio).put("dataFinal", fim);
        documento.set("area", objectMapper.valueToTree(medida("2", "ha")));
        documento.set("producao", objectMapper.valueToTree(medida("6", "t")));
        ArrayNode ids = documento.putArray("talhaoIds");
        ArrayNode areas = documento.putArray("areasTalhoes");
        for (String talhaoId : talhaoIds) {
            ids.add(talhaoId);
            areas.addObject().put("talhaoId", talhaoId).set("area", objectMapper.valueToTree(medida("1", "ha")));
        }

        ObjectNode luc = documento.putObject("contextoCarbono").putObject("lucBrluc");
        luc.set("taxa", objectMapper.valueToTree(medida("0", "tCO2/ha/ano")));
        ObjectNode queima = documento.putObject("queima").put("modo", "DISTRIBUIDA");
        ArrayNode recortes = queima.putArray("recortes");
        for (String talhaoId : talhaoIds) adicionarRecorteQueima(recortes, talhaoId, "0.25", "1000");
        return new Caso(token, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), documento,
                inventario.path("revisao").path("id").asText());
    }

    private void adicionarRecorteQueima(ArrayNode recortes, String talhaoId, String area, String massa) {
        ObjectNode recorte = recortes.addObject().put("talhaoId", talhaoId).put("id", UUID.randomUUID().toString())
                .put("declaracao", "INFORMADO");
        recorte.set("areaQueimadaHa", objectMapper.valueToTree(medida(area, "ha")));
        recorte.set("massaCombustivelKgHa", objectMapper.valueToTree(medida(massa, "kg/ha")));
        recorte.put("tipoResiduo", "MAIZE_RESIDUES").put("categoriaFatorEmissao", "AGRICULTURAL_RESIDUES")
                .put("fonte", "Registro de queima territorial Issue 29");
    }

    private Caso prepararCicloTerritorialComNitrogenio(boolean queimaDistribuida) throws Exception {
        return prepararCicloTerritorialComNitrogenio(queimaDistribuida, "2026-01-01", "2026-12-31");
    }

    private Caso prepararCicloTerritorialComNitrogenio(boolean queimaDistribuida, String inicio, String fim) throws Exception {
        Caso caso = prepararCicloTerritorial(inicio, fim);
        ObjectNode documento = caso.documento();
        List<String> talhaoIds = new java.util.ArrayList<>();
        documento.path("talhaoIds").forEach(id -> talhaoIds.add(id.asText()));

        documento.set("producao", objectMapper.valueToTree(medida("", "t")));
        ObjectNode producao = documento.putObject("producaoTerritorial").put("modo", "DISTRIBUIDA");
        ArrayNode parcelas = producao.putArray("parcelas");
        for (String talhaoId : talhaoIds) {
            parcelas.addObject().put("talhaoId", talhaoId).put("declaracao", "INFORMADO")
                    .set("quantidade", objectMapper.valueToTree(medida("3", "t")));
        }

        ObjectNode ambiente = documento.putObject("contextoAmbiental")
                .put("baseProducao", "MASSA_FRESCA").put("tipoSoloOrganico", "SELECT");
        ObjectNode origens = ambiente.putObject("origens")
                .put("baseProducao", "Pesagem da produção fresca Issue 29")
                .put("tipoSoloOrganico", "Laudo de solo mineral Issue 29");
        dado(ambiente, origens, "irrigacaoMmAno", "0", "mm/ano");
        dado(ambiente, origens, "profundidadeRaizM", "1", "m");
        dado(ambiente, origens, "nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha");
        dado(ambiente, origens, "nitrogenioPastejoCppKgN", "0", "kg N");
        dado(ambiente, origens, "nitrogenioPastejoSoKgN", "0", "kg N");
        dado(ambiente, origens, "fracaoResiduosRemovida", "0", "fracao");
        dado(ambiente, origens, "fracaoAreaRenovadaAnualmente", "1", "fracao");
        dado(ambiente, origens, "perdaCarbonoSoloTC", "0", "t C");
        dado(ambiente, origens, "relacaoCnMateriaOrganicaSolo", "15", "C/N");
        dado(ambiente, origens, "areaSoloOrganicoHa", "0", "ha");

        ArrayNode etapas = documento.putArray("etapas");
        ObjectNode etapa = etapas.addObject().put("id", UUID.randomUUID().toString())
                .put("tipo", "FERTILIZACAO_BASE").put("nome", "Ureia territorial Issue 29")
                .put("declaracao", "INFORMADO");
        ObjectNode fonte = etapa.putObject("fonte").put("modo", "DISTRIBUIDA");
        ArrayNode idsFonte = fonte.putArray("talhaoIds");
        talhaoIds.forEach(idsFonte::add);
        etapa.putArray("entradas");
        ArrayNode recortes = etapa.putArray("recortes");
        for (String talhaoId : talhaoIds) {
            ObjectNode recorte = recortes.addObject().put("talhaoId", talhaoId).put("declaracao", "INFORMADO");
            ObjectNode entrada = recorte.putArray("entradas").addObject()
                    .put("id", UUID.randomUUID().toString()).put("produto", "Urea")
                    .put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
            entrada.set("quantidade", objectMapper.valueToTree(medida("100", "kg/ha")));
            entrada.putObject("mineral").put("grupo", "UREA");
            ObjectNode vinhaca = recorte.withArray("entradas").addObject()
                    .put("id", UUID.randomUUID().toString()).put("produto", "Vinhaça")
                    .put("tipo", "VINHACA").put("declaracao", "INFORMADO");
            vinhaca.set("quantidade", objectMapper.valueToTree(medida("120", "m3/ha")));
            vinhaca.putObject("vinhaca").put("origemTeorN", "PADRAO_BR");
        }

        if (!queimaDistribuida) {
            ObjectNode queima = documento.putObject("queima").put("modo", "CONSOLIDADA");
            queima.putArray("recortes");
            queima.putObject("consolidada").put("id", UUID.randomUUID().toString())
                    .put("declaracao", "INFORMADO")
                    .set("areaQueimadaHa", objectMapper.valueToTree(medida("0.5", "ha")));
            queima.with("consolidada").set("massaCombustivelKgHa", objectMapper.valueToTree(medida("1000", "kg/ha")));
            queima.with("consolidada").put("tipoResiduo", "MAIZE_RESIDUES")
                    .put("categoriaFatorEmissao", "AGRICULTURAL_RESIDUES")
                    .put("fonte", "Registro de queima consolidada Issue 29");
        }
        return caso;
    }

    private void dado(ObjectNode ambiente, ObjectNode origens, String campo, String valor, String unidade) {
        ambiente.set(campo, objectMapper.valueToTree(medida(valor, unidade)));
        origens.put(campo, "Registro agrícola Issue 29");
    }

    private Map<String, Object> medida(String valor, String unidade) {
        return Map.of("valor", valor, "unidade", unidade, "escala", 6);
    }

    private Map<String, Object> salvar(JsonNode documento, long versao) {
        return Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(),
                "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
    }

    private Map<String, Object> conclusao(long ciclo, long revisao) {
        return Map.of("versaoEsperada", ciclo, "revisaoVersaoEsperada", revisao,
                "chaveIdempotente", UUID.randomUUID());
    }

    private record Caso(String token, String caminho, ObjectNode documento, String revisaoId) { }
}
