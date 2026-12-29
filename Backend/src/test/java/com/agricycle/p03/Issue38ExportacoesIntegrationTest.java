package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;
import java.nio.file.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

class Issue38ExportacoesIntegrationTest extends IntegrationTestSupport {
    @Autowired JdbcTemplate banco;

    @ParameterizedTest(name = "ICVCalc do cadastro aos arquivos — {0}")
    @ValueSource(strings = {"soja", "sucessao", "talhoes", "fazenda"})
    void reconciliaInventarioComIcvCalc(String nome) throws Exception {
        var casos = IcvCalcInventario.cenarios(nome);
        var talhoes = casos.stream().map(c -> Map.of("nome", c.talhao(), "area", c.areaHa().toPlainString()))
                .distinct().toList();
        var titulo = switch (nome) {
            case "soja" -> "Soja no talhão Norte";
            case "sucessao" -> "Soja e milho em sucessão";
            case "talhoes" -> "Soja em dois talhões";
            case "fazenda" -> "Soja e milho em três talhões";
            default -> throw new IllegalArgumentException(nome);
        };
        var f = prepararTerritorial(talhoes, "2023-07-01", "2024-06-30", titulo);
        var ciclos = new LinkedHashMap<String, IcvCalcInventario>();
        for (var caso : casos) {
            var talhao = f.inventario.at("/revisao/contexto/talhoes").valueStream()
                    .filter(t -> caso.talhao().equals(t.path("nome").asText())).findFirst().orElseThrow();
            var ciclo = concluir(f, talhao.required("id").asText(), caso.estacao(), caso::preencher);
            assertThat(ciclos.put(ciclo.required("id").asText(), caso)).isNull();
        }
        var leitor = objectMapper.reader().with(com.fasterxml.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        var resposta = getResponse(f.path + "/previa", f.token);
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode previa = leitor.readTree(resposta.getBody());
        finalizarRevisao(f);
        var exportacao = postOk(exportPath(f), f.token, pedido(f));
        var icv = download(f.token, exportacao, "ICV").getBody();
        var pdf = download(f.token, exportacao, "PDF").getBody();
        assertThat(hash(icv)).isEqualTo(exportacao.at("/arquivos/ICV/sha256").asText());
        assertThat(hash(pdf)).isEqualTo(exportacao.at("/arquivos/PDF/sha256").asText());
        var arquivos = unzip(icv);
        JsonNode snapshot = leitor.readTree(arquivos.get("snapshot.json"));
        JsonNode manifesto = leitor.readTree(arquivos.get("manifest.json"));
        assertThat(hash(arquivos.get("snapshot.json"))).isEqualTo(manifesto.required("snapshotSha256").asText());
        if (Boolean.getBoolean("icv.evidencias")) {
            var pasta = Files.createDirectories(Path.of("../.scratch/icv-integrado", nome));
            Files.write(pasta.resolve("relatorio.pdf"), pdf);
            Files.write(pasta.resolve("inventario.zip"), icv);
            for (var arquivo : List.of("fluxos.csv", "manifest.json", "snapshot.json", "declaracoes.csv"))
                Files.write(pasta.resolve(arquivo), arquivos.get(arquivo));
            Files.write(pasta.resolve("previa.json"), objectMapper.writeValueAsBytes(previa));
            try (var documento = Loader.loadPDF(pdf)) {
                Files.writeString(pasta.resolve("relatorio.txt"), new PDFTextStripper().getText(documento));
            }
        }
        assertAll(
                () -> IcvCalcInventario.conferir(ciclos, previa, snapshot),
                () -> ConferenciaEntregasIcv.conferir(snapshot, manifesto, arquivos.get("fluxos.csv"), pdf));
    }

    @Test void exportaPdfEIcvSemPreparacaoManualUsandoAProducaoDoCiclo() throws Exception {
        var f = preparar(); concluir(f);
        var pronta = getOk(f.path + "/prontidao", f.token);
        assertThat(pronta.path("preparacaoCompleta").asBoolean()).isTrue();
        postOk(f.path + "/finalizacao", f.token, Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(),
                "versoesCiclos", pronta.path("versoesCiclos"), "chaveIdempotente", UUID.randomUUID()));
        assertThat(getOk(f.path + "/exportacoes/preparacao", f.token).path("podeGerar").asBoolean()).isTrue();
        var exportacao = postOk(exportPath(f), f.token, pedido(f));
        var arquivos = unzip(download(f.token, exportacao, "ICV").getBody());
        assertThat(objectMapper.readTree(arquivos.get("manifest.json")).path("metadataDataset").isObject()).isTrue();
        assertThat(objectMapper.readTree(arquivos.get("manifest.json")).path("metadataDataset")).isEmpty();
        var referencias = objectMapper.readTree(arquivos.get("manifest.json")).path("fluxosReferencia");
        assertThat(referencias).hasSize(1);
        assertThat(referencias.get(0).path("codigo").asText()).isEqualTo("maize");
        assertThat(referencias.get(0).path("produto").asText()).isEqualTo("Milho");
        assertThat(referencias.get(0).path("quantidade").asText()).isEqualTo("6000");
        assertThat(referencias.get(0).path("unidadeSi").asText()).isEqualTo("kg");
        try (var pdf = Loader.loadPDF(download(f.token, exportacao, "PDF").getBody())) {
            assertThat(new PDFTextStripper().getText(pdf)).contains("Inventário de fluxos", "Referências e fontes", "Responsável pela emissão")
                    .doesNotContain("Informações complementares preservadas");
        }
    }

    @Test void pacoteTemPayloadsReconciliadosHashesEBytesImutaveis() throws Exception {
        var f = pronta(); var pedido = pedido(f); var exportacao = postOk(exportPath(f), f.token, pedido);
        assertThat(postOk(exportPath(f), f.token, pedido)).isEqualTo(exportacao);
        var download = download(f.token, exportacao, "ICV");
        assertThat(download.getStatusCode().value()).isEqualTo(200);
        assertThat(download.getHeaders().getContentType().toString()).isEqualTo("application/zip");
        assertThat(download.getHeaders().getFirst("Content-Disposition")).contains("attachment", ".zip");
        assertThat(download.getHeaders().getETag()).isEqualTo("\"" + hash(download.getBody()) + "\"");
        assertThat(download(f.token, exportacao, "ICV").getBody()).isEqualTo(download.getBody());
        var pdf = download(f.token, exportacao, "PDF");
        assertThat(pdf.getStatusCode().value()).isEqualTo(200);
        assertThat(pdf.getHeaders().getContentType().toString()).isEqualTo("application/pdf");
        assertThat(hash(pdf.getBody())).isEqualTo(exportacao.at("/arquivos/PDF/sha256").asText());
        assertThat(download(f.token, exportacao, "PDF").getBody()).isEqualTo(pdf.getBody());
        Files.createDirectories(Path.of("../.scratch/exportacoes-evidencias"));
        Files.write(Path.of("../.scratch/exportacoes-evidencias/relatorio-extenso.pdf"), pdf.getBody());
        try (var documento = Loader.loadPDF(pdf.getBody())) {
            assertThat(documento.getNumberOfPages()).isBetween(3, 8);
            assertThat(new PDFTextStripper().getText(documento)).contains("FINAL", "Propriedade e recorte da avaliação", "Inventário de fluxos", "Metodologia", "17,82", "8,91", "2,97 x 10^-3", "Por 1 ha", "Por 1 kg", "Emissões para o ar", "Emissões para o solo agrícola", "Referências e fontes", "AGRAMMON GROUP.", "FREIERMUTH, R.")
                    .doesNotContain("Qualidade dos dados", "Pedigree", "Guia Qualidata", "Método de qualidade dos dados")
                    .doesNotContain(exportacao.path("snapshotSha256").asText(), exportacao.path("id").asText(), f.inventario.path("id").asText(), f.inventario.at("/revisao/id").asText(), "SHA-256")
                    .doesNotContain("BR - Calc", "Input Data", "REGIONAL_FATOR", "Origens preservadas", "[U+");
        }
        var arquivos = unzip(download.getBody());
        assertThat(objectMapper.readTree(arquivos.get("snapshot.json")).at("/preparacaoEntrega/qualidades")).isEmpty();
        var bibliografia = objectMapper.readTree(arquivos.get("snapshot.json")).path("bibliografia");
        assertThat(bibliografia.path("referencias").findValuesAsText("citacao")).anyMatch(c -> c.contains("Version 3.0.") && c.contains("2015"));
        assertThat(bibliografia.at("/proveniencia/sha256").asText()).isEqualTo("9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec");
        assertThat(arquivos.keySet()).containsExactlyInAnyOrder("manifest.json", "snapshot.json", "fluxos.csv", "declaracoes.csv", "checksums.sha256");
        var manifesto = objectMapper.readTree(arquivos.get("manifest.json"));
        assertThat(manifesto.path("snapshotSha256").asText()).isEqualTo(hash(arquivos.get("snapshot.json"))).isEqualTo(exportacao.path("snapshotSha256").asText());
        for (var arquivo : manifesto.path("arquivos")) assertThat(arquivo.path("sha256").asText()).isEqualTo(hash(arquivos.get(arquivo.path("nome").asText())));
        var checks = new String(arquivos.get("checksums.sha256"), StandardCharsets.UTF_8);
        assertThat(checks).doesNotContain("checksums.sha256");
        for (String linha : checks.lines().toList()) assertThat(linha.substring(0, 64)).isEqualTo(hash(arquivos.get(linha.substring(66))));
        var csv = new String(arquivos.get("fluxos.csv"), StandardCharsets.UTF_8);
        assertThat(csv).contains("snapshot_sha256", "17.82", "8.910000000000", "0.002970000000", "REMOCAO_DO_AR", "FLUXO_REFERENCIA");
        assertThat(csv).doesNotContain("[Select]", "NaN", "Infinity");
        assertThat(new String(arquivos.get("declaracoes.csv"), StandardCharsets.UTF_8).lines()).hasSize(1);
        // Abrir uma correção permite novas entregas da oficial enquanto a cópia estiver em rascunho.
        var path = "/api/trabalho/inventarios/" + f.inventario.path("id").asText();
        var inventario = getOk(path, f.token);
        postOk(path + "/revisoes", f.token, Map.of("versaoEsperada", inventario.path("versao").asLong(), "origemRevisaoId", f.inventario.at("/revisao/id").asText(), "chaveIdempotente", UUID.randomUUID()));
        assertThat(download(f.token, exportacao, "ICV").getBody()).isEqualTo(download.getBody());
        var outra = postOk(exportPath(f), f.token, pedido(f));
        assertThat(outra.path("id")).isNotEqualTo(exportacao.path("id"));
        assertThat(getOk(exportPath(f), f.token)).hasSize(2);
    }

    @Test void composicaoMenorFiltraConteudoNosDoisFormatosSemRemoverEnvelopeTecnico() throws Exception {
        var f = pronta(); var pedido = new HashMap<>(pedido(f)); pedido.put("modulos", List.of("IDENTIFICACAO"));
        var exportacao = postOk(exportPath(f), f.token, pedido);
        var arquivos = unzip(download(f.token, exportacao, "ICV").getBody());
        var csv = new String(arquivos.get("fluxos.csv"), StandardCharsets.UTF_8);
        assertThat(csv).contains("FLUXO_REFERENCIA").doesNotContain("EMISSAO_ELEMENTAR", "ENTRADA_TECNOSFERA");
        var pdf = download(f.token, exportacao, "PDF");
        try (var documento = Loader.loadPDF(pdf.getBody())) {
            assertThat(new PDFTextStripper().getText(documento)).contains("Responsável pela emissão", "Revisão e formato", "1.2 Produção de referência por Ciclo")
                    .doesNotContain(exportacao.path("snapshotSha256").asText(), exportacao.path("id").asText(), "SHA-256", "Inventário de fluxos",
                            "Qualidade dos dados", "Insumos declarados - entradas da tecnosfera", "1.3 Ciclos incluídos", "Ciclo / cultura");
        }
        Files.createDirectories(Path.of("../.scratch/exportacoes-evidencias"));
        Files.write(Path.of("../.scratch/exportacoes-evidencias/relatorio-curto.pdf"), pdf.getBody());
        var soResultados = new HashMap<>(pedido(f)); soResultados.put("modulos", List.of("RESULTADOS"));
        var resultados = postOk(exportPath(f), f.token, soResultados);
        try (var documento = Loader.loadPDF(download(f.token, resultados, "PDF").getBody())) {
            assertThat(new PDFTextStripper().getText(documento)).contains("Inventário de fluxos", "Por 1 ha", "Por 1 kg", "8,91", "2,97 x 10^-3")
                    .doesNotContain("Pedigree", "Qualidade dos dados", "Referências e fontes");
        }
    }

    @Test void acessoVersaoIdempotenciaEEscopoSaoVerificados() throws Exception {
        var f = pronta(); var pedido = pedido(f); var exportacao = postOk(exportPath(f), f.token, pedido);
        var outro = tokenUsuario("outro-export-" + UUID.randomUUID() + "@agricycle.local");
        assertThat(postResponse(exportPath(f), tokenAdmin(), pedido).getStatusCode().value()).isEqualTo(403);
        assertThat(postResponse(exportPath(f), outro, pedido).getStatusCode().value()).isEqualTo(404);
        assertThat(getResponse(exportPath(f), outro).getStatusCode().value()).isEqualTo(404);
        assertThat(download(outro, exportacao, "ICV").getStatusCode().value()).isEqualTo(404);
        assertThat(download(tokenAdmin(), exportacao, "ICV").getStatusCode().value()).isEqualTo(200);
        String auditoriaPath = "/api/trabalho/projetos/" + f.inventario.path("projetoId").asText() + "/auditoria";
        var admin = tokenAdmin();
        getOk("/api/trabalho/exportacoes/" + exportacao.path("id").asText(), admin);
        assertThat(download(admin, exportacao, "PDF").getStatusCode().value()).isEqualTo(200);
        assertThat(download(admin, exportacao, "INEXISTENTE").getStatusCode().value()).isEqualTo(404);
        var eventos = getOk(auditoriaPath, f.token);
        assertThat(eventos).filteredOn(e -> e.path("acao").asText().equals("BAIXAR_EXPORTACAO")).hasSize(2).allSatisfy(e -> {
            assertThat(e.path("dados").path("exportacaoId")).isEqualTo(exportacao.path("id"));
            assertThat(e.path("dados").path("sha256").asText()).hasSize(64);
            assertThat(e.path("versaoAnterior")).isEqualTo(e.path("versaoPosterior"));
        });
        assertThat(eventos).filteredOn(e -> e.path("acao").asText().equals("CONSULTAR_EXPORTACAO")).hasSize(1);
        getOk("/api/trabalho/inventarios/" + f.inventario.path("id").asText() + "/resultado-oficial", admin);
        getOk("/api/trabalho/revisoes/" + f.inventario.at("/revisao/id").asText() + "/resultado-finalizado", admin);
        assertThat(getOk(auditoriaPath, f.token)).filteredOn(e -> e.path("acao").asText().equals("CONSULTAR_RESULTADO_FINALIZADO")).hasSize(2);
        var errado = new HashMap<>(pedido(f)); errado.put("versaoEsperada", 1);
        assertThat(postResponse(exportPath(f), f.token, errado).getStatusCode().value()).isEqualTo(409);
        var repetido = new HashMap<>(pedido); repetido.put("escopo", "CULTURA"); repetido.put("selecao", "maize");
        assertThat(postResponse(exportPath(f), f.token, repetido).getStatusCode().value()).isEqualTo(409);
        var recorte = new HashMap<>(pedido(f)); recorte.put("escopo", "CULTURA"); recorte.put("selecao", "maize");
        var porCultura = postOk(exportPath(f), f.token, recorte);
        assertThat(porCultura.path("escopo").asText()).isEqualTo("CULTURA");
        assertThat(porCultura.path("selecao").asText()).isEqualTo("maize");
        assertThat(porCultura.path("selecaoNome").asText()).isEqualTo("Milho");
        recorte.put("chaveIdempotente", UUID.randomUUID()); recorte.put("selecao", "outra-cultura");
        assertThat(postResponse(exportPath(f), f.token, recorte).getStatusCode().value()).isEqualTo(422);
    }

    @Test void rascunhoNaoGeraArquivosEFinalizacaoDispensaPreparacaoManual() throws Exception {
        var f = preparar();
        var pedido = Map.of("revisaoId", f.inventario.at("/revisao/id").asText(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID());
        assertThat(postResponse(exportPath(f), f.token, pedido).getStatusCode().value()).isEqualTo(422);
        concluir(f); var pronta = getOk(f.path + "/prontidao", f.token);
        var oficial = postOk(f.path + "/finalizacao", f.token, Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(), "versoesCiclos", pronta.path("versoesCiclos"), "chaveIdempotente", UUID.randomUUID()));
        assertThat(postResponse(exportPath(f), f.token, Map.of("revisaoId", f.inventario.at("/revisao/id").asText(), "versaoEsperada", oficial.at("/revisao/versao").asLong(), "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(200);
        assertThat(getOk(exportPath(f), f.token)).hasSize(1);
    }

    @Test void exportaAplicacaoDaSafraDoTalhaoNoPdfENoIcv() throws Exception {
        var f = prepararTerritorial(1);
        var talhao = f.inventario.at("/revisao/contexto/talhoes/0");
        var talhaoId = talhao.path("id").asText();
        concluir(f, talhaoId);
        finalizarPreparacao(f);
        var pedido = new HashMap<>(pedido(f));
        pedido.put("escopo", "TALHAO");
        pedido.put("selecao", talhaoId);
        var exportacao = postOk(exportPath(f), f.token, pedido);
        var arquivos = unzip(download(f.token, exportacao, "ICV").getBody());
        var csv = new String(arquivos.get("fluxos.csv"), StandardCharsets.UTF_8);
        var aplicacao = objectMapper.readTree(arquivos.get("snapshot.json"))
                .at("/ciclos/0/documento/etapas/0/recortes/0/entradas/0");
        assertThat(aplicacao.path("produto").asText()).isEqualTo("Urea");
        try (var pdf = Loader.loadPDF(download(f.token, exportacao, "PDF").getBody())) {
            var texto = new PDFTextStripper().getText(pdf);
            assertAll(
                    () -> assertThat(csv.lines().filter(l -> l.contains("\"ENTRADA_TECNOSFERA\"")))
                            .singleElement().asString().contains(talhaoId, aplicacao.path("id").asText(), "\"Urea\"", "\"100\",\"kg/ha\""),
                    () -> assertThat(texto.replaceAll("\\s+", " ")).containsOnlyOnce(talhao.path("nome").asText() + " Adubação Ureia 100,00 kg/ha")
                            .doesNotContain("Não há insumos declarados", talhaoId));
        }
    }

    @Test void exportaSojaEMilhoEmSucessaoNoMesmoAnoAgricola() throws Exception {
        var f = prepararTerritorial(1, "2023-07-01", "2024-06-30");
        var talhao = f.inventario.at("/revisao/contexto/talhoes/0/id").asText();
        // Datas de soja da Casa Amarela. Milho e medições por Ciclo são sintéticos.
        concluir(f, talhao, "VERAO", doc -> {
            doc.put("culturaCodigo", "soybeans").put("dataInicial", "2023-10-01").put("dataFinal", "2024-01-20");
            doc.withObject("/contextoCarbono/lucBrluc").put("produtoAgricola", "Soja").put("periodoBrluc", "2024");
            doc.withObject("/erosao/consolidada/soloErodidoMedidoKgHaAno").put("valor", "600");
            doc.withObject("/metais").put("anoReferencia", "2023/2024").put("fontePeriodo", "Registro da soja");
        });
        concluir(f, talhao, "INVERNO", doc -> {
            doc.put("dataInicial", "2024-01-21").put("dataFinal", "2024-06-05");
            doc.withObject("/contextoCarbono/lucBrluc").put("periodoBrluc", "2024");
            doc.withObject("/erosao/consolidada/soloErodidoMedidoKgHaAno").put("valor", "400");
            doc.withObject("/metais").put("anoReferencia", "2023/2024").put("fontePeriodo", "Registro do milho");
        });
        var pronta = getOk(f.path + "/prontidao", f.token);
        assertThat(pronta.path("pronta").asBoolean()).as(pronta.path("bloqueios").toString()).isTrue();
        postOk(f.path + "/finalizacao", f.token, Map.of("versaoEsperada", pronta.path("revisaoVersao").asLong(),
                "versoesCiclos", pronta.path("versoesCiclos"), "chaveIdempotente", UUID.randomUUID()));
        var exportacao = postOk(exportPath(f), f.token, pedido(f));
        var arquivos = unzip(download(f.token, exportacao, "ICV").getBody());
        var snapshot = objectMapper.readTree(arquivos.get("snapshot.json"));
        assertThat(snapshot.path("motores")).filteredOn(m -> "METAIS_PESADOS".equals(m.path("motor").asText()))
                .hasSize(2).allSatisfy(m -> {
                    var adaptacao = m.at("/snapshotAtual/adaptacao");
                    assertThat(adaptacao.path("anoReferencia").asText()).isEqualTo("2023/2024");
                    assertThat(adaptacao.path("baseTemporal").asText()).isEqualTo("ANUAL");
                });
        // Cd por Ciclo em kg = solo erodido × 0,435 × 1,86 × 0,2 × 2 ha / 10^6, arredondado no fim.
        assertThat(snapshot.path("consolidado")).filteredOn(c -> "CD_AGUA_SUPERFICIAL".equals(c.path("codigoFluxo").asText()))
                .allSatisfy(c -> assertThat(c.path("anoReferencia").asText()).isEqualTo("2023/2024"))
                .extracting(c -> c.path("dataInicial").asText(), c -> c.path("dataFinal").asText(),
                        c -> c.path("quantidadeAbsoluta").decimalValue().toPlainString())
                .containsExactlyInAnyOrder(org.assertj.core.api.Assertions.tuple("2023-10-01", "2024-01-20", "0.000194"),
                        org.assertj.core.api.Assertions.tuple("2024-01-21", "2024-06-05", "0.000129"));
        try (var pdf = Loader.loadPDF(download(f.token, exportacao, "PDF").getBody())) {
            var texto = new PDFTextStripper().getText(pdf).replaceAll("\\s+", " ");
            assertThat(texto).containsOnlyOnce("01/10/2023 a 20/01/2024 | Metais no ano agrícola 2023/2024")
                    .containsOnlyOnce("21/01/2024 a 05/06/2024 | Metais no ano agrícola 2023/2024");
        }
    }

    @Test void previaSeparaReferenciasAgricolasDistintasMesmoComDatasIguais() throws Exception {
        var f = prepararTerritorial(2);
        var talhoes = f.inventario.at("/revisao/contexto/talhoes");
        var referencias = List.of("2025/2026", "2026/2027");
        for (int i = 0; i < referencias.size(); i++) {
            String referencia = referencias.get(i);
            concluir(f, talhoes.path(i).path("id").asText(), "VERAO", doc -> {
                doc.put("dataInicial", "2026-04-01").put("dataFinal", "2026-06-30");
                doc.withObject("/metais").put("anoReferencia", referencia).put("fontePeriodo", "Safra " + referencia);
            });
        }
        var previa = getOk(f.path + "/previa", f.token);
        assertThat(previa.path("subtotalValidado")).filteredOn(c -> "CD_AGUA_SUPERFICIAL".equals(c.path("codigoFluxo").asText()))
                .extracting(c -> c.path("anoReferencia").asText()).containsExactlyInAnyOrderElementsOf(referencias);
    }

    @Test void talhaoExclusivoExportaEScopoCompartilhadoNaoInventaRateio() throws Exception {
        for (int quantidade : List.of(1, 2)) {
            var f = pronta(prepararTerritorial(quantidade));
            var pedido = new HashMap<>(pedido(f)); pedido.put("escopo", "TALHAO");
            pedido.put("selecao", f.inventario.at("/revisao/contexto/talhoes/0/id").asText());
            var resposta = postResponse(exportPath(f), f.token, pedido);
            assertThat(resposta.getStatusCode().value()).as(resposta.getBody()).isEqualTo(quantidade == 1 ? 200 : 422);
            if (quantidade == 1) {
                var arquivos = unzip(download(f.token, body(resposta), "ICV").getBody());
                assertThat(new String(arquivos.get("fluxos.csv"), StandardCharsets.UTF_8)).contains(pedido.get("selecao").toString());
            } else assertThat(getOk(exportPath(f), f.token)).isEmpty();
        }
    }
    @Test void falhaDePersistenciaReverteArtefatosReciboEAuditoria() throws Exception {
        var f = pronta(); var pedido = pedido(f);
        banco.execute("alter table exportacoes_inventario add constraint exportacao_rollback check (revisao_id <> '" + f.inventario.at("/revisao/id").asText() + "')");
        try { assertThat(postResponse(exportPath(f), f.token, pedido).getStatusCode().value()).isEqualTo(500); }
        finally { banco.execute("alter table exportacoes_inventario drop constraint exportacao_rollback"); }
        assertThat(getOk(exportPath(f), f.token)).isEmpty();
        assertThat(postOk(exportPath(f), f.token, pedido).path("id").asText()).isNotBlank();
        assertThat(getOk(exportPath(f), f.token)).hasSize(1);
    }
    @Test void recorteDeCicloNaoIncluiContribuicoesOuQualidadesDeOutroCiclo() throws Exception {
        var f = preparar(); var primeiro = concluir(f); concluir(f); finalizarPreparacao(f);
        var pedido = new HashMap<>(pedido(f)); pedido.put("escopo", "CICLO"); pedido.put("selecao", primeiro.path("id").asText());
        var exportacao = postOk(exportPath(f), f.token, pedido);
        var arquivos = unzip(download(f.token, exportacao, "ICV").getBody());
        var snapshot = objectMapper.readTree(arquivos.get("snapshot.json"));
        assertThat(snapshot.path("ciclos")).hasSize(1);
        assertThat(snapshot.path("fluxosReferencia")).hasSize(1).allMatch(r -> r.path("cicloId").equals(primeiro.path("id")));
        assertThat(snapshot.path("contribuicoes")).allMatch(c -> c.path("cicloId").equals(primeiro.path("id")));
        assertThat(snapshot.at("/preparacaoEntrega/qualidades")).allMatch(q -> q.at("/contribuicao/cicloId").equals(primeiro.path("id")));
        assertThat(snapshot.at("/prontidaoGlobal/ciclosConcluidos").asInt()).isEqualTo(2);
        for (String escopo : List.of("OUTRO", "TALHAO")) {
            var invalido = new HashMap<>(pedido(f)); invalido.put("escopo", escopo); invalido.put("selecao", UUID.randomUUID());
            assertThat(postResponse(exportPath(f), f.token, invalido).getStatusCode().value()).isEqualTo(422);
        }
    }
    @Test void correcaoDeDoseAposEdicaoDoTalhaoPreservaOficialPdfEIcv() throws Exception {
        var soja = IcvCalcInventario.cenarios("soja").getFirst();
        var f = prepararTerritorial(List.of(Map.of("nome", soja.talhao(), "area", soja.areaHa().toPlainString())),
                "2023-07-01", "2024-06-30", "Soja no talhão Norte");
        String inventario = "/api/trabalho/inventarios/" + f.inventario.required("id").asText();
        String fazenda = "/api/trabalho/fazendas/" + f.inventario.required("fazendaId").asText();
        String talhao = f.inventario.requiredAt("/revisao/contexto/talhoes/0/id").asText();
        var original = concluir(f, talhao, soja.estacao(), soja::preencher);
        var oficial = finalizarRevisao(f);
        var primeira = exportarSoja(f, "30", "5.346");

        // O cadastro passa a 4 ha. As duas revisões devem conservar os 2 ha originais.
        var cadastro = getOk(fazenda, f.token);
        var alterado = putOk(fazenda + "/talhoes/" + talhao, f.token, Map.of("nome", "Norte ampliado", "area", "4",
                "versaoFazenda", cadastro.required("versao").asLong(), "versaoEsperada", cadastro.requiredAt("/talhoes/0/versao").asLong(),
                "chaveIdempotente", UUID.randomUUID()));
        assertThat(alterado.requiredAt("/talhoes/0/nome").asText()).isEqualTo("Norte ampliado");
        assertThat(new java.math.BigDecimal(alterado.requiredAt("/talhoes/0/area").asText())).isEqualByComparingTo("4");
        assertThat(getOk(inventario + "/resultado-oficial", f.token)).isEqualTo(oficial);
        conferirDownloads(f.token, primeira);

        var nova = postOk(inventario + "/revisoes", f.token, Map.of(
                "versaoEsperada", getOk(inventario, f.token).required("versao").asLong(),
                "origemRevisaoId", oficial.requiredAt("/revisao/id").asText(), "chaveIdempotente", UUID.randomUUID()));
        assertThat(nova.requiredAt("/revisao/contexto")).isEqualTo(oficial.requiredAt("/revisao/contexto"));
        var f2 = new Fixture(f.token, "/api/trabalho/revisoes/" + nova.requiredAt("/revisao/id").asText(), nova);
        var copia = getOk(f2.path + "/ciclos", f.token).requiredAt("/ciclos/0");
        assertThat(copia.required("origemId")).isEqualTo(original.required("id"));
        String caminho = "/api/trabalho/ciclos/" + copia.required("id").asText();
        ObjectNode documento = copia.required("documento").deepCopy();
        documento.withObject("/etapas/0/recortes/0/entradas/0/quantidade").put("valor", "60");
        var salvo = putOk(caminho + "/documento", f.token, Map.of("documento", documento,
                "versaoEsperada", copia.required("versao").asLong(), "sessaoEdicao", UUID.randomUUID(), "chaveIdempotente", UUID.randomUUID()));
        assertThat(salvo.path("estado").asText()).isEqualTo("CONCLUIDO");
        assertThat(getOk(inventario + "/resultado-oficial", f.token)).isEqualTo(oficial);

        var corrigida = finalizarRevisao(f2);
        var segunda = exportarSoja(f2, "60", "10.692");
        assertThat(segunda.registro.required("snapshotSha256")).isNotEqualTo(primeira.registro.required("snapshotSha256"));
        assertThat(getOk(inventario + "/resultado-oficial", f.token)).isEqualTo(corrigida);
        assertThat(getOk(f.path + "/resultado-finalizado", f.token)).isEqualTo(oficial);
        conferirDownloads(f.token, primeira);
    }

    private record Entrega(JsonNode registro, byte[] pdf, byte[] icv) {}

    private void conferirDownloads(String token, Entrega entrega) {
        assertThat(download(token, entrega.registro, "PDF").getBody()).isEqualTo(entrega.pdf);
        assertThat(download(token, entrega.registro, "ICV").getBody()).isEqualTo(entrega.icv);
    }

    private Entrega exportarSoja(Fixture f, String dose, String massaNh3) throws Exception {
        var registro = postOk(exportPath(f), f.token, pedido(f));
        var icv = download(f.token, registro, "ICV").getBody();
        var pdf = download(f.token, registro, "PDF").getBody();
        var arquivos = unzip(icv);
        var leitor = objectMapper.reader().with(com.fasterxml.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        JsonNode snapshot = leitor.readTree(arquivos.get("snapshot.json"));
        assertThat(snapshot.requiredAt("/revisao/id")).isEqualTo(f.inventario.requiredAt("/revisao/id"));
        assertThat(snapshot.requiredAt("/revisao/contexto/talhoes/0/nome").asText()).isEqualTo("Norte");
        assertThat(snapshot.requiredAt("/ciclos/0/documento/etapas/0/recortes/0/entradas/0/quantidade/valor").asText()).isEqualTo(dose);
        var amonia = resultadoDoMotor(snapshot.required("contribuicoes"), "AMONIA");
        assertThat(amonia.required("areaAtividadeHa").decimalValue()).isEqualByComparingTo("2");
        assertThat(amonia.required("quantidadeAbsoluta").decimalValue()).isEqualByComparingTo(massaNh3);
        ConferenciaEntregasIcv.conferir(snapshot, leitor.readTree(arquivos.get("manifest.json")), arquivos.get("fluxos.csv"), pdf);
        return new Entrega(registro, pdf, icv);
    }

    @Test void revisaoHistoricaMantemDownloadsSemOferecerNovaGeracao() throws Exception {
        var f = pronta(); var antiga = postOk(exportPath(f), f.token, pedido(f));
        String inventarioPath = "/api/trabalho/inventarios/" + f.inventario.path("id").asText();
        var atual = getOk(inventarioPath, f.token);
        var nova = postOk(inventarioPath + "/revisoes", f.token, Map.of("versaoEsperada", atual.path("versao").asLong(), "origemRevisaoId", f.inventario.at("/revisao/id").asText(), "chaveIdempotente", UUID.randomUUID()));
        var f2 = new Fixture(f.token, "/api/trabalho/revisoes/" + nova.at("/revisao/id").asText(), nova);
        var ciclo = getOk(f2.path + "/ciclos", f.token).path("ciclos").get(0);
        assertThat(ciclo.path("estado").asText()).isEqualTo("CONCLUIDO");
        finalizarPreparacao(f2);
        var preparacao = getOk(f.path + "/exportacoes/preparacao", f.token);
        assertThat(preparacao.path("podeGerar").asBoolean()).isFalse();
        assertThat(preparacao.path("pendencias").toString()).contains("oficial atual");
        assertThat(getOk(f2.path + "/exportacoes/preparacao", f.token).path("podeGerar").asBoolean()).isTrue();
        assertThat(download(f.token, antiga, "PDF").getStatusCode().value()).isEqualTo(200);
        assertThat(postResponse(exportPath(f), f.token, pedido(f)).getStatusCode().value()).isEqualTo(409);
    }
    private Fixture pronta() throws Exception { return pronta(preparar()); }
    private Fixture pronta(Fixture f) throws Exception {
        concluir(f);
        finalizarPreparacao(f); return f;
    }
    private void finalizarPreparacao(Fixture f) throws Exception {
        var preparacao = getOk(f.path + "/preparacao-entrega", f.token);
        preparacao = salvar(f, preparacao.path("revisaoVersao").asLong(), metadadosCompletos());
        assertThat(preparacao.path("campos")).noneMatch(c -> "qualidade".equals(c.path("grupo").asText()) || "metodoQualidadeDados".equals(c.path("codigo").asText()));
        assertThat(preparacao.path("preparacaoCompleta").asBoolean()).isTrue();
        finalizarRevisao(f);
    }
    private JsonNode finalizarRevisao(Fixture f) throws Exception {
        var pronta = getOk(f.path + "/prontidao", f.token);
        return postOk(f.path + "/finalizacao", f.token, Map.of("versaoEsperada", pronta.required("revisaoVersao").asLong(),
                "versoesCiclos", pronta.required("versoesCiclos"), "chaveIdempotente", UUID.randomUUID()));
    }
    private Map<String, Object> pedido(Fixture f) throws Exception {
        var prep = getOk(f.path + "/exportacoes/preparacao", f.token);
        return Map.of("revisaoId", f.inventario.at("/revisao/id").asText(), "versaoEsperada", prep.path("versaoEsperada").asLong(), "chaveIdempotente", UUID.randomUUID());
    }
    private String exportPath(Fixture f) { return "/api/trabalho/inventarios/" + f.inventario.path("id").asText() + "/exportacoes"; }
    private ResponseEntity<byte[]> download(String token, JsonNode exportacao, String tipo) {
        var headers = new HttpHeaders(); headers.setBearerAuth(token);
        return rest.exchange("/api/trabalho/exportacoes/" + exportacao.path("id").asText() + "/arquivos/" + tipo, HttpMethod.GET, new HttpEntity<>(headers), byte[].class);
    }
    private static final String REFERENCIAS_TECNICAS =
            "(?i)planilh|icv[ _-]*calc|workbook|BR - (Calc|LCI)|Input Data|\\.xlsx|celulaOrigem|celulaFormula|carbon-uptake-wfldb-2019|N2O_AR_E133|BR_CALC|VLOOKUP|NoBufferRes|Vehicle_Fuel_emissions|!\\$?[A-Z]{1,3}\\$?\\d+";
    private Map<String, byte[]> unzip(byte[] bytes) throws IOException {
        var arquivos = new LinkedHashMap<String, byte[]>();
        try (var zip = new ZipInputStream(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8)) { for (var e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) arquivos.put(e.getName(), zip.readAllBytes()); }
        arquivos.forEach((nome, conteudo) -> assertThat(new String(conteudo, StandardCharsets.UTF_8))
                .as("Referências técnicas em %s", nome)
                .doesNotContainPattern(REFERENCIAS_TECNICAS));
        return arquivos;
    }
    private String hash(byte[] bytes) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
    private JsonNode salvar(Fixture f, long versao, JsonNode dados) throws Exception {
        return putOk(f.path + "/preparacao-entrega", f.token, Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID(), "dados", dados));
    }
    private ObjectNode metadadosCompletos() {
        ObjectNode dados = objectMapper.createObjectNode(), metadados = dados.putObject("metadados");
        // Valores sintéticos explícitos; não são defaults fornecidos pelo produto.
        for (String campo : List.of("identificacao", "idioma", "administracao", "primarioOuReferencia", "coberturaTemporal",
                "coberturaTecnologica", "coberturaGeografica", "representatividade", "validade", "aplicacaoPretendida",
                "abordagemIcv", "cutoff", "agregacao", "fronteiraSistema", "conexoesIntermediarias", "multifuncionalidadeAlocacao",
                "tratamentoMudancaUsoTerra", "validacao", "bensCapital", "revisaoCritica")) metadados.put(campo, "Avaliação explícita da fixture");
        metadados.put("identificacao", "Exemplo de inventário agrícola de milho, com dados sintéticos.")
                .put("idioma", "Português (Brasil)").put("administracao", "Equipe técnica AgriCycle - demonstração")
                .put("primarioOuReferencia", "Dados primários simulados.").put("coberturaTemporal", "01/01/2026 a 31/12/2026")
                .put("coberturaGeografica", "Mato Grosso, Brasil (cenário simulado)").put("coberturaTecnologica", "Cultivo de milho; manejo e insumos simulados.")
                .put("representatividade", "Exemplo didático de um Ciclo, sem representatividade estatística.").put("validade", "Uso exclusivo para demonstração do sistema.")
                .put("aplicacaoPretendida", "Exemplificar a leitura e a exportação dos resultados.").put("abordagemIcv", "Inventário de entradas e saídas ambientais por Ciclo produtivo.")
                .put("cutoff", "Dados e atividades declarados no cenário demonstrativo.").put("agregacao", "Fluxos por substância, ambiente e base temporal.")
                .put("fronteiraSistema", "Atividades agrícolas incluídas no Ciclo simulado.").put("conexoesIntermediarias", "Não avaliadas neste exemplo.")
                .put("multifuncionalidadeAlocacao", "Produção integral do Ciclo, sem coprodutos.").put("tratamentoMudancaUsoTerra", "Taxa de mudança de uso da terra declarada como zero.")
                .put("validacao", "Conferência automatizada do fluxo de exportação.")
                .put("bensCapital", "Não incluídos no cenário.").put("revisaoCritica", "Não realizada. Dados sintéticos.");
        var fluxo = dados.putObject("fluxoReferencia");
        fluxo.put("codigo", "MILHO").put("nome", "Milho da safra").put("produto", "Milho").put("unidadeSi", "kg")
                .put("regraAlocacao", "Produção da safra").put("quantidade", "1");
        return dados;
    }
    private Map<String, Object> comando(long versao) { return Map.of("versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID()); }
    private ObjectNode medida(String valor, String unidade) { return objectMapper.createObjectNode().put("valor", valor).put("unidade", unidade).put("escala", 6); }
    private JsonNode concluir(Fixture f) throws Exception { return concluir(f, null); }
    private JsonNode concluir(Fixture f, String talhaoSafra) throws Exception {
        return concluir(f, talhaoSafra, "VERAO", doc -> {});
    }
    private JsonNode concluir(Fixture f, String talhaoSafra, String estacao, java.util.function.Consumer<ObjectNode> ajustar) throws Exception {
        var criacao = new HashMap<>(comando(getOk(f.path, f.token).path("versao").asLong()));
        if (talhaoSafra != null) {
            criacao.put("talhaoId", talhaoSafra);
            criacao.put("estacao", estacao);
        }
        var ciclo = postOk(f.path + "/ciclos", f.token, criacao);
        var doc = (ObjectNode) ciclo.path("documento").deepCopy();
        doc.put("culturaCodigo", "maize").put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        if (talhaoSafra == null) {
            doc.put("nome", "Milho anual");
            doc.set("area", medida("2", "ha")); doc.set("producao", medida("6", "t"));
        } else {
            ((ObjectNode) doc.at("/safra/produtividade")).put("valor", "3000.00").put("unidade", "kg/ha");
        }
        var ocupacoes = doc.putArray("ocupacoes");
        for (var outro : getOk(f.path + "/ciclos", f.token).path("ciclos")) if (talhaoSafra == null && !outro.path("id").equals(ciclo.path("id")))
            ocupacoes.addObject().put("cicloId", outro.path("id").asText()).put("talhaoId", (String) null).put("tipo", "AREAS_SEPARADAS");
        var talhoes = f.inventario.at("/revisao/contexto/talhoes");
        if (talhaoSafra == null && !talhoes.isEmpty()) {
            var ids = doc.putArray("talhaoIds"); var areas = doc.putArray("areasTalhoes");
            for (var t : talhoes) { ids.add(t.path("id").asText()); areas.addObject().put("talhaoId", t.path("id").asText()).set("area", medida(talhoes.size() == 1 ? "2" : "1", "ha")); }
        }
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
        var etapa = doc.putArray("etapas").addObject().put("id", UUID.randomUUID().toString())
                .put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação").put("declaracao", "INFORMADO");
        etapa.putArray("entradas");
        if (talhaoSafra == null) {
            etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
            etapa.withArray("entradas").add(entrada);
        } else {
            etapa.putObject("fonte").put("modo", "DISTRIBUIDA").putArray("talhaoIds").add(talhaoSafra);
            etapa.putArray("recortes").addObject().put("talhaoId", talhaoSafra).put("declaracao", "INFORMADO")
                    .putArray("entradas").add(entrada);
        }
        ajustar.accept(doc);
        var path = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        var salvo = putResponse(path + "/documento", f.token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID(), "sessaoEdicao", UUID.randomUUID(), "documento", doc));
        assertThat(salvo.getStatusCode().value()).as(salvo.getBody()).isEqualTo(200);
        return body(salvo);
    }
    private JsonNode teores(String unidade, String valor) { return objectMapper.valueToTree(Map.of("unidade", unidade, "fonte", "Valores sintéticos declarados para teste", "valores", Map.of("cd", valor, "cu", valor, "pb", valor, "cr", valor, "hg", valor, "as", valor))); }
    private Fixture preparar() throws Exception {
        String email = "entrega65-" + UUID.randomUUID() + "@agricycle.local";
        tokenUsuario(email);
        banco.update("update usuarios set nome = ? where email = ?", "Equipe técnica AgriCycle (demonstração)", email);
        String token = entrar(email, "SenhaFinalP03!").path("token").asText();
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Entrega", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda Modelo (dados sintéticos)", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", "Entrega", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES", "talhaoIds", List.of(), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        return new Fixture(token, "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText(), inventario);
    }
    private Fixture prepararTerritorial(int quantidade) throws Exception {
        return prepararTerritorial(quantidade, "2026-01-01", "2026-12-31");
    }
    private Fixture prepararTerritorial(int quantidade, String inicio, String fim) throws Exception {
        var talhoes = new ArrayList<Map<String, String>>();
        for (int i = 0; i < quantidade; i++) talhoes.add(Map.of("nome", "Talhão " + i, "area", "2"));
        return prepararTerritorial(talhoes, inicio, fim, "Territorial");
    }
    private Fixture prepararTerritorial(List<Map<String, String>> talhoes, String inicio, String fim, String nome) throws Exception {
        var token = tokenUsuario("export-territorial-" + UUID.randomUUID() + "@agricycle.local",
                "TempP03!!", "SenhaFinalP03!", "Equipe de validação AgriCycle");
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Exportação territorial", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Fazenda Modelo (dados sintéticos)", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", talhoes, "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var inventario = postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token,
                Map.of("nome", nome, "dataInicial", inicio, "dataFinal", fim, "modoTerritorial", "COM_TALHOES", "talhaoIds", fazenda.path("talhoes").findValuesAsText("id"), "condicaoClimatica", "WARM", "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        return new Fixture(token, "/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText(), inventario);
    }
    @Test void homologaQueimaEDefensivosAtePdfEIcv() throws Exception {
        var f = prepararTerritorial(List.of(Map.of("nome", "Norte", "area", "2")),
                "2026-01-01", "2026-12-31", "Milho com defensivo e queima");
        String talhao = f.inventario.requiredAt("/revisao/contexto/talhoes/0/id").asText();
        var ciclo = concluir(f, talhao, "VERAO", doc -> IcvCalcQueimaDefensivos.preencher(doc, talhao));
        var leitor = objectMapper.reader().with(com.fasterxml.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        JsonNode previa = leitor.readTree(getResponse(f.path + "/previa", f.token).getBody());
        assertThat(previa.required("bloqueiosPublicacao")).isEmpty();
        finalizarRevisao(f);
        JsonNode oficial = leitor.readTree(getResponse(f.path + "/resultado-finalizado", f.token).getBody());
        var registro = postOk(exportPath(f), f.token, pedido(f));
        var pdf = download(f.token, registro, "PDF").getBody();
        var icv = download(f.token, registro, "ICV").getBody();
        assertThat(hash(pdf)).isEqualTo(registro.requiredAt("/arquivos/PDF/sha256").asText());
        assertThat(hash(icv)).isEqualTo(registro.requiredAt("/arquivos/ICV/sha256").asText());
        var arquivos = unzip(icv);
        JsonNode snapshot = leitor.readTree(arquivos.get("snapshot.json"));
        JsonNode manifesto = leitor.readTree(arquivos.get("manifest.json"));
        assertThat(hash(arquivos.get("snapshot.json"))).isEqualTo(manifesto.required("snapshotSha256").asText());
        assertThat(snapshot.requiredAt("/ciclos/0/id")).isEqualTo(ciclo.required("id"));
        IcvCalcInventario.mesmoConteudo("Contribuições", previa.required("contribuicoes"), oficial.requiredAt("/resultados/contribuicoes"));
        // A entrega mantém a citação do ensaio, sem o endereço usado na entrada histórica.
        String citacao = "DTU OLCA-Pest DefaultEmissions V1.0";
        String fonteAntiga = citacao + ", NoBufferRes!43";
        String contribuicoes = previa.required("contribuicoes").toString();
        assertThat(contribuicoes).contains(fonteAntiga);
        JsonNode esperado = leitor.readTree(contribuicoes.replace(fonteAntiga, citacao));
        IcvCalcInventario.mesmoConteudo("Contribuições", IcvCalcInventario.versoesParaEntrega(esperado), snapshot.required("contribuicoes"));
        try (var documento = Loader.loadPDF(pdf)) {
            assertThat(new PDFTextStripper().getText(documento)).doesNotContainPattern(REFERENCIAS_TECNICAS);
        }
        IcvCalcInventario.mesmoConteudo("Totais", previa.required("subtotalValidado"), snapshot.required("consolidado"));
        if (Boolean.getBoolean("icv.evidencias")) {
            var pasta = Files.createDirectories(Path.of("../.scratch/icv-integrado/queima-defensivos"));
            Files.write(pasta.resolve("relatorio.pdf"), pdf);
            Files.write(pasta.resolve("inventario.zip"), icv);
        }
        assertAll(() -> IcvCalcQueimaDefensivos.conferir(snapshot),
                () -> ConferenciaEntregasIcv.conferir(snapshot, manifesto, arquivos.get("fluxos.csv"), pdf));
    }

    private record Fixture(String token, String path, JsonNode inventario) { }
}
