package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

/** Seams públicas HTTP/H2; oráculos literais da ADR 0027. */
@org.junit.jupiter.api.Disabled("Família congelada por decisão de produto; contrato ativo coberto em Issue56ProducaoIntegrationTest.")
class Issue62OperacoesIntegrationTest extends IntegrationTestSupport {
    @Test
    void resumoSemCitacaoSalvaRetomaDiagnosticaEProduzMassaDosComponentes() throws Exception {
        var f = preparar();
        var resumo = f.doc.putObject("operacoes").put("modo", "RESUMIDO").put("modoAlocacao", "SIMPLES");
        resumo.putArray("operacoes");
        resumo.putObject("resumo").put("id", UUID.randomUUID().toString()).put("fracaoBiodiesel", "0.1").set("consumo", medida("100", "L/ha"));
        salvar(f);
        assertThat(calculo(f).path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(calculo(f).path("requisitos")).noneMatch(r -> "FONTE_CONSUMO".equals(r.path("codigo").asText()));
        assertThat(getOk(f.path, f.token).at("/documento/operacoes/resumo").has("fonte")).isFalse();
        assertThat(getOk(f.path + "/resultados", f.token)).isEmpty();
        var s = operacoes(concluir(f).path("snapshots"));
        assertThat(s.at("/adaptacao/mapeamentoDieselBx/massaKgHa").decimalValue()).isEqualByComparingTo("85.3");
        assertThat(s.at("/adaptacao/mapeamentoDieselBx/massaKgCiclo").decimalValue()).isEqualByComparingTo("170.6");
        assertThat(s.at("/adaptacao/mapeamentoDieselBx/massaKgPorKgProduto").decimalValue()).isEqualByComparingTo("0.028433333333");
    }

    @Test
    void diasDesligadosSaoBackupESelecaoVaziaAtivaContinuaPendente() throws Exception {
        var f = preparar(); var cultura = avancada(f);
        cultura.put("diasInformados", "-99").put("diasPadrao", "-88");
        cultura.putObject("personalizacao").put("ativo", false).putArray("campos").add("diasInformados");
        salvar(f);
        assertThat(calculo(f).path("situacaoDados").asText()).isEqualTo("SUFICIENTES");
        assertThat(calculo(f).path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("DIAS_PADRAO");
            assertThat(r.at("/origem/valor").asText()).isEqualTo("125");
        });
        cultura.withObject("personalizacao").put("ativo", true); cultura.put("diasInformados", "");
        salvar(f);
        assertThat(calculo(f).path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(calculo(f).path("requisitos")).anySatisfy(r -> {
            assertThat(r.path("codigo").asText()).isEqualTo("DIAS_INFORMADOS");
            assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");
        });
    }
    @Test
    void fonteEBackupNaoInvalidamMasDiasEfetivosInvalidamSomenteOperacoes() throws Exception {
        var f = preparar(); var c = avancada(f);
        c.put("diasInformados", "100"); c.putObject("personalizacao").put("ativo", false).putArray("campos").add("diasInformados");
        salvar(f); var lote = concluir(f); var historico = getOk(f.path + "/resultados", f.token);
        reabrir(f); c.put("diasInformados", "200");
        ((ObjectNode) f.doc.at("/operacoes/operacoes/0/consumo")).put("valor", "100.0");
        ((ObjectNode) f.doc.at("/operacoes/operacoes/0")).put("fonte", "Histórico alterado, sem efeito"); salvar(f);
        assertThat(calculo(f).path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(getOk(f.path + "/resultados", f.token)).isEqualTo(historico);
        c.withObject("personalizacao").put("ativo", true); salvar(f);
        assertThat(calculo(f).path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        c.put("diasInformados", "125"); c.withObject("personalizacao").putArray("campos"); salvar(f);
        assertThat(calculo(f).path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(operacoes(lote.path("snapshots")).at("/adaptacao/alocacaoEntrada/culturas/0/diasInformados").isNull()).isTrue();
    }
    @Test
    void migracaoEmDocumento11GuardaSelecaoIncompletaEProtegeCliente11Antigo() throws Exception {
        var f = preparar(); var c = avancada(f); c.put("diasInformados", "").put("diasPadrao", "80");
        ((ObjectNode) f.doc.at("/operacoes/operacoes/0")).put("fonte", "Registro antigo"); salvar(f);
        var migrado = postOk(f.path + "/migracao", f.token, Map.of("versaoEsperada", getOk(f.path, f.token).path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var convertido = migrado.at("/documento/operacoes/alocacao/culturas/0/personalizacao");
        assertThat(convertido.path("ativo").asBoolean()).isTrue();
        assertThat(convertido.path("campos")).extracting(JsonNode::asText).containsExactly("diasInformados", "diasPadrao");
        assertThat(migrado.at("/documento/operacoes/operacoes/0/fonte").asText()).isEqualTo("Registro antigo");
        assertThat(calculo(f).path("situacaoDados").asText()).isEqualTo("PENDENTES");
        assertThat(postOk(f.path + "/migracao", f.token, Map.of("versaoEsperada", migrado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()))).isEqualTo(migrado);
        assertThat(putResponse(f.path + "/documento", f.token, Map.of("documento", f.doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", migrado.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(f.path + "/resultados", f.token)).isEmpty();
    }
    @Test
    void copiaCorretivaMantemModoDiasBackupsFontesEOficialImutavel() throws Exception {
        var f = preparar(); var c = avancada(f); c.put("diasInformados", "100").put("diasPadrao", "");
        c.putObject("personalizacao").put("ativo", false).putArray("campos").add("diasInformados").add("diasPadrao");
        ((ObjectNode) f.doc.at("/operacoes/operacoes/0")).put("fonte", "Fonte histórica preservada");
        completar(f); salvar(f); concluir(f);
        var rp = "/api/trabalho/revisoes/" + f.revisao; var pronta = getOk(rp + "/prontidao", f.token);
        assertThat(pronta.path("bloqueios")).as(pronta.toPrettyString()).isEmpty();
        var oficial = postOk(rp + "/finalizacao", f.token, Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(), "versoesCiclos", pronta.path("versoesCiclos"), "chaveIdempotente", UUID.randomUUID()));
        var rev = getOk(rp, f.token); var ip = "/api/trabalho/inventarios/" + rev.path("inventarioId").asText(); var inv = getOk(ip, f.token);
        var copia = postOk(ip + "/revisoes", f.token, Map.of("origemRevisaoId", f.revisao, "versaoEsperada", inv.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var copiado = getOk("/api/trabalho/revisoes/" + copia.at("/revisao/id").asText() + "/ciclos", f.token).path("ciclos").get(0);
        assertThat(copiado.at("/documento/operacoes/operacoes/0/fonte").asText()).isEqualTo("Fonte histórica preservada");
        var linha = copiado.at("/documento/operacoes/alocacao/culturas/0");
        assertThat(linha.path("personalizacao").path("ativo").asBoolean()).isFalse();
        assertThat(linha.path("personalizacao").path("campos")).extracting(JsonNode::asText).containsExactly("diasInformados", "diasPadrao");
        assertThat(linha.path("diasInformados").asText()).isEqualTo("100"); assertThat(linha.path("diasPadrao").asText()).isEmpty();
        assertThat(getOk("/api/trabalho/ciclos/" + copiado.path("id").asText() + "/resultados", f.token)).isEmpty();
        assertThat(getOk(rp + "/resultado-finalizado", f.token)).isEqualTo(oficial);
    }
    @Test
    void novaExecucaoAvulsaExigeFracaoExplicitaSemPresumirZero() throws Exception {
        var token = tokenUsuario("avulso62-" + UUID.randomUUID() + "@agricycle.local");
        var cultura = primeiraCultura(token).path("id").asText();
        var fazenda = criarFazenda(token, "Avulso", new java.math.BigDecimal("20"), new java.math.BigDecimal("20"), new java.math.BigDecimal("10"));
        var talhao = criarTalhao(token, fazenda.path("id").asText(), "Campo", new java.math.BigDecimal("10"), cultura);
        var cadastro = criarCadastro(token, talhao.path("id").asText(), java.time.LocalDate.of(2026, 7, 13));
        var path = "/api/emissoes/cadastros/" + cadastro.path("id").asText() + "/calcular-operacoes-agricolas";
        assertThat(postResponse(path, token, Map.of("combustivelTotalLHa", "100")).getStatusCode().value()).isEqualTo(400);
        assertThat(postOk(path, token, Map.of("combustivelTotalLHa", "100", "fracaoBiodiesel", "0")).at("/resultado/operacoesAgricolas/dieselKgHa").decimalValue()).isEqualByComparingTo("85");
    }
    private void completar(Fixture f) {
        f.doc.put("dataFinal", "2026-12-31");
        var a = f.doc.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA").put("tipoSoloOrganico", "SELECT");
        for (String[] dado : List.of(new String[]{"irrigacaoMmAno", "0", "mm/ano"}, new String[]{"profundidadeRaizM", "1", "m"}, new String[]{"nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha"}, new String[]{"nitrogenioPastejoCppKgN", "0", "kg N"}, new String[]{"nitrogenioPastejoSoKgN", "0", "kg N"}, new String[]{"fracaoResiduosRemovida", "0", "fracao"}, new String[]{"fracaoAreaRenovadaAnualmente", "1", "fracao"}, new String[]{"perdaCarbonoSoloTC", "0", "t C"}, new String[]{"relacaoCnMateriaOrganicaSolo", "15", "C/N"}, new String[]{"areaSoloOrganicoHa", "0", "ha"})) a.set(dado[0], medida(dado[1], dado[2]));
        var q = f.doc.putObject("queima").put("modo", "CONSOLIDADA"); q.putArray("recortes"); q.putObject("consolidada").put("id", UUID.randomUUID().toString()).put("declaracao", "NAO_OCORREU").put("fonte", "Outra família histórica");
        var luc = f.doc.putObject("contextoCarbono").putObject("lucBrluc").put("fonteLuc", "Fixture histórica outra família").put("periodoBrluc", "2026").put("produtoAgricola", "Milho").put("geografiaBrluc", "Mato Grosso"); luc.set("taxa", medida("0", "tCO2/ha/ano"));
        var e = f.doc.putObject("erosao").put("modo", "CONSOLIDADA"); e.putArray("recortes"); e.putObject("consolidada").set("soloErodidoMedidoKgHaAno", medida("1000", "kg solo/ha/ano"));
        var m = f.doc.putObject("metais").put("anoReferencia", "2026").put("baseAnualConfirmada", true).putObject("teoresColheita").put("unidade", "mg/kg MS").putObject("valores");
        for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as")) m.put(metal, "0");
        var etapa = f.doc.putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Ureia").put("declaracao", "INFORMADO");
        var entrada = etapa.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO"); entrada.set("quantidade", medida("100", "kg/ha")); entrada.putObject("mineral").put("grupo", "UREA");
        var teores = entrada.putObject("metais").putObject("teores").put("unidade", "mg/kg produto").putObject("valores"); for (String metal : List.of("cd", "cu", "pb", "cr", "hg", "as")) teores.put(metal, "1");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
    }
    private void reabrir(Fixture f) throws Exception { postOk(f.path + "/reabertura", f.token, Map.of("versaoEsperada", getOk(f.path, f.token).path("versao").asLong(), "chaveIdempotente", UUID.randomUUID())); }
    private ObjectNode avancada(Fixture f) {
        var b = f.doc.putObject("operacoes").put("modo", "DETALHADO").put("modoAlocacao", "AVANCADA");
        var op = b.putArray("operacoes").addObject().put("id", UUID.randomUUID().toString()).put("nomeOperacao", "Plantio").put("tier", "TIER_2").put("fracaoBiodiesel", "0").put("alvoAlocacao", "Milho").put("anosOperacao", "1");
        op.set("consumo", medida("100", "L/ha"));
        return b.putObject("alocacao").put("anosSistema", "1").putArray("culturas").addObject().put("id", UUID.randomUUID().toString()).put("nomeCultura", "Milho").put("fracaoArea", "1").put("tratamento", "NEUTRAL");
    }
    private record Fixture(String token, String path, String revisao, ObjectNode doc) { }
    private Fixture preparar() throws Exception {
        var token = tokenUsuario("issue62-" + UUID.randomUUID() + "@agricycle.local");
        var p = postOk("/api/trabalho/projetos", token, Map.of("nome", "Operações sem citações", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var faz = postOk("/api/trabalho/projetos/" + p.path("id").asText() + "/fazendas", token, Map.of("nome", "Campo", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inv = postOk("/api/trabalho/fazendas/" + faz.path("id").asText() + "/inventarios", token, Map.of("nome", "Operações", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var rid = inv.at("/revisao/id").asText();
        var c = postOk("/api/trabalho/revisoes/" + rid + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        ObjectNode d = c.path("documento").deepCopy();
        d.put("culturaCodigo", "maize").put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        d.set("area", medida("2", "ha")); d.set("producao", medida("6", "t"));
        return new Fixture(token, "/api/trabalho/ciclos/" + c.path("id").asText(), rid, d);
    }
    private ObjectNode medida(String v, String u) { return objectMapper.createObjectNode().put("valor", v).put("unidade", u).put("escala", 6); }
    private JsonNode salvar(Fixture f) throws Exception { return putOk(f.path + "/documento", f.token, Map.of("documento", f.doc, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", getOk(f.path, f.token).path("versao").asLong(), "chaveIdempotente", UUID.randomUUID())); }
    private JsonNode calculo(Fixture f) throws Exception { return operacoes(getOk(f.path + "/requisitos-calculo", f.token).path("calculos")); }
    private JsonNode operacoes(JsonNode lista) { return resultadoDoMotor(lista, "OPERACOES_AGRICOLAS"); }
    private JsonNode concluir(Fixture f) throws Exception { postOk(f.path + "/conclusao", f.token, Map.of("versaoEsperada", getOk(f.path, f.token).path("versao").asLong(), "revisaoVersaoEsperada", getOk("/api/trabalho/revisoes/" + f.revisao, f.token).path("versao").asLong(), "chaveIdempotente", UUID.randomUUID())); return getOk(f.path + "/resultados", f.token).get(0); }
}
