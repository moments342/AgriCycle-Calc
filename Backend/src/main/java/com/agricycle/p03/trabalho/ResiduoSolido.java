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
    record CampoPendente(String campo, String mensagem) { }
    List<CampoPendente> camposPendentes(JsonNode contexto) {
        var pendentes = new java.util.ArrayList<CampoPendente>();
        if (natureza == null) pendentes.add(new CampoPendente("natureza", "Informe a natureza do resíduo."));
        if (destino.isBlank()) pendentes.add(new CampoPendente("destino", "Informe o tratamento ou destino do resíduo."));
        if (tipoResiduo.isBlank()) pendentes.add(new CampoPendente("tipoResiduo", "Informe o nome do resíduo."));
        JsonNode referencia = contexto.path("referenciaResiduos");
        // A primeira declaração adota explicitamente a referência; leituras não alteram o contexto antigo.
        if (!REFERENCIA.equals(versaoReferencia) || (!referencia.isMissingNode() && !versaoReferencia.equals(referencia.path("versao").asText())))
            pendentes.add(new CampoPendente("versaoReferencia", "A referência da declaração não corresponde à versão suportada nesta Revisão."));
        try {
            if (!quantidade.valor().matches("[0-9]+(?:\\.[0-9]+)?") || new BigDecimal(quantidade.valor()).signum() <= 0
                    || new BigDecimal(quantidade.valor()).scale() > quantidade.escala()) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            pendentes.add(new CampoPendente("quantidade.valor", "Informe quantidade de resíduo maior que zero, respeitando a precisão declarada."));
        }
        return List.copyOf(pendentes);
    }
    void pendencias(List<DocumentoAgricola.Pendencia> destinoPendencias, JsonNode contexto) {
        camposPendentes(contexto).forEach(p -> destinoPendencias.add(new DocumentoAgricola.Pendencia("residuosSolidos:" + id, p.mensagem())));
    }
    private static void texto(String texto, int limite) {
        if (texto == null || texto.length() > limite) throw new ApiException(HttpStatus.BAD_REQUEST, "Confira o texto da declaração de resíduo e reduza o campo que ultrapassar o limite indicado.");
    }
}
