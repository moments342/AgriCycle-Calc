package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.RotulosCampos;

import com.agricycle.p03.emissoes.lucbrluc.EntradaLucBrlucRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

/** Entrada externa anual consolidada; não estima BRLUC nem distribui taxas entre Talhões. */
@Component
class AdaptadorLucBrlucCiclo {
    static final String VERSAO = "ciclo-luc-brluc-v2";
    private final ObjectMapper json;
    private final RequisitosCarbonoCiclo requisitos;
    AdaptadorLucBrlucCiclo(ObjectMapper json, RequisitosCarbonoCiclo requisitos) { this.json = json; this.requisitos = requisitos; }
    record Plano(ObjectNode adaptacao, EntradaLucBrlucRequest entrada, BigDecimal areaHa, BigDecimal producaoTon) { }
    Plano planejar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        requisitos.luc(documento, revisao).exigir();
        var contexto = documento.contextoCarbono();
        var luc = contexto == null ? null : contexto.lucBrluc();
        var decisao = DadosLucBrlucCiclo.taxa(luc == null ? null : luc.taxa());
        if (decisao.valor() == null) throw AdaptadorCarbonoComum.bloquear(decisao.motivo());
        BigDecimal taxa = decisao.valor();
        if (taxa.signum() > 0) {
            exigir(luc.periodoBrluc(), "o período de referência BRLUC");
            exigir(luc.produtoAgricola(), "o produto agrícola da referência BRLUC");
            exigir(luc.geografiaBrluc(), "a geografia da referência BRLUC");
        }
        BigDecimal area = AdaptadorCarbonoComum.positivo(documento.area(), "Área do Ciclo");
        // A produção total já foi conciliada pelo Documento; não é distribuída entre Talhões.
        BigDecimal toneladas = AdaptadorCarbonoComum.positivoToneladas(documento.producaoTotal());
        var entrada = new EntradaLucBrlucRequest(taxa, luc.fonteLuc(), luc.periodoBrluc(), luc.produtoAgricola(), luc.geografiaBrluc());
        var adaptacao = json.createObjectNode().put("motor", "LUC_BRLUC").put("versaoAdaptador", VERSAO)
                .put("escopo", "CONSOLIDADO").put("baseTemporal", "ANUAL")
                .put("areaHa", area).put("producaoTon", toneladas)
                .put("fonteArea", "DocumentoAgricola.area").put("fonteProducao", "DocumentoAgricola.producaoTotal")
                .put("fonteTaxa", "DocumentoAgricola.contextoCarbono.lucBrluc")
                .put("regraConversao", "BR - LCI!D801 = BR - Calc!D227 * 1000")
                .put("rateioTemporal", false);
        adaptacao.set("entrada", json.valueToTree(entrada));
        adaptacao.set("taxaOriginal", json.valueToTree(luc.taxa()));
        adaptacao.set("proveniencia", json.valueToTree(luc));
        adaptacao.putArray("origensAmbientais").addObject().put("tipo", "AMBIENTAL")
                .put("campo", "emissaoLucTco2HaAno").put("valor", taxa)
                .put("unidade", "tCO2/ha/ano").put("origem", "MANUAL").put("fonte", luc.fonteLuc());
        return new Plano(adaptacao, entrada, area, toneladas);
    }
    private static void exigir(String valor, String campo) {
        if (valor == null || valor.isBlank()) throw AdaptadorCarbonoComum.bloquear("Informe " + RotulosCampos.nome(campo) + " para uma taxa positiva.");
    }
}
