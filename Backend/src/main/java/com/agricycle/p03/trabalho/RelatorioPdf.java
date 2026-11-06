package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.*;
import java.awt.color.*;
import java.io.*;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.graphics.color.PDOutputIntent;
import org.apache.xmpbox.XMPMetadata;
import org.apache.xmpbox.xml.XmpSerializer;
import org.apache.fontbox.ttf.TTFParser;
import org.apache.fontbox.ttf.TrueTypeFont;
import org.apache.pdfbox.io.RandomAccessReadBuffer;

/** Perfil PDF/A, metadados e fontes locais; apresentação delegada ao layout humano. */
final class RelatorioPdf implements AutoCloseable {
    private final PDDocument pdf = new PDDocument();
    private final PDType0Font regular;
    private final PDType0Font negrito;
    private final TrueTypeFont fonteRegular;
    private final TrueTypeFont fonteNegrito;

    private RelatorioPdf() throws IOException {
        fonteRegular = carregarFonte("NotoSans-Regular.ttf");
        fonteNegrito = carregarFonte("NotoSans-Bold.ttf");
        regular = PDType0Font.load(pdf, fonteRegular, true);
        negrito = PDType0Font.load(pdf, fonteNegrito, true);
        pdf.setVersion(1.7f); pdf.getDocumentCatalog().setLanguage("pt-BR");
        var intent = new PDOutputIntent(pdf, new ByteArrayInputStream(ICC_Profile.getInstance(ColorSpace.CS_sRGB).getData()));
        intent.setInfo("sRGB IEC61966-2.1"); intent.setOutputConditionIdentifier("sRGB IEC61966-2.1"); intent.setRegistryName("http://www.color.org");
        pdf.getDocumentCatalog().addOutputIntent(intent);
    }
    static byte[] gerar(byte[] snapshotBytes, ObjectMapper json) {
        try (var r = new RelatorioPdf()) {
            var snapshot = json.copy().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).readTree(snapshotBytes);
            r.metadata(snapshot);
            new ApresentacaoRelatorioPdf(r.pdf, r.regular, r.negrito).render(snapshot);
            var output = new ByteArrayOutputStream(); r.pdf.save(output); return output.toByteArray();
        } catch (Exception e) { throw new IllegalStateException("Não foi possível gerar o relatório PDF", e); }
    }
    private void metadata(JsonNode snapshot) throws Exception {
        var metadata = XMPMetadata.createXMPMetadata();
        var id = metadata.createAndAddPDFAIdentificationSchema(); id.setPart(2); id.setConformance("B");
        var dc = metadata.createAndAddDublinCoreSchema(); dc.setTitle("Inventário de ciclo de vida - AgriCycle"); dc.addCreator(snapshot.path("autorNome").asText()); dc.addLanguage("pt-BR");
        metadata.createAndAddAdobePDFSchema().setProducer("AgriCycle / Apache PDFBox 3.0.8");
        var basic = metadata.createAndAddXMPBasicSchema(); basic.setCreatorTool("AgriCycle");
        var data = GregorianCalendar.from(java.time.ZonedDateTime.parse(snapshot.path("geradoEmUtc").asText()));
        basic.setCreateDate(data); basic.setModifyDate(data);
        var stream = new ByteArrayOutputStream(); new XmpSerializer().serialize(metadata, stream, true);
        var pdMetadata = new PDMetadata(pdf); pdMetadata.importXMPMetadata(stream.toByteArray()); pdf.getDocumentCatalog().setMetadata(pdMetadata);
        var info = pdf.getDocumentInformation(); info.setTitle("Inventário de ciclo de vida - AgriCycle"); info.setAuthor(snapshot.path("autorNome").asText());
        info.setProducer("AgriCycle / Apache PDFBox 3.0.8"); info.setCreator("AgriCycle"); info.setCreationDate(data); info.setModificationDate(data);
    }
    private static InputStream recurso(String nome) { return Objects.requireNonNull(RelatorioPdf.class.getResourceAsStream("/exportacao/" + nome)); }
    private static TrueTypeFont carregarFonte(String nome) throws IOException {
        try (var stream = recurso(nome)) {
            var fonte = new TTFParser().parse(new RandomAccessReadBuffer(stream));
            // O texto deve continuar copiável com caracteres literais, sem ligaduras.
            fonte.setEnableGsub(false);
            return fonte;
        }
    }
    @Override public void close() throws IOException {
        try { pdf.close(); }
        finally { try { fonteRegular.close(); } finally { fonteNegrito.close(); } }
    }
}
