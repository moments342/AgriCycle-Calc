package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Declaração versionada no Documento, independente de motores. */
public record ResiduoSolido(UUID id, String tipoResiduo, String versaoReferencia,
        Natureza natureza, DocumentoAgricola.Medida quantidade, String destino, String observacao) {
    public ResiduoSolido {
        observacao = observacao == null ? "" : observacao;
    }
    public static final String REFERENCIA = "workbook-residuos-manual-v1";
    public enum Natureza { APLICADO_AO_SOLO, GERADO_PARA_DESTINO }

    void validarEstrutura() {
        texto(tipoResiduo, 240); texto(versaoReferencia, 160);
        texto(destino, 500); texto(observacao, 2000);
        if (quantidade == null || !"kg/ha".equals(quantidade.unidade()) || quantidade.valor() == null
                || quantidade.valor().length() > 80 || quantidade.escala() < 0 || quantidade.escala() > 12)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a quantidade de resíduo em kg/ha com precisão válida.");
    }
    void pendencias(List<DocumentoAgricola.Pendencia> destinoPendencias, JsonNode contexto) {
        String campo = "residuosSolidos:" + id;
        if (natureza == null) destinoPendencias.add(new DocumentoAgricola.Pendencia(campo, "Informe a natureza do resíduo."));
        if (destino.isBlank()) destinoPendencias.add(new DocumentoAgricola.Pendencia(campo, "Informe o tratamento ou destino do resíduo."));
        if (tipoResiduo.isBlank()) destinoPendencias.add(new DocumentoAgricola.Pendencia(campo, "Informe o nome do resíduo."));
        JsonNode referencia = contexto.path("referenciaResiduos");
        // Revisões anteriores não tinham catálogo de resíduos. A primeira declaração adota
        // explicitamente a referência no comando, sem modificar o contexto ou resultados antigos.
        if (!REFERENCIA.equals(versaoReferencia) || (!referencia.isMissingNode() && !versaoReferencia.equals(referencia.path("versao").asText())))
            destinoPendencias.add(new DocumentoAgricola.Pendencia(campo, "A referência da declaração não corresponde à versão suportada nesta Revisão."));
        try {
            if (!quantidade.valor().matches("[0-9]+(?:\\.[0-9]+)?") || new BigDecimal(quantidade.valor()).signum() <= 0
                    || new BigDecimal(quantidade.valor()).scale() > quantidade.escala()) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            destinoPendencias.add(new DocumentoAgricola.Pendencia(campo, "Informe quantidade de resíduo maior que zero, respeitando a precisão declarada."));
        }
    }
    private static void texto(String texto, int limite) {
        if (texto == null || texto.length() > limite) throw new ApiException(HttpStatus.BAD_REQUEST, "Confira o texto da declaração de resíduo e reduza o campo que ultrapassar o limite indicado.");
    }
}
