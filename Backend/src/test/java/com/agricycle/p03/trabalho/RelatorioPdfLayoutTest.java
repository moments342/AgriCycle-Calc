package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class RelatorioPdfLayoutTest {
    private final ObjectMapper json = new ObjectMapper();
    private static final Map<String, String> VERSOES = Map.of(
            "AMONIA", "amonia-br-v1", "NITRATE_LEACHING", "nitrate-leaching-sqcb-no3-wfldb-br-v2-sem-pastejo",
            "NO2", "no2-wfldb-2019-br", "N2O_AR", "n2o-ar-ipcc-2019-adaptado-v4-sem-pastejo-solos-organicos",
            "CARBON_UPTAKE", "carbon-uptake-wfldb-2019", "CO2_FOSSIL", "co2-fossil-ipcc-2006", "LUC_BRLUC", "luc-brluc-v1",
            "FOSFORO_AGUA", "fosforo-agua-wfldb-br", "METAIS_PESADOS", "metais-pesados-salca-wfldb-br");

    @Test void apresentaResumoComBaseTemporalETabelaSemConfundirAnoComCiclo() throws Exception {
        var s = exemplo(); var original = json.writeValueAsBytes(s);
        var pdf = RelatorioPdf.gerar(original, json);
        ValidacaoPdfA.conferir(pdf);
        escrever("output/pdf/agricycle-relatorio-atualizado.pdf", pdf);
        try (var doc = Loader.loadPDF(pdf)) {
            var texto = new PDFTextStripper().getText(doc);
            assertThat(texto.replaceAll("\\s+", " ")).contains("Principais fluxos do inventário", "Como ler este relatório", "BASE ANUAL", "BASE CICLO",
                    "Total na base indicada", "Escopo e dados declarados", "1.2 Produção de referência por Ciclo", "1.3 Insumos declarados",
                    "Metodologia aplicada", "Referências e fontes", "Controle do documento")
                    .doesNotContain("Ciclos produtivos - saídas para a tecnosfera", "Ciclo / cultura", "Total do ciclo",
                            "Qualidade dos dados", "Pedigree", "BR-CALC", "BRC-ICV", "[U+");
            assertThat(texto.codePoints().anyMatch(c -> Character.getType(c) == Character.PRIVATE_USE)).isFalse();
            assertThat(json.writeValueAsBytes(s)).isEqualTo(original);
            assertThat(doc.getNumberOfPages()).isBetween(4, 6);
            conferirMargens(doc);
        }
    }

    @Test void conservaCulturasEBasesDistintasSemSomarAreasOuProducoesNoResumo() throws Exception {
        var s = exemplo();
        s.withObject("/revisao").put("nome", "Milho e soja - safra 2026");
        var segundo = s.path("ciclos").get(0).deepCopy();
        ((ObjectNode) segundo).put("id", "ciclo-soja").put("numero", 2);
        ((ObjectNode) segundo.path("documento")).put("nome", "Soja - safra 2026").put("culturaCodigo", "soybean");
        ((ObjectNode) segundo.at("/documento/area")).put("valor", "3");
        ((ObjectNode) segundo.at("/documento/producao")).put("valor", "5");
        s.withArray("ciclos").add(segundo);
        s.set("fluxosReferencia", ReferenciasProducao.gerar(List.of(s.path("ciclos").get(0), segundo), s.at("/revisao/contexto"), json));
        fluxo(s, "ciclo-soja", "AMONIA", "NH3", "CICLO", "0.0000000123", "AR", "NAO_ESPECIFICADO");
        var pdf = RelatorioPdf.gerar(json.writeValueAsBytes(s), json);
        ValidacaoPdfA.conferir(pdf);
        try (var doc = Loader.loadPDF(pdf)) {
            var texto = new PDFTextStripper().getText(doc);
            assertThat(texto).contains("Ciclo 1", "Ciclo 2", "Milho", "Soja", "Por Ciclo", "1,23 x 10^-8")
                    .doesNotContain("11 t", "5 ha", "Total do ciclo", "[U+");
            for (int i = 1; i <= doc.getNumberOfPages(); i++) {
                var leitor = new PDFTextStripper(); leitor.setStartPage(i); leitor.setEndPage(i);
                String pagina = leitor.getText(doc);
                if (pagina.contains("Como ler este relatório")) assertThat(pagina).containsAnyOf("RELATÓRIO TÉCNICO", "Escopo e dados declarados", "Inventário de fluxos");
                if (pagina.contains("A presença de um insumo")) assertThat(pagina).contains("Quantidade declarada");
            }
            conferirMargens(doc);
        }
        escrever("output/pdf/agricycle-relatorio-multiculturas.pdf", pdf);
    }

    @Test void identificaOCicloAntesDosDestaquesMesmoQuandoMudamDePagina() throws Exception {
        var s = exemplo();
        s.remove("demonstracao");
        var ciclos = s.withArray("ciclos");
        var originais = s.withArray("contribuicoes").deepCopy();
        for (int i = 2; i <= 4; i++) {
            var id = "milho-" + i;
            var copia = (ObjectNode) ciclos.get(0).deepCopy();
            copia.put("id", id).put("numero", i).withObject("/documento").put("nome", "Talhão " + i);
            ciclos.add(copia);
            for (var fluxo : originais) s.withArray("contribuicoes").add(((ObjectNode) fluxo.deepCopy()).put("cicloId", id));
        }
        s.set("fluxosReferencia", ReferenciasProducao.gerar(ciclos.valueStream().toList(), s.at("/revisao/contexto"), json));
        var pdf = RelatorioPdf.gerar(json.writeValueAsBytes(s), json);
        ValidacaoPdfA.conferir(pdf);
        try (var doc = Loader.loadPDF(pdf)) {
            int destaques = 0;
            for (int i = 1; i <= doc.getNumberOfPages(); i++) {
                var leitor = new PDFTextStripper();
                leitor.setStartPage(i);
                leitor.setEndPage(i);
                int identificado = 0;
                for (var linha : leitor.getText(doc).lines().toList()) {
                    if (linha.matches("Ciclo [1-4] [|] .*")) identificado = Integer.parseInt(linha.substring(6, 7));
                    if (!linha.startsWith("BASE ")) continue;
                    assertThat(identificado).as("Ciclo do destaque %d, página %d", destaques + 1, i).isEqualTo(1 + destaques / 6);
                    destaques++;
                }
            }
            assertThat(destaques).isEqualTo(24);
            conferirMargens(doc);
        }
    }

    @Test void identificaOTalhaoDeCadaDoseEOsInsumosDoCicloInteiro() throws Exception {
        var s = exemplo();
        s.withObject("/revisao").put("modoTerritorial", "COM_TALHOES");
        var talhoes = s.withObject("/revisao/contexto").putArray("talhoes");
        talhoes.addObject().put("id", "t1").put("nome", "Baixada");
        talhoes.addObject().put("id", "t2").put("nome", "Sede");
        var etapas = (ArrayNode) s.at("/ciclos/0/documento/etapas");
        var etapa = etapas.addObject().put("nome", "Cobertura").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "DISTRIBUIDA");
        etapa.putArray("entradas");
        var recortes = etapa.putArray("recortes");
        for (var talhao : talhoes) {
            var id = talhao.path("id").asText();
            recortes.addObject().put("talhaoId", id).put("declaracao", "INFORMADO").putArray("entradas")
                    .addObject().put("declaracao", "INFORMADO").put("produto", "Urea").putObject("quantidade")
                    .put("valor", "t1".equals(id) ? "60.123456" : "80").put("unidade", "kg/ha");
        }
        var pdf = RelatorioPdf.gerar(json.writeValueAsBytes(s), json);
        ValidacaoPdfA.conferir(pdf);
        try (var doc = Loader.loadPDF(pdf)) {
            assertThat(new PDFTextStripper().getText(doc).replaceAll("\\s+", " "))
                    .containsOnlyOnce("Ciclo inteiro Adubação Ureia 100,00 kg/ha")
                    .containsOnlyOnce("Baixada Cobertura Ureia 60,12 kg/ha")
                    .containsOnlyOnce("Sede Cobertura Ureia 80,00 kg/ha");
            conferirMargens(doc);
        }
        escrever("tmp/pdfs/relatorio-layout/insumos-por-talhao.pdf", pdf);
    }

    @Test void continuaTabelasENomesExtensosSemPerderTextoOuContexto() throws Exception {
        var s = exemplo();
        ((ObjectNode) s.at("/ciclos/0/documento")).put("nome", "Milho com identificação extensa " + "parcela de avaliação ".repeat(10) + "FIM_DO_CICLO");
        for (int i = 0; i < 38; i++) fluxo(s, "ciclo-milho", "METAIS_PESADOS", "Fluxo adicional " + i + " " + "descrição ".repeat(7),
                i % 2 == 0 ? "ANUAL" : "CICLO", "0.000000000123", "SOLO", "AGRICOLA");
        s.withObject("/preparacaoEntrega/dados/metadados").put("fronteiraSistema", "Descrição longa preservada. ".repeat(170) + "FIM_DA_DESCRICAO");
        var pdf = RelatorioPdf.gerar(json.writeValueAsBytes(s), json);
        ValidacaoPdfA.conferir(pdf);
        try (var doc = Loader.loadPDF(pdf)) {
            var texto = new PDFTextStripper().getText(doc);
            assertThat(texto).contains("FIM_DO_CICLO", "FIM_DA_DESCRICAO", "Fluxo adicional 37", "continuação", "Controle do documento", "< 1,00 x 10^-12");
            assertThat(doc.getNumberOfPages()).isGreaterThan(5);
            for (int i = 1; i <= doc.getNumberOfPages(); i++) {
                var leitor = new PDFTextStripper(); leitor.setStartPage(i); leitor.setEndPage(i);
                String pagina = leitor.getText(doc);
                if (pagina.contains("Insumos declarados - entradas da tecnosfera")) assertThat(pagina).contains("Quantidade declarada");
            }
            conferirMargens(doc);
        }
        escrever("tmp/pdfs/relatorio-layout/relatorio-extenso.pdf", pdf);
    }

    private ObjectNode exemplo() {
        var s = json.createObjectNode().put("autorNome", "Equipe AgriCycle - demonstração").put("geradoEmUtc", "2026-11-08T22:00:00Z")
                .put("escopo", "FAZENDA").put("selecaoNome", "Fazenda Modelo").put("demonstracao", true);
        s.putArray("modulos").add("IDENTIFICACAO").add("PRODUCAO").add("INSUMOS").add("RESULTADOS").add("METODOLOGIA").add("RASTREABILIDADE");
        var r = s.putObject("revisao").put("numero", 1).put("nome", "Milho da safra 2026").put("dataInicial", "2026-01-01")
                .put("dataFinal", "2026-12-31").put("modoTerritorial", "SEM_TALHOES");
        var contexto = r.putObject("contexto");
        contexto.putObject("fazenda").put("nome", "Fazenda Modelo").put("areaTotal", "10").put("areaProdutiva", "10")
                .putObject("regiao").put("nome", "Mato Grosso");
        var culturas = contexto.putObject("catalogos").putObject("culturas").putArray("dados");
        culturas.addObject().put("codigo", "maize").put("nome", "Maize");
        culturas.addObject().put("codigo", "soybean").put("nome", "Soybean");
        var c = s.putArray("ciclos").addObject().put("id", "ciclo-milho").put("numero", 1);
        var d = c.putObject("documento").put("nome", "Milho - safra 2026").put("culturaCodigo", "maize").put("dataInicial", "2026-01-01").put("dataFinal", "2026-12-31");
        d.putObject("area").put("valor", "2").put("unidade", "ha"); d.putObject("producao").put("valor", "6").put("unidade", "t");
        var etapa = d.putArray("etapas").addObject().put("nome", "Adubação");
        etapa.putArray("entradas").addObject().put("declaracao", "INFORMADO").put("produto", "Ureia")
                .putObject("quantidade").put("valor", "100").put("unidade", "kg/ha");
        s.set("fluxosReferencia", ReferenciasProducao.gerar(List.of(c), contexto, json));
        s.putObject("preparacaoEntrega").putObject("dados");
        s.putArray("contribuicoes"); s.putArray("motores");
        fluxo(s, "ciclo-milho", "CARBON_UPTAKE", "CO2", "CICLO", "9091.5", "AR", "NAO_ESPECIFICADO");
        fluxo(s, "ciclo-milho", "CO2_FOSSIL", "CO2", "CICLO", "146.666667", "AR", "NAO_ESPECIFICADO");
        fluxo(s, "ciclo-milho", "AMONIA", "NH3", "CICLO", "17.82", "AR", "NAO_ESPECIFICADO");
        fluxo(s, "ciclo-milho", "N2O_AR", "N2O", "ANUAL", "3.785", "AR", "NAO_ESPECIFICADO");
        fluxo(s, "ciclo-milho", "NO2", "NO2", "CICLO", "2.97", "AR", "NAO_ESPECIFICADO");
        fluxo(s, "ciclo-milho", "LUC_BRLUC", "CO2", "ANUAL", "0", "AR", "NAO_ESPECIFICADO");
        fluxo(s, "ciclo-milho", "NITRATE_LEACHING", "NO3", "ANUAL", "303.629812", "AGUA", "NAO_ESPECIFICADO");
        fluxo(s, "ciclo-milho", "FOSFORO_AGUA", "P", "ANUAL", "0.4092", "AGUA", "SUPERFICIAL");
        for (String substancia : List.of("As", "Cd", "Cr", "Cu", "Hg", "Pb")) {
            fluxo(s, "ciclo-milho", "METAIS_PESADOS", substancia, "ANUAL", "0.000324", "AGUA", "SUPERFICIAL");
            fluxo(s, "ciclo-milho", "METAIS_PESADOS", substancia, "ANUAL", "0.0002", "SOLO", "AGRICOLA");
        }
        s.set("bibliografia", ReferenciasBibliograficas.selecionar(s.path("motores"), json));
        return s;
    }

    private void fluxo(ObjectNode s, String cicloId, String motor, String substancia, String base, String quantidade, String compartimento, String sub) {
        s.withArray("contribuicoes").addObject().put("cicloId", cicloId).put("motor", motor).put("substancia", substancia)
                .put("direcao", "CARBON_UPTAKE".equals(motor) ? "REMOCAO_DO_AR" : "SAIDA").put("compartimento", compartimento)
                .put("subcompartimento", sub).put("baseTemporal", base).put("unidade", "kg")
                .put("quantidadeAbsoluta", new BigDecimal(quantidade));
        var flow = (ObjectNode) s.withArray("contribuicoes").get(s.withArray("contribuicoes").size() - 1);
        for (var c : s.path("ciclos")) if (cicloId.equals(c.path("id").asText())) {
            flow.put("areaAtividadeHa", new BigDecimal(c.at("/documento/area/valor").asText()));
            flow.put("producaoRealTon", new BigDecimal(c.at("/documento/producao/valor").asText()));
        }
        if (java.util.stream.StreamSupport.stream(s.path("motores").spliterator(), false).noneMatch(m -> motor.equals(m.path("motor").asText()) && cicloId.equals(m.path("cicloId").asText()))) {
            var m = s.withArray("motores").addObject().put("cicloId", cicloId).put("motor", motor).put("situacao", "ATUAL");
            var snapshot = m.putObject("snapshotAtual").put("versaoMotor", VERSOES.get(motor));
            if ("NITRATE_LEACHING".equals(motor)) snapshot.putObject("resultado").put("nitratoLciKgNo3HaAno", new BigDecimal("151.814906"))
                    .put("nitratoTotalTecnicoKgNo3HaAno", new BigDecimal("177"));
        }
    }

    private void escrever(String destino, byte[] bytes) throws IOException {
        var arquivo = Path.of("..").resolve(destino); Files.createDirectories(arquivo.getParent()); Files.write(arquivo, bytes);
    }

    private void conferirMargens(org.apache.pdfbox.pdmodel.PDDocument doc) throws IOException {
        List<String> fora = new ArrayList<>();
        var leitor = new PDFTextStripper() {
            @Override protected void processTextPosition(TextPosition p) {
                if (p.getXDirAdj() < 43 || p.getXDirAdj() + p.getWidthDirAdj() > 553 || p.getYDirAdj() < 16 || p.getYDirAdj() > 825)
                    fora.add(p.getUnicode() + " @ " + p.getXDirAdj() + "," + p.getYDirAdj());
                super.processTextPosition(p);
            }
        };
        leitor.getText(doc); assertThat(fora).isEmpty();
    }
}
