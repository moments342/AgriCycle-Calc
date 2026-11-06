package com.agricycle.p03.trabalho;

import java.io.ByteArrayInputStream;
import org.verapdf.gf.foundry.VeraGreenfieldFoundryProvider;
import org.verapdf.pdfa.Foundries;
import org.verapdf.pdfa.flavours.PDFAFlavour;

/** Falha de validação reverte a criação inteira da Exportação. Versão fixada no POM. */
final class ValidacaoPdfA {
    static { VeraGreenfieldFoundryProvider.initialise(); }
    static synchronized void conferir(byte[] pdf) {
        try (var parser = Foundries.defaultInstance().createParser(new ByteArrayInputStream(pdf), PDFAFlavour.PDFA_2_B)) {
            var resultado = Foundries.defaultInstance().createValidator(PDFAFlavour.PDFA_2_B, false).validate(parser);
            if (!resultado.isCompliant()) throw new IllegalStateException("O PDF gerado não passou no veraPDF 1.30.3 / PDF/A-2b: " + resultado.getTestAssertions());
        } catch (Exception e) { throw new IllegalStateException("Não foi possível validar a conformidade PDF/A-2b", e); }
    }
}
