package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

class CicloIntegrationTest extends IntegrationTestSupport {
    @Test
    void salvaReferenciasIcvComAUnidadeDaFonteERecusaTipoIncompativel() throws Exception {
        String token = tokenUsuario("referencias-icv@agricycle.local");
        JsonNode inv = inventario(token, "Catálogo da planilha", false);
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + inv.at("/revisao/id").asText() + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("culturaCodigo", inv.at("/revisao/contexto/catalogos/culturas/dados/0/codigo").asText())
                .put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        ((ObjectNode) documento.path("area")).put("valor", "2");
        ((ObjectNode) documento.path("producao")).put("valor", "6");
        var etapa = documento.putArray("etapas").addObject().put("id", UUID.randomUUID().toString())
                .put("tipo", "FERTILIZACAO_BASE").put("nome", "Insumos").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entradas = etapa.putArray("entradas");
        var energia = entradas.addObject().put("id", UUID.randomUUID().toString()).put("tipo", "ENERGIA")
                .put("referenciaIcv", "ICV25-C866").put("produto", "Eletricidade").put("declaracao", "INFORMADO");
        var medida = energia.putObject("quantidade").put("valor", "12.5").put("unidade", "kg/ha").put("escala", 6);
        entradas.addObject().put("id", UUID.randomUUID().toString()).put("tipo", "NUTRIENTE").put("referenciaIcv", "ICV25-C590")
                .put("produto", "Boro").put("declaracao", "INFORMADO")
                .putObject("quantidade").put("valor", "2").put("unidade", "kg/ha").put("escala", 6);

        var rascunho = putOk(caminho + "/documento", token, salvar(documento, 1));
        var pendencia = "entrada:" + energia.path("id").asText() + "/quantidade.unidade";
        assertThat(rascunho.path("pendencias")).anyMatch(p -> pendencia.equals(p.path("campo").asText()));
        medida.put("unidade", "kWh/ha");
        var salvo = putOk(caminho + "/documento", token, salvar(documento, 2));
        assertThat(salvo.path("pendencias")).noneMatch(p -> pendencia.equals(p.path("campo").asText()));
        assertThat(getOk(caminho, token).at("/documento/etapas/0/entradas")).isEqualTo(entradas);
        assertThat(salvo.at("/overviewEtapas/0/quantidades")).anySatisfy(q -> {
            assertThat(q.path("tipo").asText()).isEqualTo("ENERGIA");
            assertThat(q.at("/medida/valor").asText()).isEqualTo("12.5");
            assertThat(q.at("/medida/unidade").asText()).isEqualTo("kWh/ha");
        });
        energia.put("referenciaIcv", "ICV25-C854");
        assertThat(putResponse(caminho + "/documento", token, salvar(documento, 3)).getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void retomaParametrosERevisaoDaFichaSemAlterarDocumentoOuCalcular() throws Exception {
        String token = tokenUsuario("flow-a-retomada@agricycle.local");
        JsonNode inv = inventario(token, "Ficha unificada", false);
        String revisao = "/api/trabalho/revisoes/" + inv.path("revisao").path("id").asText();
        JsonNode ciclo = postOk(revisao + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        long versao = 0;
        for (String secao : List.of("PARAMETROS", "PARAMETROS:PRODUCAO", "PARAMETROS:AGUA", "PARAMETROS:PASTEJO",
                "PARAMETROS:SOLO", "PARAMETROS:EROSAO", "PARAMETROS:METAIS", "PARAMETROS:LUC", "CONCLUSAO", "PRODUCAO", "CULTURA")) {
            var navegar = Map.of("subsecao", secao, "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
            JsonNode ponto = putOk(caminho + "/retomada", token, navegar);
            assertThat(putOk(caminho + "/retomada", token, navegar)).isEqualTo(ponto);
            JsonNode retomado = getOk(caminho, token);
            assertThat(retomado.path("pontoRetomada").path("subsecao").asText()).isEqualTo(secao);
            assertThat(retomado.path("documento")).isEqualTo(ciclo.path("documento"));
            assertThat(retomado.path("versao").asLong()).isEqualTo(1);
            assertThat(retomado.path("estado").asText()).isEqualTo("RASCUNHO");
            versao++;
        }
        assertThat(getOk(revisao + "/ciclos", token).path("revisaoVersao").asLong()).isEqualTo(2);
    }

    @Test
    void agrupaAutosavesConsecutivosSemMisturarComandosSemanticos() throws Exception {
        String token = tokenUsuario("ciclo-auditoria@agricycle.local");
        JsonNode inv = inventario(token, "Auditoria de rascunho", false);
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + inv.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        UUID sessao = UUID.randomUUID();
        ObjectNode documento = ciclo.path("documento").deepCopy(); documento.put("nome", "Primeiro valor");
        putOk(caminho + "/documento", token, Map.of("documento", documento, "sessaoEdicao", sessao, "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        documento.put("nome", "Último valor");
        putOk(caminho + "/documento", token, Map.of("documento", documento, "sessaoEdicao", sessao, "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        JsonNode auditoria = getOk("/api/trabalho/projetos/" + inv.path("projetoId").asText() + "/auditoria", token);
        var autosaves = new java.util.ArrayList<JsonNode>();
        auditoria.forEach(e -> { if (e.path("acao").asText().equals("SALVAR_CICLO")) autosaves.add(e); });
        assertThat(autosaves).hasSize(1);
        assertThat(autosaves.get(0).path("versaoAnterior").asInt()).isEqualTo(1);
        assertThat(autosaves.get(0).path("versaoPosterior").asInt()).isEqualTo(3);
        assertThat(autosaves.get(0).path("dados").path("primeiroValor").path("nome").asText()).isEqualTo("Primeiro valor");
        assertThat(autosaves.get(0).path("dados").path("ultimoValor").path("nome").asText()).isEqualTo("Último valor");
        assertThat(autosaves.get(0).path("dados").path("quantidadeVersoes").asInt()).isEqualTo(2);
        assertThat(autosaves.get(0).path("dados").path("primeiroInstante").asText()).isNotBlank();
        assertThat(autosaves.get(0).path("dados").path("ultimoInstante").asText()).isNotBlank();
        JsonNode tecnicos = getOk("/api/trabalho/projetos/" + inv.path("projetoId").asText() + "/auditoria?agruparAutosaves=false", token);
        var versoes = new java.util.ArrayList<JsonNode>();
        tecnicos.forEach(e -> { if (e.path("acao").asText().equals("SALVAR_CICLO")) versoes.add(e); });
        assertThat(versoes).hasSize(2);
        assertThat(versoes.get(0).path("dados").path("documento").path("nome").asText()).isEqualTo("Primeiro valor");
        assertThat(versoes.get(1).path("dados").path("documento").path("nome").asText()).isEqualTo("Último valor");
        assertThat(versoes.get(0).path("atorNome").asText()).isEqualTo("Usuario ciclo-auditoria@agricycle.local");
        assertThat(versoes.get(0).path("instante").asText()).endsWith("Z");
        putOk(caminho + "/retomada", token, Map.of("subsecao", "ETAPAS", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        documento.put("nome", "Após navegação");
        putOk(caminho + "/documento", token, Map.of("documento", documento, "sessaoEdicao", sessao, "versaoEsperada", 3, "chaveIdempotente", UUID.randomUUID()));
        JsonNode separado = getOk("/api/trabalho/projetos/" + inv.path("projetoId").asText() + "/auditoria", token);
        var ultimos = new java.util.ArrayList<JsonNode>();
        separado.forEach(e -> { if (e.path("acao").asText().equals("SALVAR_CICLO")) ultimos.add(e); });
        assertThat(ultimos).hasSize(2);
        assertThat(getOk(caminho, token).path("versao").asInt()).isEqualTo(4);
    }

    @Test
    void distingueAusenciaZeroEDeclaracoesEEscolhePrimeiraPendenciaSemPontoSalvo() throws Exception {
        String token = tokenUsuario("ciclo-declaracoes@agricycle.local");
        JsonNode inv = inventario(token, "Declarações", false);
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + inv.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("culturaCodigo", inv.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados").get(0).path("codigo").asText());
        documento.put("dataInicial", "2026-01-01"); documento.put("dataFinal", "2026-12-31");
        ((ObjectNode) documento.path("area")).put("valor", "50.12").put("escala", 2);
        JsonNode salvo = putOk(caminho + "/documento", token, salvar(documento, 1));
        assertThat(salvo.path("documento").path("area").path("escala").asInt()).isEqualTo(2);
        assertThat(salvo.path("distribuicaoTerritorial").path("situacao").asText()).isEqualTo("NAO_APLICAVEL");
        assertThat(salvo.path("pontoRetomada").path("subsecao").asText()).isEqualTo("PRODUCAO");
        var entradas = objectMapper.createArrayNode();
        for (String declaracao : List.of("AUSENTE", "INFORMADO", "NAO_OCORREU")) {
            entradas.add(objectMapper.valueToTree(Map.of("id", UUID.randomUUID(), "produto", "Semente", "tipo", "SEMENTE", "declaracao", declaracao,
                    "quantidade", Map.of("valor", declaracao.equals("INFORMADO") ? "0.000000" : "", "unidade", "kg/ha", "escala", 6))));
        }
        var etapa = objectMapper.createObjectNode().put("id", UUID.randomUUID().toString()).put("tipo", "PLANTIO").put("nome", "Plantio").put("declaracao", "INFORMADO");
        etapa.set("fonte", objectMapper.valueToTree(Map.of("modo", "CONSOLIDADA", "talhaoIds", List.of()))); etapa.set("entradas", entradas);
        documento.putArray("etapas").add(etapa);
        ((ObjectNode) documento.path("producao")).put("valor", "10.123456");
        JsonNode finalizado = putOk(caminho + "/documento", token, salvar(documento, 2));
        assertThat(finalizado.path("pontoRetomada").path("subsecao").asText()).isEqualTo("ETAPA:" + etapa.path("id").asText());
        assertThat(finalizado.path("documento").path("etapas").get(0).path("entradas")).isEqualTo(entradas);
        assertThat(finalizado.path("pendencias")).noneSatisfy(p -> assertThat(p.path("campo").asText()).isEqualTo("entrada:" + entradas.get(1).path("id").asText()));
        assertThat(finalizado.has("snapshots")).isFalse();
        assertThat(finalizado.path("estado").asText()).isEqualTo("RASCUNHO");
        ((ObjectNode) etapa.path("entradas").get(0)).put("declaracao", "NAO_APLICAVEL");
        assertThat(putResponse(caminho + "/documento", token, salvar(documento, 3)).getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void protegeDocumentoConcorrenteEAuditaSemPermitirComandosDeOutroResponsavel() throws Exception {
        String token = tokenUsuario("ciclo-dono@agricycle.local");
        String outro = tokenUsuario("ciclo-outro@agricycle.local"), admin = tokenAdmin();
        JsonNode inv = inventario(token, "Proteção", false);
        String revisaoPath = "/api/trabalho/revisoes/" + inv.path("revisao").path("id").asText() + "/ciclos";
        assertThat(postResponse(revisaoPath, outro, comando(1)).getStatusCode().value()).isEqualTo(404);
        assertThat(postResponse(revisaoPath, admin, comando(1)).getStatusCode().value()).isEqualTo(403);
        JsonNode ciclo = postOk(revisaoPath, token, comando(1));
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy(); documento.put("nome", "Primeira aba");
        var primeira = salvar(documento, 1);
        putOk(caminho + "/documento", token, primeira);
        ObjectNode segunda = documento.deepCopy(); segunda.put("nome", "Segunda aba");
        assertThat(putResponse(caminho + "/documento", token, salvar(segunda, 1)).getStatusCode().value()).isEqualTo(409);
        var reaproveitada = new java.util.HashMap<>(primeira); reaproveitada.put("documento", segunda);
        assertThat(putResponse(caminho + "/documento", token, reaproveitada).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caminho, token).path("documento").path("nome").asText()).isEqualTo("Primeira aba");
        putOk(caminho + "/documento", token, salvar(segunda, 2));
        assertThat(getResponse(caminho, outro).getStatusCode().value()).isEqualTo(404);
        assertThat(getResponse(revisaoPath, outro).getStatusCode().value()).isEqualTo(404);
        assertThat(putResponse(caminho + "/documento", outro, salvar(segunda, 3)).getStatusCode().value()).isEqualTo(404);
        assertThat(putResponse(caminho + "/documento", admin, salvar(segunda, 3)).getStatusCode().value()).isEqualTo(403);
        assertThat(getOk(caminho, admin).path("documento").path("nome").asText()).isEqualTo("Segunda aba");
        assertThat(getOk(caminho, admin).path("pontoRetomada").path("versao").asInt()).isZero();
        ObjectNode invalido = segunda.deepCopy(); ((ObjectNode) invalido.path("area")).put("unidade", "alqueire");
        assertThat(putResponse(caminho + "/documento", token, salvar(invalido, 3)).getStatusCode().value()).isEqualTo(400);
        invalido = segunda.deepCopy(); invalido.putObject("snapshot");
        assertThat(putResponse(caminho + "/documento", token, salvar(invalido, 3)).getStatusCode().value()).isEqualTo(400);
        invalido = segunda.deepCopy(); ((ObjectNode) invalido.path("area")).put("valor", 1.2345678901234567);
        assertThat(putResponse(caminho + "/documento", token, salvar(invalido, 3)).getStatusCode().value()).isEqualTo(400);
        assertThat(getOk(caminho, token).path("versao").asInt()).isEqualTo(3);
        JsonNode auditoria = getOk("/api/trabalho/projetos/" + inv.path("projetoId").asText() + "/auditoria", token);
        assertThat(auditoria).anySatisfy(e -> assertThat(e.path("acao").asText()).isEqualTo("SALVAR_CICLO"));
        assertThat(auditoria).anySatisfy(e -> assertThat(e.path("acao").asText()).isEqualTo("CONSULTAR_CICLO"));
    }

    @Test
    void organizaPorIdentidadeECopiaEtapaSemCompartilharEdicoes() throws Exception {
        String token = tokenUsuario("ciclo-copia@agricycle.local");
        JsonNode origemInv = inventario(token, "Origem", true);
        JsonNode destinoInv = inventario(token, "Destino", false);
        JsonNode origem = postOk("/api/trabalho/revisoes/" + origemInv.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        JsonNode destino = postOk("/api/trabalho/revisoes/" + destinoInv.path("revisao").path("id").asText() + "/ciclos", token, comando(1));
        String talhao = origemInv.path("revisao").path("contexto").path("talhoes").get(0).path("id").asText();
        ObjectNode documento = origem.path("documento").deepCopy();
        documento.putArray("talhaoIds").add(talhao);
        UUID etapaId = UUID.randomUUID(), entradaId = UUID.randomUUID();
        JsonNode etapa = objectMapper.valueToTree(Map.of("id", etapaId, "tipo", "FERTILIZACAO_BASE", "nome", "Adubação inicial", "declaracao", "INFORMADO",
                "fonte", Map.of("modo", "DISTRIBUIDA", "talhaoIds", List.of(talhao)), "entradas", List.of(Map.of("id", entradaId, "produto", "Ureia",
                        "tipo", "FERTILIZANTE_MINERAL", "quantidade", Map.of("valor", "1.230000", "unidade", "kg/ha", "escala", 6), "declaracao", "INFORMADO"))));
        documento.putArray("etapas").add(etapa);
        String origemPath = "/api/trabalho/ciclos/" + origem.path("id").asText();
        putOk(origemPath + "/documento", token, salvar(documento, 1));
        String destinoPath = "/api/trabalho/ciclos/" + destino.path("id").asText();
        var copia = Map.of("origemCicloId", origem.path("id").asText(), "origemVersaoEsperada", 2, "etapaId", etapaId,
                "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID());
        JsonNode copiado = postOk(destinoPath + "/copiar-etapa", token, copia);
        assertThat(postOk(destinoPath + "/copiar-etapa", token, copia)).isEqualTo(copiado);
        JsonNode novaEtapa = copiado.path("documento").path("etapas").get(0);
        assertThat(novaEtapa.path("id").asText()).isNotEqualTo(etapaId.toString());
        assertThat(novaEtapa.path("entradas").get(0).path("id").asText()).isNotEqualTo(entradaId.toString());
        assertThat(novaEtapa.path("entradas").get(0).path("quantidade").path("valor").asText()).isEqualTo("1.230000");
        assertThat(novaEtapa.path("fonte")).isEqualTo(etapa.path("fonte"));
        assertThat(copiado.path("pendencias")).anySatisfy(p -> assertThat(p.path("mensagem").asText()).contains("não corresponde ao Ciclo de destino"));
        ObjectNode alterado = copiado.path("documento").deepCopy();
        ((ObjectNode) alterado.path("etapas").get(0)).put("nome", "Edição independente");
        putOk(destinoPath + "/documento", token, salvar(alterado, 2));
        assertThat(getOk(origemPath, token).path("documento").path("etapas").get(0)).isEqualTo(etapa);
        alterado.putArray("etapas");
        putOk(destinoPath + "/documento", token, salvar(alterado, 3));
        assertThat(getOk(destinoPath, token).path("documento").path("etapas")).isEmpty();
    }

    @Test
    void iniciaVazioSalvaInconsistenciasERetomaEmOutraSessao() throws Exception {
        String token = tokenUsuario("ciclo-retomada@agricycle.local");
        JsonNode inventario = inventario(token, "Rascunhos", false);
        String revisao = inventario.path("revisao").path("id").asText();
        Map<String, Object> criar = comando(1);
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, criar);
        assertThat(ciclo.path("numero").asInt()).isEqualTo(1);
        assertThat(ciclo.path("estado").asText()).isEqualTo("RASCUNHO");
        assertThat(ciclo.path("pendencias")).isNotEmpty();
        assertThat(postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, criar)).isEqualTo(ciclo);
        JsonNode segundo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, comando(2));
        assertThat(segundo.path("numero").asInt()).isEqualTo(2);
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("nome", "Safra em preenchimento");
        documento.put("dataInicial", "2026-12-31"); documento.put("dataFinal", "2026-01-01");
        ((ObjectNode) documento.path("area")).put("valor", "-0.1234567");
        ((ObjectNode) documento.path("producao")).put("valor", "0.000000");
        String caminho = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var salvar = salvar(documento, 1);
        JsonNode salvo = putOk(caminho + "/documento", token, salvar);
        assertThat(salvo.path("documento")).isEqualTo(documento);
        assertThat(salvo.path("versao").asLong()).isEqualTo(2);
        assertThat(salvo.path("pendencias")).anySatisfy(p -> assertThat(p.path("campo").asText()).isEqualTo("area"));
        assertThat(putOk(caminho + "/documento", token, salvar)).isEqualTo(salvo);
        JsonNode ponto = putOk(caminho + "/retomada", token, Map.of("subsecao", "ETAPAS", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        assertThat(ponto.path("versao").asLong()).isEqualTo(1);
        assertThat(getOk(caminho, token).path("versao")).isEqualTo(salvo.path("versao"));
        postResponse("/api/autenticacao/sair", token, Map.of());
        String novaSessao = entrar("ciclo-retomada@agricycle.local", "SenhaFinalP03!").path("token").asText();
        JsonNode retomado = getOk(caminho, novaSessao);
        assertThat(retomado.path("documento")).isEqualTo(documento);
        assertThat(retomado.path("pontoRetomada").path("subsecao").asText()).isEqualTo("ETAPAS");
        assertThat(getOk("/api/trabalho/revisoes/" + revisao + "/ciclos", novaSessao).path("ciclos")).hasSize(2);
    }

    private Map<String, Object> comando(long versao) { return Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()); }
    private Map<String, Object> salvar(JsonNode documento, long versao) {
        return Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
    }
    private JsonNode inventario(String token, String nome, boolean comTalhoes) throws Exception {
        JsonNode projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", nome, "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of(
                "nome", nome, "areaTotal", "120", "areaProdutiva", "100", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                "talhoes", List.of(Map.of("nome", "Norte", "area", "60")), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of(
                "nome", nome, "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", comTalhoes ? "COM_TALHOES" : "SEM_TALHOES",
                "talhaoIds", comTalhoes ? List.of(fazenda.path("talhoes").get(0).path("id").asText()) : List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }
}
