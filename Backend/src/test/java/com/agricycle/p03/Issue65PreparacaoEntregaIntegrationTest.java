package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

class Issue65PreparacaoEntregaIntegrationTest extends IntegrationTestSupport {
    @Test
    void qualidadeLegadaPermaneceCompativelSemExigirCompletudeNoMvp() throws Exception {
        var f = preparar(); var ciclo = concluir(f);
        var previa = getOk(f.path + "/previa", f.token);
        var resultados = getOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/resultados", f.token);
        String fluxo = previa.path("contribuicoes").get(0).path("id").asText();
        var qualidade = objectMapper.valueToTree(Map.of("confiabilidade", 1, "completude", 2, "diferencaTemporal", 3,
                "diferencaGeografica", 4, "diferencaTecnologica", 5, "comentario", "Conferido na safra", "tipoDado", "Calculado",
                "incertezaTipo", "Não quantificada", "incertezaParametros", "Sem estimativa disponível"));
        var salvo = putOk(f.path + "/qualidade/" + fluxo, f.token, Map.of("versaoEsperada", 4, "chaveIdempotente", UUID.randomUUID(), "dados", qualidade));
        assertThat(salvo.path("pendencias")).noneMatch(p -> fluxo.equals(p.path("contribuicaoId").asText()));
        assertThat(salvo.at("/qualidades/0/dados/fonte").isMissingNode()).isTrue();
        ((ObjectNode) qualidade).put("fonte", "Fonte do fluxo anterior");
        var antigo = putOk(f.path + "/qualidade/" + fluxo, f.token, Map.of("versaoEsperada", 5, "chaveIdempotente", UUID.randomUUID(), "dados", qualidade));
        assertThat(antigo.at("/qualidades/0/dados/fonte").asText()).isEqualTo("Fonte do fluxo anterior");
        ((ObjectNode) qualidade).remove("fonte");
        ((ObjectNode) qualidade).put("comentario", "Avaliação revista sem reenviar fonte");
        var comando = Map.of("versaoEsperada", 6, "chaveIdempotente", UUID.randomUUID(), "dados", qualidade);
        var atualizado = putOk(f.path + "/qualidade/" + fluxo, f.token, comando);
        assertThat(atualizado.at("/qualidades/0/dados/fonte").asText()).isEqualTo("Fonte do fluxo anterior");
        assertThat(atualizado.at("/qualidades/0/dados/comentario").asText()).isEqualTo("Avaliação revista sem reenviar fonte");
        assertThat(atualizado.at("/qualidades/0/atual").asBoolean()).isTrue();
        assertThat(putOk(f.path + "/qualidade/" + fluxo, f.token, comando)).isEqualTo(atualizado);
        assertThat(getOk(f.path + "/preparacao-entrega", f.token)).isEqualTo(atualizado);
        for (Object nota : List.of(0, 6, 1.5)) assertThat(putResponse(f.path + "/qualidade/" + fluxo, f.token,
                Map.of("versaoEsperada", 7, "chaveIdempotente", UUID.randomUUID(), "dados", Map.of("completude", nota))).getStatusCode().value()).isEqualTo(422);
        ((ObjectNode) qualidade).put("incertezaParametros", "");
        var incompleto = putOk(f.path + "/qualidade/" + fluxo, f.token, Map.of("versaoEsperada", 7, "chaveIdempotente", UUID.randomUUID(), "dados", qualidade));
        assertThat(incompleto.path("pendencias")).noneMatch(p -> "qualidade".equals(p.path("grupo").asText()));
        assertThat(getOk(f.path + "/previa", f.token).path("subtotalValidado")).isEqualTo(previa.path("subtotalValidado"));
        assertThat(getOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/resultados", f.token)).isEqualTo(resultados);
    }

    @Test
    void finalizaComPreparacaoIncompletaECopiaMetadadosAntigosSemCopiarQualidadeOuResultados() throws Exception {
        var f = preparar(); var ciclo = concluir(f);
        var resultados = getOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/resultados", f.token);
        var dados = objectMapper.valueToTree(Map.of("metadados", Map.of("identificacao", "Safra original", "fonte", "Caderno preservado", "referencias", "Bibliografia preservada")));
        salvar(f, 4, dados);
        var ativa = objectMapper.valueToTree(Map.of("metadados", Map.of("identificacao", "Safra pronta")));
        var salvo = salvar(f, 5, ativa);
        var previa = getOk(f.path + "/previa", f.token);
        String fluxo = previa.path("contribuicoes").get(0).path("id").asText();
        putOk(f.path + "/qualidade/" + fluxo, f.token, Map.of("versaoEsperada", 6, "chaveIdempotente", UUID.randomUUID(), "dados", Map.of("fonte", "Fonte histórica do fluxo", "confiabilidade", 1)));
        var pronta = getOk(f.path + "/prontidao", f.token);
        assertThat(pronta.path("checklist")).hasSize(7).extracting(p -> p.path("codigo").asText()).containsExactly(
                "SEM_CICLOS_ATIVOS", "CICLOS_EM_RASCUNHO", "DADOS_AGRICOLAS_PENDENTES", "MOTORES_NAO_ATUAIS",
                "SEM_CONTRIBUICOES_NUMERICAS", "PUBLICACAO_BLOQUEADA", "CAPACIDADES_NAO_INTEGRADAS");
        assertThat(pronta.path("pronta").asBoolean()).isTrue();
        assertThat(pronta.path("bloqueios")).isEmpty();
        assertThat(pronta.path("preparacaoCompleta").asBoolean()).isTrue();
        assertThat(pronta.path("pendenciasEntrega")).noneMatch(p -> Set.of("fonte", "referencias").contains(p.path("campo").asText()));
        assertThat(previa.path("contribuicoes")).anyMatch(c -> "LUC_BRLUC".equals(c.path("motor").asText()) && c.path("quantidadeAbsoluta").decimalValue().signum() == 0);
        var comando = Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(), "versoesCiclos", pronta.path("versoesCiclos"), "chaveIdempotente", UUID.randomUUID());
        var oficial = postOk(f.path + "/finalizacao", f.token, comando);
        assertThat(postOk(f.path + "/finalizacao", f.token, comando)).isEqualTo(oficial);
        assertThat(oficial.path("exportacaoDisponivel").asBoolean()).isFalse();
        assertThat(oficial.has("downloadUrl")).isFalse();
        assertThat(oficial.at("/preparacaoEntrega/dados/metadados")).isEqualTo(salvo.at("/dados/metadados"));
        assertThat(oficial.at("/preparacaoEntrega/qualidades/0/dados/fonte").asText()).isEqualTo("Fonte histórica do fluxo");
        assertThat(getOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/resultados", f.token)).isEqualTo(resultados);
        assertThat(putResponse(f.path + "/preparacao-entrega", f.token, Map.of("versaoEsperada", 8, "chaveIdempotente", UUID.randomUUID(), "dados", ativa)).getStatusCode().value()).isEqualTo(409);
        String inventario = "/api/trabalho/inventarios/" + f.inventario.path("id").asText();
        var corrigida = postOk(inventario + "/revisoes", f.token, Map.of("versaoEsperada", 2, "origemRevisaoId", f.inventario.at("/revisao/id").asText(), "chaveIdempotente", UUID.randomUUID()));
        String copiaPath = "/api/trabalho/revisoes/" + corrigida.at("/revisao/id").asText();
        var copia = getOk(copiaPath + "/preparacao-entrega", f.token);
        assertThat(copia.path("dados")).isEqualTo(oficial.at("/preparacaoEntrega/dados"));
        assertThat(copia.path("qualidades")).isEmpty();
        assertThat(getOk(copiaPath + "/previa", f.token).path("contribuicoes")).isEmpty();
        var ciclos = getOk(copiaPath + "/ciclos", f.token).path("ciclos");
        assertThat(ciclos).hasSize(1);
        assertThat(getOk("/api/trabalho/ciclos/" + ciclos.get(0).path("id").asText() + "/resultados", f.token)).isEmpty();
        assertThat(getOk(inventario + "/resultado-oficial", f.token)).isEqualTo(oficial);
        assertThat(getOk(f.path + "/resultado-finalizado", f.token)).isEqualTo(oficial);
        var consulta = getOk(copiaPath + "/prontidao", f.token);
        assertThat(consulta.path("pronta").asBoolean()).isFalse();
        assertThat(consulta.path("bloqueios")).anyMatch(b -> "SEM_CONTRIBUICOES_NUMERICAS".equals(b.path("codigo").asText()));
    }

    @Test
    void payloadAtivoPreservaCitacoesAntigasMesmoSemReenviaLas() throws Exception {
        var f = preparar();
        var antigo = metadadosCompletos();
        ((ObjectNode) antigo.path("metadados")).put("fonte", "Caderno histórico").put("referencias", "Bibliografia histórica");
        var primeiro = salvar(f, 1, antigo);
        assertThat(primeiro.at("/dados/metadados/fonte").asText()).isEqualTo("Caderno histórico");
        var novo = metadadosCompletos();
        ((ObjectNode) novo.path("metadados")).put("identificacao", "Safra revista");
        var salvo = salvar(f, 2, novo);
        assertThat(salvo.at("/dados/metadados/fonte").asText()).isEqualTo("Caderno histórico");
        assertThat(salvo.at("/dados/metadados/referencias").asText()).isEqualTo("Bibliografia histórica");
        assertThat(salvo.at("/dados/metadados/identificacao").asText()).isEqualTo("Safra revista");
        assertThat(salvo.path("pendencias")).isEmpty();
        assertThat(getOk(f.path + "/preparacao-entrega", f.token)).isEqualTo(salvo);
        assertThat(putResponse(f.path + "/preparacao-entrega", f.token, Map.of("versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID(), "dados", novo)).getStatusCode().value()).isEqualTo(409);
        assertThat(putResponse(f.path + "/preparacao-entrega", tokenAdmin(), Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID(), "dados", novo)).getStatusCode().value()).isEqualTo(403);
        var outro = tokenUsuario("entrega-outro-" + UUID.randomUUID() + "@agricycle.local");
        assertThat(getResponse(f.path + "/preparacao-entrega", outro).getStatusCode().value()).isEqualTo(404);
        assertThat(putResponse(f.path + "/preparacao-entrega", f.token, Map.of("versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID(), "dados", Map.of("metadados", Map.of("campoDesconhecido", "x")))).getStatusCode().value()).isEqualTo(422);
        assertThat(getOk(f.path + "/preparacao-entrega", f.token)).isEqualTo(salvo);
    }

    @Test
    void naoSolicitaPreparacaoManualNemBloqueiaPorCamposHistoricosIncompletos() throws Exception {
        var f = preparar();
        var inicial = getOk(f.path + "/preparacao-entrega", f.token);
        assertThat(inicial.path("campos")).isEmpty();
        assertThat(inicial.path("pendencias")).isEmpty();
        assertThat(inicial.path("preparacaoCompleta").asBoolean()).isTrue();
        var dados = metadadosCompletos(); dados.remove("metadados");
        var salvo = salvar(f, 1, dados);
        assertThat(salvo.path("metadadosCompletos").asBoolean()).isTrue();
        assertThat(salvo.path("preparacaoCompleta").asBoolean()).isTrue();
        assertThat(salvo.path("pendencias")).isEmpty();
        assertThat(salvo.at("/dados/metadados/fonte").isMissingNode()).isTrue();
        assertThat(getOk(f.path + "/preparacao-entrega", f.token)).isEqualTo(salvo);
        var incompletos = dados.deepCopy();
        ((ObjectNode) incompletos.path("fluxoReferencia")).put("produto", "").put("quantidade", "0");
        var pendente = salvar(f, 2, incompletos);
        assertThat(pendente.path("pendencias")).isEmpty();
        assertThat(pendente.path("preparacaoCompleta").asBoolean()).isTrue();
    }

    @Test
    void salvarFluxoDeReferenciaPreservaTodosOsMetadadosJaRegistrados() throws Exception {
        var f = preparar();
        var anterior = salvar(f, 1, metadadosCompletos());
        var dados = objectMapper.createObjectNode();
        dados.set("fluxoReferencia", anterior.at("/dados/fluxoReferencia").deepCopy());
        ((ObjectNode) dados.path("fluxoReferencia")).put("nome", "Milho atualizado");
        var salvo = salvar(f, 2, dados);
        assertThat(salvo.at("/dados/metadados")).isEqualTo(anterior.at("/dados/metadados"));
        assertThat(salvo.at("/dados/fluxoReferencia/nome").asText()).isEqualTo("Milho atualizado");
        assertThat(salvo.path("preparacaoCompleta").asBoolean()).isTrue();
    }

    private JsonNode salvar(Fixture f, long versao, JsonNode dados) throws Exception {
        return putOk(f.path + "/preparacao-entrega", f.token, Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID(), "dados", dados));
    }
    private ObjectNode metadadosCompletos() {
        ObjectNode dados = objectMapper.createObjectNode(), metadados = dados.putObject("metadados");
        // Valores sintéticos explícitos; não são defaults fornecidos pelo produto.
        for (String campo : List.of("identificacao", "idioma", "administracao", "primarioOuReferencia", "coberturaTemporal",
                "coberturaTecnologica", "coberturaGeografica", "representatividade", "validade", "aplicacaoPretendida",
                "abordagemIcv", "cutoff", "agregacao", "fronteiraSistema", "conexoesIntermediarias", "multifuncionalidadeAlocacao",
                "tratamentoMudancaUsoTerra", "validacao", "metodoQualidadeDados", "bensCapital", "revisaoCritica")) metadados.put(campo, "Avaliação explícita da fixture");
        var fluxo = dados.putObject("fluxoReferencia");
        fluxo.put("codigo", "MILHO").put("nome", "Milho da safra").put("produto", "Milho").put("unidadeSi", "kg")
                .put("regraAlocacao", "Produção da safra").put("quantidade", "1");
        return dados;
    }
    private Map<String, Object> comando(long versao) { return Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()); }
    private ObjectNode medida(String valor, String unidade) { return objectMapper.createObjectNode().put("valor", valor).put("unidade", unidade).put("escala", 6); }
    private JsonNode concluir(Fixture f) throws Exception {
        var ciclo = postOk(f.path + "/ciclos", f.token, comando(1));
        var doc = (ObjectNode) ciclo.path("documento").deepCopy();
        doc.put("nome", "Milho anual").put("culturaCodigo", "maize").put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        doc.set("area", medida("2", "ha")); doc.set("producao", medida("6", "t"));
        var ambiente = doc.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA").put("tipoSoloOrganico", "SELECT");
        var origens = ambiente.putObject("origens").put("baseProducao", "Pesagem da fixture").put("tipoSoloOrganico", "Laudo da fixture");
        for (String[] dado : List.of(new String[]{"irrigacaoMmAno", "0", "mm/ano"}, new String[]{"profundidadeRaizM", "1", "m"},
                new String[]{"nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha"}, new String[]{"nitrogenioPastejoCppKgN", "0", "kg N"},
                new String[]{"nitrogenioPastejoSoKgN", "0", "kg N"}, new String[]{"fracaoResiduosRemovida", "0", "fracao"},
                new String[]{"fracaoAreaRenovadaAnualmente", "1", "fracao"},
                new String[]{"perdaCarbonoSoloTC", "0", "t C"}, new String[]{"relacaoCnMateriaOrganicaSolo", "15", "C/N"}, new String[]{"areaSoloOrganicoHa", "0", "ha"})) {
            ambiente.set(dado[0], medida(dado[1], dado[2])); origens.put(dado[0], "Laudo sintético para teste de ciclo de vida");
        }
        doc.putObject("queima").put("modo", "CONSOLIDADA").putArray("recortes");
        ((ObjectNode) doc.path("queima")).putObject("consolidada").put("id", UUID.randomUUID().toString()).put("declaracao", "NAO_OCORREU").put("fonte", "Registro da fixture");
        var luc = doc.putObject("contextoCarbono").putObject("lucBrluc");
        luc.set("taxa", medida("0", "tCO2/ha/ano")); luc.put("fonteLuc", "BRLUC sintético").put("periodoBrluc", "2026").put("produtoAgricola", "Milho").put("geografiaBrluc", "Mato Grosso");
        var erosao = doc.putObject("erosao").put("modo", "CONSOLIDADA"); erosao.putArray("recortes");
        var dadosErosao = erosao.putObject("consolidada"); dadosErosao.set("soloErodidoMedidoKgHaAno", medida("1000", "kg solo/ha/ano"));
        dadosErosao.putObject("origens").put("soloErodidoMedidoKgHaAno", "Medição sintética anual");
        var metais = doc.putObject("metais").put("anoReferencia", "2026").put("baseAnualConfirmada", true).put("fontePeriodo", "Ano civil completo da fixture");
        metais.set("teoresColheita", teores("mg/kg MS", "0"));
        var entrada = objectMapper.createObjectNode().put("id", UUID.randomUUID().toString()).put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        entrada.set("quantidade", medida("100", "kg/ha")); entrada.putObject("mineral").put("grupo", "UREA");
        entrada.putObject("metais").set("teores", teores("mg/kg produto", "1"));
        doc.putArray("etapas").add(objectMapper.valueToTree(Map.of("id", UUID.randomUUID(), "tipo", "FERTILIZACAO_BASE", "nome", "Adubação", "declaracao", "INFORMADO",
                "fonte", Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of()), "entradas", List.of(entrada))));
        var path = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var salvo = putResponse(path + "/documento", f.token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "sessaoEdicao", UUID.randomUUID(), "documento", doc));
        assertThat(salvo.getStatusCode().value()).as(salvo.getBody()).isEqualTo(200);
        var concluido = postResponse(path + "/conclusao", f.token, Map.of("versaoEsperada", 2, "revisaoVersaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        assertThat(concluido.getStatusCode().value()).as(concluido.getBody()).isEqualTo(200);
        return body(concluido).path("ciclo");
    }
    private JsonNode teores(String unidade, String valor) { return objectMapper.valueToTree(Map.of("unidade", unidade, "fonte", "Valores sintéticos declarados para teste", "valores", Map.of("cd", valor, "cu", valor, "pb", valor, "cr", valor, "hg", valor, "as", valor))); }
    private Fixture preparar() throws Exception {
        String token = tokenUsuario("entrega65-" + UUID.randomUUID() + "@agricycle.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Entrega", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Entrega", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "Entrega", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        return new Fixture(token, "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText(), inventario);
    }
    private record Fixture(String token, String path, JsonNode inventario) { }
}
