package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

/** A consulta de requisitos não grava nem calcula o Ciclo. */
class RequisitosQueimaIntegrationTest extends IntegrationTestSupport {
    @Test
    void orientaDeclaracaoAusenteSemCalcularOuMudarVersoes() throws Exception {
        var caso = preparar(false);
        var antes = getOk(caso.path(), caso.token());
        var auditoria = getOk(caso.auditoria(), caso.token());
        var leitura = getOk(caso.path() + "/requisitos-calculo", caso.token());
        var queima = resultadoDoMotor(leitura.path("calculos"), "BIOMASSA_QUEIMADA");
        assertThat(queima.path("cobertura").asText()).isEqualTo("DISPONIVEL");
        assertThat(queima.path("aplicabilidade").asText()).isEqualTo("INDETERMINADA");
        assertThat(queima.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(queima.path("situacaoResultado").asText()).isEqualTo("NAO_CALCULADO");
        assertThat(requisito(queima, "DECLARACAO_QUEIMA").at("/destino/secao").asText()).isEqualTo("QUEIMA");
        assertThat(getOk(caso.path(), caso.token())).isEqualTo(antes);
        assertThat(getOk(caso.auditoria(), caso.token())).isEqualTo(auditoria);
        assertThat(getOk(caso.path() + "/resultados", caso.token())).isEmpty();
        assertThat(getOk(caso.path() + "/requisitos-calculo", caso.token())).isEqualTo(leitura);
    }

    @Test
    void coletaPendenciasDaOcorrenciaEConfereCalculoAutomaticoComOraculoIndependente() throws Exception {
        var caso = preparar(false);
        var bloco = caso.documento().putObject("queima").put("modo", "CONSOLIDADA"); bloco.putArray("recortes");
        var ocorrencia = bloco.putObject("consolidada").put("id", UUID.randomUUID().toString()).put("declaracao", "INFORMADO");
        ocorrencia.set("areaQueimadaHa", medida("0", "ha"));
        salvar(caso, 1);
        var diagnostico = queima(caso);
        assertThat(requisito(diagnostico, "AREA_QUEIMADA").path("situacao").asText()).isEqualTo("INVALIDO");
        for (String codigo : List.of("MASSA_SECA_QUEIMA", "TIPO_RESIDUO_QUEIMA", "CATEGORIA_QUEIMA"))
            assertThat(requisito(diagnostico, codigo).path("situacao").asText()).isEqualTo("AUSENTE");
        assertThat(requisito(diagnostico, "MASSA_SECA_QUEIMA").at("/destino/entradaId")).isEqualTo(ocorrencia.path("id"));
        ocorrencia.set("areaQueimadaHa", medida("0.5", "ha")); ocorrencia.set("massaCombustivelKgHa", medida("1000", "kg/ha"));
        ocorrencia.put("tipoResiduo", "MAIZE_RESIDUES").put("categoriaFatorEmissao", "AGRICULTURAL_RESIDUES").put("fonte", "Registro da safra");
        // A etapa é declarada; nenhum dado de queima é duplicado no contexto de nitrogênio.
        var etapa = caso.documento().putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação").put("declaracao", "NAO_OCORREU");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of()))); etapa.putArray("entradas");
        salvar(caso, 2);
        diagnostico = queima(caso);
        assertThat(diagnostico.path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(diagnostico.path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(requisito(diagnostico, "FATOR_COMBUSTAO").at("/origem/valor").asText()).isEqualTo("0.8");
        assertThat(requisito(diagnostico, "AREA_QUEIMADA").path("consumidores")).anySatisfy(c -> assertThat(c.asText()).isEqualTo("NITRATE_LEACHING"));
        var lotes = getOk(caso.path() + "/resultados", caso.token());
        var resultado = resultadoDoMotor(lotes.get(lotes.size() - 1).path("snapshots"), "BIOMASSA_QUEIMADA").path("resultado");
        assertThat(resultado.path("massaQueimadaKg").decimalValue()).isEqualByComparingTo("400");
        assertThat(resultado.at("/emissoes/noxKg").decimalValue()).isEqualByComparingTo("1");
        assertThat(resultado.at("/emissoes/n2oKg").decimalValue()).isEqualByComparingTo("0.028");
        assertThat(queima(caso).path("cobertura").asText()).isEqualTo("DISPONIVEL");
        assertThat(getOk(caso.path() + "/resultados", caso.token())).isEqualTo(lotes);
    }

    private JsonNode salvar(Caso caso, long versao) throws Exception { return putOk(caso.path() + "/documento", caso.token(), Map.of("documento", caso.documento(), "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID())); }
    private JsonNode queima(Caso caso) throws Exception { return resultadoDoMotor(getOk(caso.path() + "/requisitos-calculo", caso.token()).path("calculos"), "BIOMASSA_QUEIMADA"); }

    @Test
    void exigeCoberturaDeTodosTalhoesSemTransformarAusenciaEmNaoOcorrencia() throws Exception {
        var caso = preparar(true);
        var queima = caso.documento().putObject("queima").put("modo", "DISTRIBUIDA");
        var recortes = queima.putArray("recortes");
        var primeiro = recortes.addObject().put("talhaoId", caso.talhoes().get(0)).put("id", UUID.randomUUID().toString()).put("declaracao", "NAO_OCORREU");
        salvar(caso, 1);
        var leitura = queima(caso);
        assertThat(leitura.path("aplicabilidade").asText()).isEqualTo("INDETERMINADA");
        assertThat(leitura.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(leitura.path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("DECLARACAO_QUEIMA");
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
            assertThat(r.at("/destino/talhaoId").asText()).isEqualTo(caso.talhoes().get(1));
        });
        assertThat(getOk(caso.path() + "/resultados", caso.token())).isEmpty();
        recortes.addObject().put("talhaoId", caso.talhoes().get(1)).put("id", UUID.randomUUID().toString()).put("declaracao", "NAO_OCORREU");
        salvar(caso, 2);
        assertThat(queima(caso).path("aplicabilidade").asText()).isEqualTo("NAO_APLICAVEL");
        assertThat(queima(caso).path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        var lotes = getOk(caso.path() + "/resultados", caso.token());
        assertThat(lotes).hasSize(1);
        assertThat(lotes.get(0).path("cicloVersao").asLong()).isEqualTo(3);
        assertThat(resultadoDoMotor(lotes.get(0).path("avaliacoes"), "BIOMASSA_QUEIMADA").path("situacao").asText()).isEqualTo("NAO_APLICAVEL");
        primeiro.set("massaCombustivelKgHa", medida("1000", "kg/ha"));
        salvar(caso, 3);
        assertThat(queima(caso).path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(queima(caso).path("aplicabilidade").asText()).isNotEqualTo("NAO_APLICAVEL");
        assertThat(getOk(caso.path() + "/resultados", caso.token())).isEqualTo(lotes);
    }

    @Test
    void distribuicaoSemTalhoesParticipantesNaoPrometeDadosSuficientes() throws Exception {
        var caso = preparar(true);
        caso.documento().putArray("talhaoIds"); caso.documento().putArray("areasTalhoes");
        caso.documento().putObject("queima").put("modo", "DISTRIBUIDA").putArray("recortes");
        salvar(caso, 1);
        var leitura = queima(caso);
        assertThat(leitura.path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(requisito(leitura, "COBERTURA_QUEIMA").at("/destino/campo").asText()).isEqualTo("areasTalhoes");
    }

    @Test
    void orientaNormalizacaoCompartilhadaUmaVezSemAceitarPrecisaoInvalida() throws Exception {
        var caso = preparar(true);
        var recortes = caso.documento().putObject("queima").put("modo", "DISTRIBUIDA").putArray("recortes");
        for (String talhao : caso.talhoes()) {
            var ocorrencia = recortes.addObject().put("id", UUID.randomUUID().toString()).put("talhaoId", talhao).put("declaracao", "INFORMADO")
                    .put("tipoResiduo", "MAIZE_RESIDUES").put("categoriaFatorEmissao", "AGRICULTURAL_RESIDUES").put("fonte", "Registro da safra");
            ocorrencia.set("areaQueimadaHa", medida("0.5", "ha")); ocorrencia.set("massaCombustivelKgHa", medida("1000", "kg/ha"));
        }
        caso.documento().set("producao", medida("", "t"));
        salvar(caso, 1);
        var leitura = queima(caso);
        assertThat(leitura.path("requisitos")).filteredOn(r -> r.path("codigo").asText().equals("PRODUCAO_QUEIMA")).hasSize(1);
        caso.documento().set("producao", medida("6.0000001", "t"));
        salvar(caso, 2);
        assertThat(requisito(queima(caso), "PRODUCAO_QUEIMA").path("situacao").asText()).isEqualTo("INVALIDO");
        caso.documento().set("producao", medida("6", "t"));
        caso.documento().set("area", medida("2.0000001", "ha"));
        salvar(caso, 3);
        assertThat(queima(caso).path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(getOk(caso.path() + "/resultados", caso.token())).isEmpty();
    }

    private Caso preparar(boolean territorial) throws Exception {
        String token = tokenUsuario("queima-orientada@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Queima orientada", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of("nome", "Fazenda", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", territorial ? List.of(Map.of("nome", "A", "area", "5"), Map.of("nome", "B", "area", "5")) : List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var ids = java.util.stream.StreamSupport.stream(fazenda.path("talhoes").spliterator(), false).map(t -> t.path("id").asText()).toList();
        var inv = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of("nome", "Safra", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", territorial ? "COM_TALHOES" : "SEM_TALHOES", "talhaoIds", ids, "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var ciclo = postOk("/api/trabalho/revisoes/" + inv.at("/revisao/id").asText() + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode doc = ciclo.path("documento").deepCopy();
        doc.put("nome", "Milho").put("culturaCodigo", "maize").put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        doc.set("area", medida("2", "ha")); doc.set("producao", medida("6", "t"));
        doc.set("talhaoIds", objectMapper.valueToTree(ids));
        if (territorial) { var areas = doc.putArray("areasTalhoes"); ids.forEach(id -> areas.addObject().put("talhaoId", id).set("area", medida("1", "ha"))); }
        return new Caso(token, "/api/trabalho/ciclos/" + ciclo.path("id").asText(), "/api/trabalho/projetos/" + projeto.path("id").asText() + "/auditoria", doc, ids);
    }
    private JsonNode medida(String valor, String unidade) { return objectMapper.valueToTree(Map.of("valor", valor, "unidade", unidade, "escala", 6)); }
    private JsonNode requisito(JsonNode calculo, String codigo) { return java.util.stream.StreamSupport.stream(calculo.path("requisitos").spliterator(), false).filter(r -> codigo.equals(r.path("codigo").asText())).findFirst().orElseThrow(); }
    private record Caso(String token, String path, String auditoria, ObjectNode documento, List<String> talhoes) { }
}
