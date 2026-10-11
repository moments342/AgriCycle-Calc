package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.RotulosCampos;

import com.agricycle.p03.emissoes.carbonouptake.EntradaCarbonUptakeRequest;
import com.agricycle.p03.culturas.PerfilFcrCultura;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Adapta produção fresca do Ciclo para a captura de carbono da biomassa. */
@Component
class AdaptadorCarbonUptakeCiclo {
    static final String VERSAO = "ciclo-carbono-v1";
    static final String CODIGO_FLUXO = "CO2_REMOCAO_AR";
    private final ObjectMapper json;
    private final RequisitosCarbonoCiclo requisitos;

    AdaptadorCarbonUptakeCiclo(ObjectMapper json, RequisitosCarbonoCiclo requisitos) { this.json = json; this.requisitos = requisitos; }

    record RecortePreparado(UUID talhaoId, ObjectNode adaptacao, EntradaCarbonUptakeRequest entrada,
                            BigDecimal areaHa, BigDecimal producaoTon) { }
    record Plano(ObjectNode consolidado, EntradaCarbonUptakeRequest entrada, BigDecimal areaHa,
                 BigDecimal producaoTon, List<RecortePreparado> recortes) { }

    Plano planejar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        requisitos.captura(documento, revisao).exigir();
        DocumentoAgricola.ContextoAmbiental ambiente = documento.contextoAmbiental();
        if (ambiente == null || ambiente.baseProducao() == null || ambiente.baseProducao().isBlank())
            throw AdaptadorCarbonoComum.bloquear("Informe a base da produção e sua fonte antes de calcular Carbon Uptake.");
        String baseProducao = ambiente.baseProducao();
        if (!"MASSA_FRESCA".equals(baseProducao))
            throw AdaptadorCarbonoComum.bloquear("Carbon Uptake exige produção do Ciclo em massa fresca.");
        String fonteBase = AdaptadorCarbonoComum.origemContexto(ambiente, "baseProducao", "");
        if (fonteBase.isBlank())
            throw AdaptadorCarbonoComum.bloquear("Informe a fonte da base da produção antes de calcular Carbon Uptake.");

        BigDecimal fracaoSecaManual = AdaptadorCarbonoComum.fracao(ambiente == null ? null : ambiente.fracaoMateriaSecaManual(), "fracaoMateriaSecaManual");
        exigirFonteSePositiva(ambiente.fracaoMateriaSecaManual(), fracaoSecaManual,
                AdaptadorCarbonoComum.origemContexto(ambiente, "fracaoMateriaSecaManual", ""), "fracaoMateriaSecaManual");
        PerfilFcrCultura perfil;
        if (fracaoSecaManual != null && fracaoSecaManual.signum() > 0) {
            try { perfil = AdaptadorCarbonoComum.perfilCongelado(documento.culturaCodigo(), revisao); }
            catch (com.agricycle.p03.comum.ApiException ignorada) { perfil = null; }
        } else {
            perfil = AdaptadorCarbonoComum.perfilCongelado(documento.culturaCodigo(), revisao);
        }
        if ((fracaoSecaManual == null || fracaoSecaManual.signum() == 0) && perfil == null)
            throw AdaptadorCarbonoComum.bloquear("Esta cultura não possui uma referência de matéria seca disponível. Informe a fração de matéria seca e sua fonte.");
        DocumentoAgricola.ContextoCarbono contextoCarbono = documento.contextoCarbono();
        BigDecimal fracaoCarbono = contextoCarbono == null ? null
                : AdaptadorCarbonoComum.fracao(contextoCarbono.fracaoCarbonoMateriaSeca(), "fracaoCarbonoMateriaSeca");
        if (contextoCarbono != null && contextoCarbono.fracaoCarbonoMateriaSeca() != null)
            exigirFonteSePositiva(contextoCarbono.fracaoCarbonoMateriaSeca(), fracaoCarbono,
                    contextoCarbono.fonteFracaoCarbono(), "fracaoCarbonoMateriaSeca");
        EntradaCarbonUptakeRequest entrada = new EntradaCarbonUptakeRequest(perfil, null, fracaoSecaManual, fracaoCarbono);

        List<AdaptadorCarbonoComum.Escopo> escopos = AdaptadorCarbonoComum.escopos(documento);
        BigDecimal areaTotal = AdaptadorCarbonoComum.totalArea(escopos);
        BigDecimal producaoTotal = AdaptadorCarbonoComum.totalProducao(escopos);
        List<RecortePreparado> recortes = new ArrayList<>();
        for (var escopo : escopos) {
            if (escopo.producaoTon() == null) {
                var semColheita = json.createObjectNode().put("motor", "CARBON_UPTAKE").put("versaoAdaptador", VERSAO)
                        .put("escopo", "TALHAO").put("talhaoId", escopo.talhaoId().toString())
                        .put("areaHa", escopo.areaHa()).putNull("producaoTon").put("declaracaoProducao", "NAO_OCORREU");
                recortes.add(new RecortePreparado(escopo.talhaoId(), semColheita, null, escopo.areaHa(), null));
                continue;
            }
            EntradaCarbonUptakeRequest entradaEscopo = new EntradaCarbonUptakeRequest(perfil,
                    rendimentoFresco(escopo), fracaoSecaManual, fracaoCarbono);
            recortes.add(new RecortePreparado(escopo.talhaoId(), adaptacao(documento, revisao, escopo,
                    entradaEscopo, baseProducao, fonteBase, contextoCarbono, ambiente), entradaEscopo,
                    escopo.areaHa(), escopo.producaoTon()));
        }
        ObjectNode consolidado = consolidar(documento, revisao, recortes, areaTotal, producaoTotal,
                entrada, baseProducao, fonteBase, contextoCarbono, ambiente);
        EntradaCarbonUptakeRequest entradaConsolidada = new EntradaCarbonUptakeRequest(perfil,
                producaoTotal.multiply(new BigDecimal("1000")).divide(areaTotal, 36, RoundingMode.HALF_UP),
                fracaoSecaManual, fracaoCarbono);
        return new Plano(consolidado, entradaConsolidada, areaTotal, producaoTotal, List.copyOf(recortes));
    }

    private BigDecimal rendimentoFresco(AdaptadorCarbonoComum.Escopo escopo) {
        return escopo.producaoTon().multiply(new BigDecimal("1000"))
                .divide(escopo.areaHa(), 36, RoundingMode.HALF_UP);
    }

    private ObjectNode adaptacao(DocumentoAgricola documento, InventariosService.Revisao revisao,
                                 AdaptadorCarbonoComum.Escopo escopo, EntradaCarbonUptakeRequest entrada,
                                 String baseProducao, String fonteBase, DocumentoAgricola.ContextoCarbono contextoCarbono,
                                 DocumentoAgricola.ContextoAmbiental ambiente) {
        ObjectNode adaptacao = json.createObjectNode().put("motor", "CARBON_UPTAKE")
                .put("versaoAdaptador", VERSAO).put("escopo", escopo.talhaoId() == null ? "CONSOLIDADO" : "TALHAO")
                .put("talhaoId", escopo.talhaoId() == null ? null : escopo.talhaoId().toString())
                .put("areaHa", escopo.areaHa()).put("producaoTon", escopo.producaoTon())
                .put("produtividadeTonHa", AdaptadorCarbonoComum.produtividade(escopo))
                .put("baseProducao", baseProducao).put("fonteBaseProducao", fonteBase);
        adaptacao.set("entrada", json.valueToTree(entrada));
        ArrayNode origens = AdaptadorCarbonoComum.origens(json);
        if (ambiente != null && ambiente.fracaoMateriaSecaManual() != null) {
            AdaptadorCarbonoComum.origemAmbiental(json, origens, "fracaoMateriaSecaManual",
                    entrada.fracaoMateriaSecaManual(), "fracao",
                    AdaptadorCarbonoComum.origemContexto(ambiente, "fracaoMateriaSecaManual", "DocumentoAgricola.contextoAmbiental"));
        }
        if (entrada.culturaFcr() != null) {
            JsonNode perfil = culturaCongelada(revisao, documento.culturaCodigo());
            if (!perfil.has("parametrosFcr") || !perfil.path("parametrosFcr").hasNonNull("fracaoMateriaSeca"))
                throw AdaptadorCarbonoComum.bloquear("A referência de matéria seca salva para esta cultura está incompleta. Confira os catálogos da Revisão antes de calcular novamente.");
            BigDecimal seca = perfil.path("parametrosFcr").path("fracaoMateriaSeca").decimalValue();
            AdaptadorCarbonoComum.origemAmbiental(json, origens, "fracaoMateriaSecaFcr", seca, "fracao",
                    revisao.contexto().path("catalogos").path("culturas").path("fonte").asText("catalogo-culturas-congelado"));
            adaptacao.put("culturaCodigo", documento.culturaCodigo()).put("perfilFcr", entrada.culturaFcr().name());
        }
        if (contextoCarbono != null && contextoCarbono.fracaoCarbonoMateriaSeca() != null) {
            AdaptadorCarbonoComum.origemAmbiental(json, origens, "fracaoCarbonoMateriaSeca",
                    entrada.fracaoCarbonoMateriaSeca(), "fracao", contextoCarbono.fonteFracaoCarbono());
        }
        adaptacao.set("origensAmbientais", origens);
        return adaptacao;
    }

    private ObjectNode consolidar(DocumentoAgricola documento, InventariosService.Revisao revisao,
                                  List<RecortePreparado> recortes, BigDecimal area, BigDecimal producao,
                                  EntradaCarbonUptakeRequest entrada, String baseProducao, String fonteBase,
                                  DocumentoAgricola.ContextoCarbono contextoCarbono,
                                  DocumentoAgricola.ContextoAmbiental ambiente) {
        if (recortes.size() == 1 && recortes.get(0).talhaoId() == null) return recortes.get(0).adaptacao();
        AdaptadorCarbonoComum.Escopo agregado = new AdaptadorCarbonoComum.Escopo(null, area, producao);
        EntradaCarbonUptakeRequest entradaAgregada = new EntradaCarbonUptakeRequest(entrada.culturaFcr(),
                producao.multiply(new BigDecimal("1000")).divide(area, 36, RoundingMode.HALF_UP),
                entrada.fracaoMateriaSecaManual(), entrada.fracaoCarbonoMateriaSeca());
        ObjectNode resultado = adaptacao(documento, revisao, agregado, entradaAgregada, baseProducao, fonteBase, contextoCarbono, ambiente);
        resultado.put("escopo", "CICLO_AGREGADO").putNull("talhaoId").put("entradaDisponivelPorEscopo", true);
        ArrayNode origens = json.createArrayNode();
        for (var recorte : recortes) recorte.adaptacao().path("origensAmbientais").forEach(o -> origens.add(o.deepCopy()));
        resultado.set("origensAmbientais", origens);
        return resultado;
    }

    private JsonNode culturaCongelada(InventariosService.Revisao revisao, String codigo) {
        for (JsonNode cultura : revisao.contexto().path("catalogos").path("culturas").path("dados"))
            if (codigo.equals(cultura.path("codigo").asText())) return cultura;
        return json.createObjectNode();
    }

    private void exigirFonteSePositiva(DocumentoAgricola.Medida medida, BigDecimal valor, String fonte, String campo) {
        if (medida != null && valor != null && valor.signum() > 0 && (fonte == null || fonte.isBlank()))
            throw AdaptadorCarbonoComum.bloquear("Informe a fonte de " + RotulosCampos.nome(campo) + ".");
    }
}
