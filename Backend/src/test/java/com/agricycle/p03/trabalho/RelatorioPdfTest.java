package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.cos.COSStream;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class RelatorioPdfTest {
    @Test void exibeMunicipioDoContextoCongeladoEPreservaLocalizacaoLegada() throws Exception {
        var json = new ObjectMapper();
        var snapshot = json.createObjectNode().put("exportacaoId", "municipio").put("autorNome", "Assistente")
                .put("geradoEmUtc", "2026-12-01T12:00:00Z").put("escopo", "FAZENDA").put("selecaoNome", "Dourados");
        snapshot.putArray("modulos").add("IDENTIFICACAO");
        var fazenda = snapshot.putObject("revisao").put("numero", 1).putObject("contexto").putObject("fazenda").put("nome", "Exemplo");
        fazenda.putObject("regiao").put("nome", "SUDOESTE DE MATO GROSSO DO SUL");
        fazenda.putObject("municipio").put("nome", "Dourados").put("uf", "MS");
        try (var pdf = Loader.loadPDF(RelatorioPdf.gerar(json.writeValueAsBytes(snapshot), json))) {
            assertThat(new PDFTextStripper().getText(pdf)).contains("MUNICÍPIO", "Dourados / MS").doesNotContain("SUDOESTE DE MATO GROSSO DO SUL");
        }
        fazenda.remove("municipio");
        try (var pdf = Loader.loadPDF(RelatorioPdf.gerar(json.writeValueAsBytes(snapshot), json))) {
            assertThat(new PDFTextStripper().getText(pdf)).contains("REGIÃO (CADASTRO ANTERIOR)", "SUDOESTE DE MATO GROSSO DO SUL");
        }
    }

    @Test void referenciasDePlanilhaSaemDaApresentacaoSemAlterarSnapshotOuBibliografiaCientifica() throws Exception {
        var json = new ObjectMapper();
        var snapshot = json.createObjectNode().put("exportacaoId", "exemplo").put("autorNome", "Demonstração")
                .put("geradoEmUtc", "2026-11-06T04:00:00Z").put("escopo", "FAZENDA").put("selecaoNome", "Exemplo");
        snapshot.putArray("modulos").add("METODOLOGIA");
        snapshot.putObject("revisao").put("numero", 1).putObject("contexto").putObject("fazenda").put("nome", "Exemplo");
        snapshot.putObject("preparacaoEntrega").putObject("dados").putObject("metadados")
                .put("fonte", "Planilha BR - Calc!A1 do arquivo base.xlsx")
                .put("referencias", "IPCC (2019). Refinement to the 2006 Guidelines.");
        var origins = snapshot.putArray("motores").addObject().putObject("snapshotAtual").putObject("origens");
        origins.putObject("fator").put("fonte", "WFLDB - Calc!I15");
        origins.putObject("outro").put("fonte", "Input Data!$E$22");
        byte[] bytes = json.writeValueAsBytes(snapshot), original = bytes.clone();
        byte[] pdf = RelatorioPdf.gerar(bytes, json);
        ValidacaoPdfA.conferir(pdf);
        assertThat(bytes).isEqualTo(original);
        try (var document = Loader.loadPDF(pdf)) {
            assertThat(new PDFTextStripper().getText(document))
                    .contains("Referências e fontes", "IPCC (2019)")
                    .doesNotContain(PacoteIcv.sha256(original))
                    .doesNotContain("Planilha", "BR - Calc", "base.xlsx", "WFLDB - Calc", "Input Data", "$E$22");
        }
        assertThat(json.readTree(bytes)).isEqualTo(snapshot);
    }

    @Test void idsEHashFicamForaDoTextoVisivelQuePermaneceCopiavelSemLigaduras() throws Exception {
        var json = new ObjectMapper();
        String id = "ffffffff-ffff-4fff-8fff-ffffffffffff";
        var snapshot = json.createObjectNode().put("exportacaoId", id).put("autorNome", "Equipe Office")
                .put("geradoEmUtc", "2026-11-06T04:00:00Z").put("escopo", "FAZENDA").put("selecaoNome", "Fixture");
        snapshot.putArray("modulos").add("IDENTIFICACAO");
        var revisao = snapshot.putObject("revisao").put("id", id).put("numero", 1).put("nome", "Relatório sintético");
        revisao.putObject("contexto").putObject("fazenda").put("nome", "Fixture");
        var bytes = json.writeValueAsBytes(snapshot);
        var pdf = RelatorioPdf.gerar(bytes, json);
        ValidacaoPdfA.conferir(pdf);
        try (var documento = Loader.loadPDF(pdf)) {
            assertThat(new PDFTextStripper().getText(documento)).contains("Equipe Office", "Responsável pela emissão", "Revisão e formato")
                    .doesNotContain(id, PacoteIcv.sha256(bytes), "SHA-256");
            for (var pagina : documento.getPages()) for (var nome : pagina.getResources().getFontNames()) {
                var fonte = pagina.getResources().getFont(nome);
                var cmap = (COSStream) fonte.getCOSObject().getDictionaryObject(COSName.TO_UNICODE);
                try (var stream = cmap.createInputStream()) {
                    String mapa = new String(stream.readAllBytes(), StandardCharsets.US_ASCII).toUpperCase(Locale.ROOT);
                    assertThat(mapa).doesNotContain("<FB00>", "<FB01>", "<FB02>", "<FB03>", "<FB04>");
                }
            }
        }
    }
}
