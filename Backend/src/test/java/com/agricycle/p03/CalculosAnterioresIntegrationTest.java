package com.agricycle.p03;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

class CalculosAnterioresIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate banco;
    @Test
    void formatoIncompativelExplicaCorrecaoSemExporDetalhesDoLeitorJson() throws Exception {
        String token = tokenUsuario("formato-legivel@teste.local");
        var fazenda = criarFazenda(token, "Original", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("3"));
        var talhao = criarTalhao(token, fazenda.path("id").asText(), "Área", new BigDecimal("10"), primeiraCultura(token).path("id").asText());
        String id = criarCadastro(token, talhao.path("id").asText(), LocalDate.of(2025, 6, 1)).path("id").asText();
        postOk("/api/emissoes/cadastros/" + id + "/calcular-co2-fossil", token, entradaCo2());
        var entrada = new java.util.HashMap<>(entradaCo2()); entrada.put("campoDesconhecido", "valor");
        var resposta = postResponse("/api/trabalho/calculos-anteriores/" + id + "/execucoes", token, comando(entrada));
        assertThat(resposta.getStatusCode().value()).isEqualTo(400);
        assertThat(body(resposta).path("message").asText()).contains("Confira os campos")
                .doesNotContain("Unrecognized field", "com.agricycle", "campoDesconhecido");
    }

    @Test
    void amoniaNormalizaUnidadeSemConfundirVazioZeroOuDependencias() throws Exception {
        String token = tokenUsuario("amonia-anterior@teste.local");
        var f = criarFazenda(token, "Vinhaça", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("3"));
        var t = criarTalhao(token, f.path("id").asText(), "Recorte", new BigDecimal("10"), primeiraCultura(token).path("id").asText());
        String id = criarCadastro(token, t.path("id").asText(), LocalDate.of(2025, 6, 1)).path("id").asText();
        String path = "/api/trabalho/calculos-anteriores/" + id;
        var entrada = Map.of("fertilizantesMinerais", java.util.List.of(), "manures", java.util.List.of(),
                "vinhacas", java.util.List.of(Map.of("volume", 120000, "unidade", "L_HA")));
        var naoConferido = new java.util.HashMap<>(comando(entrada)); naoConferido.put("aplicacoesConferidas", false);
        assertThat(postResponse(path + "/execucoes", token, naoConferido).getStatusCode().value()).isEqualTo(400);
        var novo = postOk(path + "/execucoes", token, comando(entrada));
        // Fonte vinhaca.md: 120 m³/ha e 0,38 kg N/m³; literatura/planilha, não o motor.
        assertThat(new BigDecimal(novo.path("historico").get(0).path("resultado").path("totalKgNh3Ha").asText())).isEqualByComparingTo("16.611429");
        assertThat(novo.path("historico").get(0).path("entrada").path("vinhacas").get(0).path("nitrogenioTotalKgNM3").isNull()).isTrue();
        var segundo = new java.util.HashMap<>(comando(Map.of("fertilizantesMinerais", java.util.List.of(), "manures", java.util.List.of(), "vinhacas", java.util.List.of(Map.of("volume", 120000, "unidade", "L_HA", "nitrogenioTotalKgNM3", 0)))));
        segundo.put("versaoEsperada", 1); segundo.put("chaveIdempotente", "teor-zero-explicito");
        var zero = postOk(path + "/execucoes", token, segundo);
        assertThat(new BigDecimal(zero.path("historico").get(1).path("resultado").path("totalKgNh3Ha").asText())).isEqualByComparingTo("0");
        var obsoleto = new java.util.HashMap<>(comando(entrada)); obsoleto.put("chaveIdempotente", "outra-chave");
        assertThat(postResponse(path + "/execucoes", token, obsoleto).getStatusCode().value()).isEqualTo(409);
        var chaveDiferente = new java.util.HashMap<>(segundo); chaveDiferente.put("motivo", "Outro conteúdo");
        assertThat(postResponse(path + "/execucoes", token, chaveDiferente).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(path, token)).isEqualTo(zero);
        putOk("/api/fazendas/" + f.path("id").asText(), token, Map.of("nome", "Nome atual", "hectaresTotais", 200, "hectaresProdutivos", 160, "produtividadeTonHa", 8, "localizacao", "Outro local"));
        assertThat(getOk(path, token).path("registro").path("fazendaNome").asText()).isEqualTo("Vinhaça");
        assertThat(getOk(path, token).path("historico")).isEqualTo(zero.path("historico"));
        postOk("/api/emissoes/cadastros/" + id + "/calcular-co2-fossil", token, entradaCo2());
        var tipoAntigo = new java.util.HashMap<>(comando(entrada)); tipoAntigo.put("versaoEsperada", 2);
        assertThat(postResponse(path + "/execucoes", token, tipoAntigo).getStatusCode().value()).isEqualTo(409);
    }

    @Test
    void pestLciEResiduosMantemProcedenciaEExigemContratoDoCiclo() throws Exception {
        String token = tokenUsuario("contratos-anteriores@teste.local");
        var f = criarFazenda(token, "Contratos", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("3"));
        var t = criarTalhao(token, f.path("id").asText(), "Recorte", new BigDecimal("10"), primeiraCultura(token).path("id").asText());
        String pest = criarCadastro(token, t.path("id").asText(), LocalDate.of(2025, 6, 1)).path("id").asText();
        var entrada = Map.of("unidadeTerritorialRegional", "AGRESTE ALAGOANO", "aplicacoes", java.util.List.of(Map.of("produto", "Herbicida", "substancia", "Atrazine", "tipoCatalogo", "INVENTORIED", "quantidadeAplicada", 1, "unidadeQuantidade", "kg/ha", "fonteValoresPestLci", "Documento externo", "distribuicaoInicial", Map.of("airKgHa", 1), "emissoesSecundarias", Map.of())));
        postOk("/api/emissoes/cadastros/" + pest + "/calcular-pesticidas-pestlci", token, entrada);
        String residuo = criarCadastro(token, t.path("id").asText(), LocalDate.of(2025, 6, 2)).path("id").asText();
        var entradaResiduo = Map.of("tipoResiduo", "Outro", "quantidadeKgHa", 12, "tratamentoOuDestino", "Solo");
        assertThat(putResponse("/api/emissoes/cadastros/" + residuo + "/entrada-residuos-solidos", token, entradaResiduo).getStatusCode().value()).isEqualTo(422);
        // Registro de antes do congelamento: a consulta deve preservá-lo sem habilitar novas entradas.
        banco.update("update cadastros_emissao set tipo_calculo = 'RESIDUOS_SOLIDOS', estado = 'DADO_DECLARADO', entrada_json = ? where id = ?",
                objectMapper.writeValueAsString(entradaResiduo), java.util.UUID.fromString(residuo));
        for (String id : java.util.List.of(pest, residuo)) {
            String path = "/api/trabalho/calculos-anteriores/" + id;
            var antes = getOk(path, token);
            assertThat(antes.path("registro").path("podeExecutar").asBoolean()).isFalse();
            assertThat(antes.path("registro").path("orientacao").asText()).contains(id.equals(pest) ? "Ciclo" : "desativada");
            assertThat(postResponse(path + "/execucoes", token, comando(entradaCo2())).getStatusCode().value()).isEqualTo(409);
            assertThat(getOk(path, token)).isEqualTo(antes);
        }
        assertThat(getOk("/api/trabalho/calculos-anteriores/" + residuo, token).path("historico")).isEmpty();
        String usuarioId = getOk("/api/autenticacao/sessao", token).path("id").asText();
        String admin = tokenAdmin();
        putOk("/api/admin/usuarios/" + usuarioId, admin, Map.of("papel", "USUARIO", "status", "INATIVO"));
        assertThat(getResponse("/api/trabalho/calculos-anteriores/" + pest, token).getStatusCode().value()).isEqualTo(403);
        assertThat(getOk("/api/trabalho/calculos-anteriores/" + pest, admin).path("historico")).hasSize(1);
        assertThat(postResponse("/api/trabalho/calculos-anteriores/" + pest + "/execucoes", admin, comando(entradaCo2())).getStatusCode().value()).isEqualTo(403);
    }

    @Test
    void historicoNaoMudaComFazendaTalhaoERejeitaAcessoAlheio() throws Exception {
        String token = tokenUsuario("dono-historico@teste.local");
        String outro = tokenUsuario("outro-historico@teste.local");
        String admin = tokenAdmin();
        var cultura = primeiraCultura(token).path("id").asText();
        var fazenda = criarFazenda(token, "Original", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("3"));
        var talhao = criarTalhao(token, fazenda.path("id").asText(), "Recorte original", new BigDecimal("10"), cultura);
        String id = criarCadastro(token, talhao.path("id").asText(), LocalDate.of(2025, 6, 1)).path("id").asText();
        postOk("/api/emissoes/cadastros/" + id + "/calcular-co2-fossil", token, entradaCo2());
        String path = "/api/trabalho/calculos-anteriores/" + id;
        var antes = getOk(path, token);
        putOk("/api/fazendas/" + fazenda.path("id").asText(), token, Map.of("nome", "Atual", "hectaresTotais", 200, "hectaresProdutivos", 160, "produtividadeTonHa", 8, "localizacao", "Outro local"));
        putOk("/api/talhoes/" + talhao.path("id").asText(), token, Map.of("nome", "Recorte atual", "hectares", 30, "culturaId", cultura));
        assertThat(getOk(path, token)).isEqualTo(antes);
        assertThat(getOk("/api/trabalho/calculos-anteriores", token).get(0).path("fazendaNome").asText()).isEqualTo("Original");
        assertThat(getOk("/api/trabalho/calculos-anteriores", outro)).isEmpty();
        assertThat(getResponse(path, outro).getStatusCode().value()).isEqualTo(404);
        assertThat(postResponse(path + "/execucoes", outro, comando(entradaCo2())).getStatusCode().value()).isEqualTo(404);
        assertThat(getOk(path, admin).path("registro").path("podeExecutar").asBoolean()).isFalse();
        assertThat(postResponse(path + "/execucoes", admin, comando(entradaCo2())).getStatusCode().value()).isEqualTo(403);
        postOk("/api/emissoes/cadastros/" + id + "/arquivar", token, Map.of());
        assertThat(getOk(path, token).path("registro").path("podeExecutar").asBoolean()).isFalse();
        assertThat(postResponse(path + "/execucoes", token, comando(entradaCo2())).getStatusCode().value()).isEqualTo(403);
    }

    @Test
    void vazioNaoViraZeroETipoNaoPodeSerTrocadoNaExecucao() throws Exception {
        String token = tokenUsuario("validacao-historico@teste.local");
        var fazenda = criarFazenda(token, "Original", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("3"));
        var talhao = criarTalhao(token, fazenda.path("id").asText(), "Recorte", new BigDecimal("10"), primeiraCultura(token).path("id").asText());
        String id = criarCadastro(token, talhao.path("id").asText(), LocalDate.of(2025, 6, 1)).path("id").asText();
        postOk("/api/emissoes/cadastros/" + id + "/calcular-co2-fossil", token, entradaCo2());
        String path = "/api/trabalho/calculos-anteriores/" + id;
        var antes = getOk(path, token);
        assertThat(postResponse(path + "/execucoes", token, comando(Map.of("ureiaKg", 0))).getStatusCode().value()).isEqualTo(400);
        var semContexto = new java.util.HashMap<>(comando(entradaCo2())); semContexto.remove("contexto");
        assertThat(postResponse(path + "/execucoes", token, semContexto).getStatusCode().value()).isEqualTo(400);
        var trocaTipo = new java.util.HashMap<>(comando(entradaCo2())); trocaTipo.put("tipoCalculo", "AMONIA_BR");
        assertThat(postResponse(path + "/execucoes", token, trocaTipo).getStatusCode().value()).isEqualTo(400);
        assertThat(getOk(path, token)).isEqualTo(antes);
    }

    private Map<String, Object> entradaCo2() {
        return Map.of("calcarioNaoDolomiticoKg", 1000, "calcarioDolomiticoKg", 0, "ureiaKg", 0, "uanKg", 0, "uasKg", 0);
    }
    private Map<String, Object> comando(Object entrada) {
        return Map.of("tipoEsperado", entrada instanceof Map<?, ?> mapa && mapa.containsKey("vinhacas") ? "AMONIA_BR" : "CO2_FOSSIL", "aplicacoesConferidas", true, "versaoEsperada", 0, "chaveIdempotente", "nova-execucao", "motivo", "Conferência",
                "contexto", Map.of("areaHa", 20, "producaoTon", 40, "cultura", "Milho", "dataInicial", "2025-01-01", "dataFinal", "2025-12-31", "fonte", "Caderno de campo"), "entrada", entrada);
    }
    @Test
    void consultaExplicitaPreservaOriginalEAceitaNovaExecucaoComContextoConfirmado() throws Exception {
        String token = tokenUsuario("anteriores@teste.local");
        var fazenda = criarFazenda(token, "Fazenda histórica", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("3"));
        var talhao = criarTalhao(token, fazenda.path("id").asText(), "Talhão A", new BigDecimal("10"), primeiraCultura(token).path("id").asText());
        String id = criarCadastro(token, talhao.path("id").asText(), LocalDate.of(2025, 6, 1)).path("id").asText();
        var entrada = Map.of("calcarioNaoDolomiticoKg", 1000, "calcarioDolomiticoKg", 0, "ureiaKg", 0, "uanKg", 0, "uasKg", 0);
        postOk("/api/emissoes/cadastros/" + id + "/calcular-co2-fossil", token, entrada);
        var original = getOk("/api/trabalho/calculos-anteriores/" + id, token);
        assertThat(original.path("historico")).hasSize(1);
        assertThat(new BigDecimal(original.path("historico").get(0).path("contexto").path("areaHa").asText())).isEqualByComparingTo("10");
        var comando = Map.of("tipoEsperado", "CO2_FOSSIL", "versaoEsperada", 0, "chaveIdempotente", "primeira-execucao", "motivo", "Corrigir área e produção conferidas",
                "contexto", Map.of("areaHa", 20, "producaoTon", 40, "cultura", "Milho", "dataInicial", "2025-01-01", "dataFinal", "2025-12-31", "fonte", "Caderno de campo 2025"), "entrada", entrada);
        var corrigido = postOk("/api/trabalho/calculos-anteriores/" + id + "/execucoes", token, comando);
        assertThat(corrigido.path("historico")).hasSize(2);
        assertThat(corrigido.path("historico").get(0)).isEqualTo(original.path("historico").get(0));
        var novo = corrigido.path("historico").get(1);
        // Oráculo da referência: 1000 kg de calcário => 440 kg CO2; 20 ha e 40 t confirmados.
        assertThat(new BigDecimal(novo.path("resultado").path("co2FossilKg").asText())).isEqualByComparingTo("440");
        assertThat(new BigDecimal(novo.path("resultado").path("co2FossilKgHa").asText())).isEqualByComparingTo("22");
        assertThat(new BigDecimal(novo.path("resultado").path("porToneladaKgCo2").asText())).isEqualByComparingTo("11");
        assertThat(getOk("/api/trabalho/calculos-anteriores/" + id, token)).isEqualTo(corrigido);
        assertThat(postOk("/api/trabalho/calculos-anteriores/" + id + "/execucoes", token, comando)).isEqualTo(corrigido);
        assertThat(new BigDecimal(getOk("/api/emissoes/cadastros/" + id, token).path("resultado").path("co2FossilKgHa").asText())).isEqualByComparingTo("44");
    }
}
