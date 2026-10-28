package com.agricycle.p03;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import com.fasterxml.jackson.databind.node.ObjectNode;
import static org.assertj.core.api.Assertions.assertThat;

class Issue64CalculosAnterioresIntegrationTest extends IntegrationTestSupport {
    @Test
    void assinaturaDoTeorEfetivoIgnoraBackupModoSemEfeitoECitacao() throws Exception {
        String token = tokenUsuario("assinatura64@teste.local"); String path = "/api/trabalho/calculos-anteriores/" + cadastro(token);
        var primeiro = postOk(path + "/execucoes", token, comando("AMONIA_BR", vinhaca("999", false, true)));
        var assinatura = primeiro.at("/historico/0/assinaturaEfetiva");
        assertThat(assinatura.isObject()).isTrue();
        assertThat(assinatura.at("/vinhacas/0/valor").asText()).isEqualTo("0.38");
        assertThat(assinatura.at("/vinhacas/0/unidade").asText()).isEqualTo("kg N/m³");
        var segundo = new HashMap<>(comando("AMONIA_BR", vinhaca("", true, false)));
        segundo.put("versaoEsperada", 1); segundo.put("chaveIdempotente", "mesmo-efetivo");
        var contexto = new HashMap<>((Map<String, Object>) segundo.get("contexto")); contexto.put("fonte", "Metadado sem efeito"); segundo.put("contexto", contexto);
        var automatico = postOk(path + "/execucoes", token, segundo);
        assertThat(automatico.at("/historico/1/assinaturaEfetiva")).isEqualTo(assinatura);
        var terceiro = new HashMap<>(comando("AMONIA_BR", vinhaca("0", true, true)));
        terceiro.put("versaoEsperada", 2); terceiro.put("chaveIdempotente", "teor-efetivo-zero");
        var zero = postOk(path + "/execucoes", token, terceiro);
        assertThat(zero.at("/historico/2/assinaturaEfetiva")).isNotEqualTo(assinatura);
        assertThat(zero.at("/historico/2/assinaturaEfetiva/vinhacas/0/valor").asText()).isEqualTo("0");
        assertThat(zero.path("historico").get(0)).isEqualTo(primeiro.path("historico").get(0));
    }

    @Test
    void ajusteAtivoVazioPermanecePendenteEZeroNaoViraReferencia() throws Exception {
        String token = tokenUsuario("zero-vazio-64@teste.local");
        String path = "/api/trabalho/calculos-anteriores/" + cadastro(token);
        var antes = getOk(path, token);
        var entrada = vinhaca("", true, true);
        assertThat(postResponse(path + "/execucoes", token, comando("AMONIA_BR", entrada)).getStatusCode().value()).isEqualTo(400);
        assertThat(getOk(path, token)).isEqualTo(antes);
        entrada = vinhaca("0", true, true);
        var zero = postOk(path + "/execucoes", token, comando("AMONIA_BR", entrada));
        assertThat(new BigDecimal(zero.at("/historico/0/resultado/totalKgNh3Ha").asText())).isEqualByComparingTo("0");
        var automatico = new HashMap<>(comando("AMONIA_BR", vinhaca("", true, false)));
        automatico.put("versaoEsperada", 1); automatico.put("chaveIdempotente", "voltar-automatico");
        var salvo = postOk(path + "/execucoes", token, automatico);
        assertThat(new BigDecimal(salvo.at("/historico/1/resultado/totalKgNh3Ha").asText())).isEqualByComparingTo("16.611429");
        assertThat(salvo.at("/historico/1/entrada/vinhacas/0/nitrogenioTotalKgNM3").asText()).isEmpty();
        assertThat(salvo.at("/historico/1/entrada/vinhacas/0/personalizacao/campos")).isEmpty();
        var reativar = new HashMap<>(comando("AMONIA_BR", vinhaca("", true, true)));
        reativar.put("versaoEsperada", 2); reativar.put("chaveIdempotente", "reativar-pendente");
        assertThat(postResponse(path + "/execucoes", token, reativar).getStatusCode().value()).isEqualTo(400);
        assertThat(getOk(path, token)).isEqualTo(salvo);
    }

    @Test
    void copiaExplicitaAjusteLegadoPreservaFonteERecusaClienteQueOmiteControle() throws Exception {
        String token = tokenUsuario("copia-legado-64@teste.local");
        String path = "/api/trabalho/calculos-anteriores/" + cadastro(token);
        var legado = new HashMap<>(comando("AMONIA_BR", Map.of("fertilizantesMinerais", List.of(), "manures", List.of(),
                "vinhacas", List.of(Map.of("volume", 120, "unidade", "M3_HA", "nitrogenioTotalKgNM3", 0)))));
        var contexto = new HashMap<>((Map<String, Object>) legado.get("contexto")); contexto.put("fonte", "Caderno histórico preservado"); legado.put("contexto", contexto);
        var original = postOk(path + "/execucoes", token, legado);
        var entrada = (ObjectNode) original.at("/historico/0/entrada").deepCopy(); entrada.put("versaoPersonalizacao", 1);
        var copiar = new HashMap<>(comando("AMONIA_BR", entrada)); copiar.put("versaoEsperada", 1); copiar.put("chaveIdempotente", "copia-explicita");
        var convertido = postOk(path + "/execucoes", token, copiar);
        assertThat(convertido.path("historico").get(0)).isEqualTo(original.path("historico").get(0));
        assertThat(convertido.at("/historico/0/contexto/fonte").asText()).isEqualTo("Caderno histórico preservado");
        assertThat(convertido.at("/historico/1/entrada/vinhacas/0/personalizacao/ativo").asBoolean()).isTrue();
        assertThat(convertido.at("/historico/1/entrada/vinhacas/0/personalizacao/camposConvertidos")).hasSize(1);
        assertThat(new BigDecimal(convertido.at("/historico/1/resultado/totalKgNh3Ha").asText())).isEqualByComparingTo("0");
        assertThat(postOk(path + "/execucoes", token, copiar)).isEqualTo(convertido);
        var copiarConvertido = new HashMap<>(comando("AMONIA_BR", convertido.at("/historico/1/entrada")));
        copiarConvertido.put("versaoEsperada", 2); copiarConvertido.put("chaveIdempotente", "copia-convertida");
        var recopiado = postOk(path + "/execucoes", token, copiarConvertido);
        assertThat(recopiado.at("/historico/2/entrada")).isEqualTo(convertido.at("/historico/1/entrada"));
        copiar.put("versaoEsperada", 3); copiar.put("chaveIdempotente", "cliente-sem-controle");
        assertThat(postResponse(path + "/execucoes", token, copiar).getStatusCode().value()).isEqualTo(409);
        entrada.remove("versaoPersonalizacao");
        assertThat(postResponse(path + "/execucoes", token, copiar).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(path, token)).isEqualTo(recopiado);
    }

    @Test
    void dadosSemReferenciaContinuamObrigatoriosSemInferirContextoDeFazenda() throws Exception {
        String token = tokenUsuario("obrigatorios-64@teste.local");
        String id = cadastro(token); String path = "/api/trabalho/calculos-anteriores/" + id;
        var mineral = Map.of("fertilizante", "Urea", "grupoCalculo", "UREA", "quantidade", 100, "unidade", "KG_HA");
        var entrada = new HashMap<String, Object>(); entrada.put("fertilizantesMinerais", List.of(mineral)); entrada.put("manures", List.of()); entrada.put("vinhacas", List.of());
        assertThat(postResponse(path + "/execucoes", token, comando("AMONIA_BR", entrada)).getStatusCode().value()).isEqualTo(400);
        entrada.put("contexto", Map.of("condicaoClimatica", "WARM", "phSolo", "6.5"));
        var semConfirmacao = new HashMap<>(comando("AMONIA_BR", entrada)); semConfirmacao.put("aplicacoesConferidas", false);
        assertThat(postResponse(path + "/execucoes", token, semConfirmacao).getStatusCode().value()).isEqualTo(400);
        var salvo = postOk(path + "/execucoes", token, comando("AMONIA_BR", entrada));
        assertThat(new BigDecimal(salvo.at("/historico/0/resultado/totalKgNh3Ha").asText())).isEqualByComparingTo("8.910000");
        var semDado = new HashMap<>(comando("AMONIA_BR", entrada)); semDado.put("versaoEsperada", 1); semDado.put("chaveIdempotente", "falta-area");
        var contexto = new HashMap<>((Map<String, Object>) semDado.get("contexto")); contexto.remove("areaHa"); semDado.put("contexto", contexto);
        assertThat(postResponse(path + "/execucoes", token, semDado).getStatusCode().value()).isEqualTo(400);
        contexto.put("areaHa", 0);
        assertThat(postResponse(path + "/execucoes", token, semDado).getStatusCode().value()).isEqualTo(400);
        var dejeto = Map.of("fertilizantesMinerais", List.of(), "vinhacas", List.of(), "manures", List.of(Map.of("grupoAnimal", "CATTLE", "tipo", "CATTLE_SLURRY", "quantidade", 10, "unidade", "M3_HA")));
        semDado.put("contexto", comando("AMONIA_BR", entrada).get("contexto")); semDado.put("entrada", dejeto);
        assertThat(postResponse(path + "/execucoes", token, semDado).getStatusCode().value()).isEqualTo(400);
        assertThat(getOk(path, token)).isEqualTo(salvo);
    }

    @Test
    void consultaSomenteLeituraIsolamentoEConflitosNaoReescrevemEscolhas() throws Exception {
        String token = tokenUsuario("dono64@teste.local"); String outro = tokenUsuario("outro64@teste.local"); String admin = tokenAdmin();
        String path = "/api/trabalho/calculos-anteriores/" + cadastro(token);
        var comando = comando("AMONIA_BR", vinhaca("", false, true));
        var salvo = postOk(path + "/execucoes", token, comando);
        assertThat(getOk(path, admin).path("historico")).isEqualTo(salvo.path("historico"));
        assertThat(getOk(path, admin).at("/registro/podeExecutar").asBoolean()).isFalse();
        assertThat(postResponse(path + "/execucoes", admin, comando).getStatusCode().value()).isEqualTo(403);
        assertThat(getResponse(path, outro).getStatusCode().value()).isEqualTo(404);
        assertThat(postResponse(path + "/execucoes", outro, comando).getStatusCode().value()).isEqualTo(404);
        var obsoleto = new HashMap<>(comando); obsoleto.put("chaveIdempotente", "outro-comando");
        assertThat(postResponse(path + "/execucoes", token, obsoleto).getStatusCode().value()).isEqualTo(409);
        var reutilizado = new HashMap<>(comando); reutilizado.put("motivo", "Conteúdo diferente");
        assertThat(postResponse(path + "/execucoes", token, reutilizado).getStatusCode().value()).isEqualTo(409);
        var troca = new HashMap<>(comando); troca.put("versaoEsperada", 1); troca.put("chaveIdempotente", "troca"); troca.put("tipoEsperado", "CO2_FOSSIL");
        assertThat(postResponse(path + "/execucoes", token, troca).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(path, token)).isEqualTo(salvo);
    }

    @Test
    void consultaNaoConverteLegadoNemHabilitaLucOperacoesOuPestLci() throws Exception {
        String token = tokenUsuario("tipos64@teste.local");
        for (String tipo : List.of("LUC_BRLUC", "OPERACOES_AGRICOLAS", "PESTICIDAS_PESTLCI")) {
            String id = cadastro(token);
            String endpoint; Object entrada;
            if (tipo.equals("LUC_BRLUC")) { endpoint = "calcular-luc-brluc"; entrada = Map.of("emissaoLucTco2HaAno", 0); }
            else if (tipo.equals("OPERACOES_AGRICOLAS")) { endpoint = "entrada-operacoes-agricolas"; entrada = Map.of("combustivelTotalLHa", 1, "fracaoBiodiesel", 0); }
            else { endpoint = "calcular-pesticidas-pestlci"; entrada = Map.of("unidadeTerritorialRegional", "AGRESTE ALAGOANO", "aplicacoes", List.of(Map.of("produto", "Herbicida", "substancia", "Atrazine", "tipoCatalogo", "INVENTORIED", "quantidadeAplicada", 1, "unidadeQuantidade", "kg/ha", "fonteValoresPestLci", "Documento externo histórico", "distribuicaoInicial", Map.of("airKgHa", 1), "emissoesSecundarias", Map.of()))); }
            if (endpoint.startsWith("entrada")) {
                assertThat(putResponse("/api/emissoes/cadastros/" + id + "/" + endpoint, token, entrada).getStatusCode().value()).isEqualTo(422);
                continue;
            }
            else postOk("/api/emissoes/cadastros/" + id + "/" + endpoint, token, entrada);
            String path = "/api/trabalho/calculos-anteriores/" + id;
            var original = getOk(path, token);
            assertThat(original.at("/registro/podeExecutar").asBoolean()).isFalse();
            assertThat(postResponse(path + "/execucoes", token, comando(tipo, entrada)).getStatusCode().value()).isEqualTo(409);
            assertThat(getOk(path, token)).isEqualTo(original);
        }
    }

    @Test
    void execucaoAvulsaNaoEntraNaPreviaNemCriaRevisaoOuResultadoOficial() throws Exception {
        String token = tokenUsuario("inventario64@teste.local");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Inventário isolado", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of("nome", "Atual", "areaTotal", "10", "areaProdutiva", "10", "talhoes", List.of(), "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of("nome", "Safra", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        String revisao = "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText();
        String atual = "/api/trabalho/inventarios/" + inventario.path("id").asText();
        var previa = getOk(revisao + "/previa", token); var ciclos = getOk(revisao + "/ciclos", token); var antes = getOk(atual, token);
        int oficial = getResponse(atual + "/resultado-oficial", token).getStatusCode().value();
        String id = cadastro(token); postOk("/api/emissoes/cadastros/" + id + "/calcular-co2-fossil", token, co2());
        postOk("/api/trabalho/calculos-anteriores/" + id + "/execucoes", token, comando("CO2_FOSSIL", co2()));
        assertThat(getOk(revisao + "/previa", token)).isEqualTo(previa);
        assertThat(getOk(revisao + "/ciclos", token)).isEqualTo(ciclos);
        assertThat(getOk(atual, token)).isEqualTo(antes);
        assertThat(getResponse(atual + "/resultado-oficial", token).getStatusCode().value()).isEqualTo(oficial);
        assertThat(antes.path("revisaoOficialId").isNull()).isTrue();
    }

    private Map<String, Object> vinhaca(String teor, boolean ativo, boolean selecionado) {
        return Map.of("versaoPersonalizacao", 1, "fertilizantesMinerais", List.of(), "manures", List.of(), "vinhacas", List.of(Map.of("volume", "120000", "unidade", "L_HA", "nitrogenioTotalKgNM3", teor, "personalizacao", Map.of("ativo", ativo, "campos", selecionado ? List.of("nitrogenioTotalKgNM3") : List.of()))));
    }

    @Test
    void vinhaçaDesligadaUsaReferenciaEPreservaAjusteNoNovoHistorico() throws Exception {
        String token = tokenUsuario("personalizacao-64@teste.local");
        String id = cadastro(token);
        String path = "/api/trabalho/calculos-anteriores/" + id;
        var entrada = Map.of("versaoPersonalizacao", 1, "fertilizantesMinerais", java.util.List.of(), "manures", java.util.List.of(),
                "vinhacas", java.util.List.of(Map.of("volume", "120000", "unidade", "L_HA", "nitrogenioTotalKgNM3", "0",
                        "personalizacao", Map.of("ativo", false, "campos", java.util.List.of("nitrogenioTotalKgNM3")))));
        var salvo = postOk(path + "/execucoes", token, comando("AMONIA_BR", entrada));
        var novo = salvo.path("historico").get(0);
        assertThat(new BigDecimal(novo.path("resultado").path("totalKgNh3Ha").asText())).isEqualByComparingTo("16.611429");
        assertThat(novo.at("/entrada/vinhacas/0/nitrogenioTotalKgNM3").asText()).isEqualTo("0");
        assertThat(novo.at("/entrada/vinhacas/0/personalizacao/ativo").asBoolean()).isFalse();
        assertThat(novo.at("/entrada/vinhacas/0/personalizacao/campos")).hasSize(1);
        assertThat(novo.at("/entradaEfetiva/vinhacas/0/nitrogenioTotalKgNM3").isNull()).isTrue();
        assertThat(getOk(path, token)).isEqualTo(salvo);
        assertThat(postOk(path + "/execucoes", token, comando("AMONIA_BR", entrada))).isEqualTo(salvo);
    }

    @Test
    void executaCo2SemCitacaoMantendoOriginalAutoriaEIdempotencia() throws Exception {
        String token = tokenUsuario("sem-fonte-64@teste.local");
        String id = cadastro(token);
        postOk("/api/emissoes/cadastros/" + id + "/calcular-co2-fossil", token, co2());
        String path = "/api/trabalho/calculos-anteriores/" + id;
        var original = getOk(path, token);
        var comando = comando("CO2_FOSSIL", co2());
        var salvo = postOk(path + "/execucoes", token, comando);
        assertThat(salvo.path("historico")).hasSize(2);
        assertThat(salvo.path("historico").get(0)).isEqualTo(original.path("historico").get(0));
        var novo = salvo.path("historico").get(1);
        assertThat(new BigDecimal(novo.path("resultado").path("co2FossilKg").asText())).isEqualByComparingTo("440");
        assertThat(new BigDecimal(novo.path("resultado").path("co2FossilKgHa").asText())).isEqualByComparingTo("22");
        assertThat(new BigDecimal(novo.path("resultado").path("porToneladaKgCo2").asText())).isEqualByComparingTo("11");
        assertThat(novo.path("autorId").asText()).isEqualTo(getOk("/api/autenticacao/sessao", token).path("id").asText());
        assertThat(novo.path("contexto").path("fonte").isNull()).isTrue();
        assertThat(postOk(path + "/execucoes", token, comando)).isEqualTo(salvo);
        assertThat(getOk(path, token)).isEqualTo(salvo);
        assertThat(new BigDecimal(getOk("/api/emissoes/cadastros/" + id, token).path("resultado").path("co2FossilKgHa").asText())).isEqualByComparingTo("44");
        assertThat(salvo.path("registro").path("orientacao").asText()).doesNotContain("fonte");
    }

    private String cadastro(String token) throws Exception {
        var f = criarFazenda(token, "Histórica 64", new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("3"));
        var t = criarTalhao(token, f.path("id").asText(), "Recorte 64", new BigDecimal("10"), primeiraCultura(token).path("id").asText());
        return criarCadastro(token, t.path("id").asText(), LocalDate.of(2025, 6, 1)).path("id").asText();
    }
    private Map<String, Object> co2() {
        return Map.of("calcarioNaoDolomiticoKg", 1000, "calcarioDolomiticoKg", 0, "ureiaKg", 0, "uanKg", 0, "uasKg", 0);
    }
    private Map<String, Object> comando(String tipo, Object entrada) {
        return Map.of("tipoEsperado", tipo, "aplicacoesConferidas", true, "versaoEsperada", 0,
                "chaveIdempotente", "execucao-64", "motivo", "Conferência sem citação",
                "contexto", Map.of("areaHa", 20, "producaoTon", 40, "cultura", "Milho", "dataInicial", "2025-01-01", "dataFinal", "2025-12-31"), "entrada", entrada);
    }
}
