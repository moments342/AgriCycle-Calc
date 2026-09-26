package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.MensagemCalculo;

import com.agricycle.p03.comum.RotulosCampos;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.culturas.PerfilFcrCultura;
import com.agricycle.p03.emissoes.amonia.GrupoAnimal;
import com.agricycle.p03.emissoes.amonia.GrupoFertilizante;
import com.agricycle.p03.emissoes.amonia.TipoManure;
import com.agricycle.p03.emissoes.n2oar.EntradaN2OArRequest;
import com.agricycle.p03.emissoes.n2oar.TipoResiduoCombustaoN2OAr;
import com.agricycle.p03.emissoes.n2oar.TipoSoloOrganicoN2OAr;
import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.nitrateleaching.EntradaNitrateLeachingRequest;
import com.agricycle.p03.emissoes.nitrateleaching.TipoResiduoCombustaoNitrateLeaching;
import com.agricycle.p03.fertilizantes.CatalogoComposicaoFertilizantes;
import com.agricycle.p03.fertilizantes.ComposicaoFertilizante;
import com.agricycle.p03.emissoes.amonia.UnidadeAplicacao;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Normaliza as contribuições canônicas de nitrogênio de um Ciclo.
 *
 * <p>O adaptador não chama o motor de Amônia. Isso é deliberado: o cálculo de
 * Nitrate Leaching só depende da aplicação, da Revisão e do contexto agrícola;
 * uma falha de clima ou pH usada por Amônia não pode apagar esse cálculo. A
 * tentativa de Amônia é consumida somente por {@link #prepararN2O}.</p>
 */
@Component
class AdaptadorNitrogenioCiclo {
    static final String VERSAO = "ciclo-nitrogenio-v2";
    static final String VERSAO_MAPEAMENTO = "ciclo-nitrogenio-canonico-v1";
    private static final BigDecimal CEM = new BigDecimal("100");
    private static final BigDecimal MIL = new BigDecimal("1000");
    private static final BigDecimal N_PADRAO_VINHACA = new BigDecimal("0.38");
    private static final String BASE_MASSA_FRESCA = "MASSA_FRESCA";

    private final ObjectMapper json;

    AdaptadorNitrogenioCiclo(ObjectMapper json) {
        this.json = json;
    }

    /** Um escopo nulo representa o Ciclo consolidado; UUID representa um Talhão. */
    record Escopo(UUID talhaoId, BigDecimal areaHa, BigDecimal producaoTon,
                  List<Aplicacao> aplicacoes, JsonNode soloTalhao, String erro) {
    }

    record Plano(DocumentoAgricola documento, InventariosService.Revisao revisao,
                 List<Escopo> escopos, String versaoAdaptador, String erro) {
    }

    /** Aplicação compartilhável: N total vem da composição, nunca do TAN da Amônia. */
    record Aplicacao(UUID entradaId, UUID etapaId, String produto, DocumentoAgricola.TipoEntrada tipoEntrada,
                     BigDecimal quantidadeOriginal, String unidadeOriginal, BigDecimal doseKgHa,
                     BigDecimal volumeM3Ha, BigDecimal percentualN, BigDecimal nitrogenioTotalKgNHa,
                     String fonteN, GrupoAnimal grupoAnimal, TipoManure tipoManure,
                     String fonteComposicao, String mapeamento) {
    }

    record PreparacaoNitrate(EntradaNitrateLeachingRequest entrada, ObjectNode adaptacao,
                             ArrayNode origens, ArrayNode dependencias) {
    }

    record PreparacaoN2O(EntradaN2OArRequest entrada, ObjectNode adaptacao,
                         ArrayNode origens, ArrayNode dependencias) {
    }

    private record Campo(BigDecimal valor, String unidade, String fonte) {
    }

    private record Totais(BigDecimal mineralKgNHa, BigDecimal vinacaKgNHa,
                          BigDecimal manureKgNHa, BigDecimal organicoKgNHa,
                          Map<String, BigDecimal> manurePorCampo) {
    }

    private static final class EscopoBuilder {
        private final UUID talhaoId;
        private BigDecimal areaHa;
        private BigDecimal producaoTon;
        private JsonNode soloTalhao;
        private final List<Aplicacao> aplicacoes = new ArrayList<>();
        private String erro;

        private EscopoBuilder(UUID talhaoId, BigDecimal areaHa, BigDecimal producaoTon, JsonNode soloTalhao) {
            this.talhaoId = talhaoId;
            this.areaHa = areaHa;
            this.producaoTon = producaoTon;
            this.soloTalhao = soloTalhao;
        }

        private void atualizar(BigDecimal area, BigDecimal producao, JsonNode solo) {
            if (area != null && areaHa != null && area.compareTo(areaHa) != 0)
                erro("O mesmo Talhão recebeu áreas diferentes entre etapas.");
            if (areaHa == null) areaHa = area;
            if (producaoTon == null) producaoTon = producao;
            if (producao != null && producaoTon != null && producao.compareTo(producaoTon) != 0)
                erro("O mesmo Talhão recebeu produções diferentes entre etapas.");
            if ((soloTalhao == null || soloTalhao.isNull() || soloTalhao.isMissingNode()) && solo != null)
                soloTalhao = solo;
        }

        private void adicionar(Aplicacao aplicacao) {
            if (aplicacao != null) aplicacoes.add(aplicacao);
        }

        private void erro(String mensagem) {
            if (erro == null) erro = mensagem;
        }

        private Escopo concluir() {
            return new Escopo(talhaoId, areaHa, producaoTon, List.copyOf(aplicacoes), soloTalhao, erro);
        }
    }

    /**
     * Prepara todos os escopos agrícolas. As etapas são agrupadas por Talhão
     * para que Norg e FCR sejam contabilizados uma única vez por escopo.
     */
    Plano planejar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        if (documento == null || revisao == null)
            throw bloquear("Não foi possível localizar os dados do Ciclo e da Revisão para calcular nitrogênio. Reabra o Ciclo e confira os dados.");
        List<DocumentoAgricola.Pendencia> pendencias = documento.pendencias(revisao);
        if (!pendencias.isEmpty()) throw bloquear(pendencias.get(0).mensagem());

        Map<UUID, EscopoBuilder> builders = new LinkedHashMap<>();
        // A produção distribuída não muda o escopo das aplicações. Uma etapa
        // consolidada continua consolidada mesmo quando seu total de produção
        // foi informado por parcelas territoriais.
        boolean temAplicacaoDistribuida = documento.etapas().stream()
                .filter(e -> e.declaracao() == DocumentoAgricola.Declaracao.INFORMADO
                        && e.fonte().modo() == DocumentoAgricola.ModoFonte.DISTRIBUIDA)
                .flatMap(e -> e.recortes() == null
                        ? java.util.stream.Stream.<DocumentoAgricola.RecorteEtapa>empty()
                        : e.recortes().stream())
                .anyMatch(r -> r.declaracao() == DocumentoAgricola.Declaracao.INFORMADO && temAplicacao(r.entradas()));
        boolean queimaDistribuida = documento.queima() != null
                && documento.queima().modo() == DocumentoAgricola.ModoFonte.DISTRIBUIDA;
        boolean distribuida = temAplicacaoDistribuida || queimaDistribuida;

        if (distribuida) {
            Map<UUID, BigDecimal> areas = new LinkedHashMap<>();
            if (documento.areasTalhoes() != null)
                documento.areasTalhoes().forEach(a -> areas.put(a.talhaoId(), medidaDecimal(a.area(), "Área do Talhão")));
            Map<UUID, BigDecimal> producoes = producoesPorTalhao(documento);
            Map<UUID, JsonNode> solos = solosPorTalhao(revisao);
            for (UUID id : documento.talhaoIds())
                builder(builders, id, areas.get(id), producoes.get(id), solos.get(id));
        } else {
            builder(builders, null, medidaDecimal(documento.area(), "Área"), toneladas(documento.producaoTotal()), null);
        }

        CatalogoComposicaoFertilizantes catalogo = catalogoDaRevisao(revisao);
        for (DocumentoAgricola.Etapa etapa : documento.etapas()) {
            if (etapa.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
            if (etapa.fonte().modo() == DocumentoAgricola.ModoFonte.CONSOLIDADA) {
                if (!temAplicacao(etapa.entradas())) continue;
                EscopoBuilder alvo = builder(builders, null, medidaDecimal(documento.area(), "Área"),
                        toneladas(documento.producaoTotal()), null);
                adicionarEntradas(alvo, etapa.id(), etapa.entradas(), catalogo);
                continue;
            }
            if (!distribuida) continue;
            for (RecortesCiclo.Recorte recorte : RecortesCiclo.daEtapa(documento, etapa, revisao)) {
                EscopoBuilder alvo = builder(builders, recorte.talhaoId(), recorte.areaHa(), recorte.producaoTon(), recorte.soloTalhao());
                if (recorte.declaracao() == DocumentoAgricola.Declaracao.INFORMADO)
                    adicionarEntradas(alvo, etapa.id(), recorte.entradas(), catalogo);
            }
        }
        if (builders.isEmpty()) throw bloquear("Não há área com dados suficientes para calcular nitrogênio. Confira a área do Ciclo e a distribuição por Talhão.");
        List<Escopo> escopos = builders.values().stream().map(EscopoBuilder::concluir).toList();
        boolean temAplicacaoConsolidada = documento.etapas().stream()
                .filter(e -> e.declaracao() == DocumentoAgricola.Declaracao.INFORMADO
                        && e.fonte().modo() == DocumentoAgricola.ModoFonte.CONSOLIDADA)
                .anyMatch(e -> temAplicacao(e.entradas()));
        String erro = temAplicacaoConsolidada && distribuida
                ? queimaDistribuida
                    ? "Nitrate Leaching exige aplicações por Talhão quando a queima é distribuída; não é permitido somar escopos incompatíveis nem ratear aplicações consolidadas."
                    : "Nitrate Leaching exige aplicações todas consolidadas ou todas distribuídas; não é permitido somar escopos incompatíveis."
                : null;
        return new Plano(documento, revisao, escopos, VERSAO, erro);
    }

    PreparacaoNitrate prepararNitrate(Plano plano, Escopo escopo) {
        if (plano == null) throw bloquear("Ainda faltam dados para preparar os cálculos de nitrogênio. Confira as pendências do Ciclo.");
        if (plano.erro() != null) throw bloquear(plano.erro());
        exigirEscopo(escopo);
        JsonNode ambiente = ambiente(plano.documento());
        JsonNode revisao = plano.revisao().contexto();
        Map<String, String> origensAmbientais = origensAmbientais(ambiente, revisao);
        QueimaAgricola.Ocorrencia queima = ocorrenciaQueima(plano.documento(), escopo);
        if (queima != null) adicionarOrigemQueima(origensAmbientais, queima);
        String baseProducao = texto(ambiente, "baseProducao", texto(revisao, "baseProducao", null));
        if (!BASE_MASSA_FRESCA.equals(baseProducao))
            throw bloquear("Para calcular a lixiviação de nitrato, confirme que a produção está em massa fresca. O sistema não escolhe essa base automaticamente.");
        exigirFonte(origensAmbientais, "baseProducao", "Informe a fonte que confirma a produção em massa fresca.");
        if (escopo.areaHa() == null || escopo.areaHa().signum() <= 0)
            throw bloquear("Nitrate Leaching exige área positiva no escopo.");
        if (escopo.producaoTon() == null || escopo.producaoTon().signum() <= 0)
            throw bloquear("Nitrate Leaching exige produção real positiva no escopo para derivar FCR.");

        Campo irrigacao = obrigatorioMedida(ambiente.path("irrigacaoMmAno"), "irrigacaoMmAno", Set.of("mm/ano"), origensAmbientais);
        Campo precipitacao = campoComRegional(revisao, "precipitacao", "precipitacaoMmAno", "precipitationFactor", "mm/ano", origensAmbientais);
        Campo argila = campoSoloComRegional(escopo, revisao, ambiente, "teorArgilaPercentual", "clayContent", "%", origensAmbientais);
        Campo corg = campoSoloComRegional(escopo, revisao, ambiente, "carbonoOrganicoSolo", "corg", "t C/ha", origensAmbientais);
        Campo raiz = obrigatorioMedida(ambiente.path("profundidadeRaizM"), "profundidadeRaizM", Set.of("m", "cm"), origensAmbientais);
        Campo absorvido = obrigatorioMedida(ambiente.path("nitrogenioAbsorvidoCulturaKgNHa"),
                "nitrogenioAbsorvidoCulturaKgNHa", Set.of("kg N/ha"), origensAmbientais);
        BigDecimal profundidadeM = "cm".equals(raiz.unidade()) ? raiz.valor().movePointLeft(2) : raiz.valor();

        Totais totais = totais(escopo.aplicacoes());
        PerfilFcrCultura perfil = perfilCongelado(plano.documento().culturaCodigo(), plano.revisao());
        Campo fracaoSeca = opcionalMedida(ambiente.path("fracaoMateriaSecaManual"), "fracaoMateriaSecaManual", Set.of("fracao", "%"), origensAmbientais);
        Campo removida = obrigatorioMedida(ambiente.path("fracaoResiduosRemovida"), "fracaoResiduosRemovida", Set.of("fracao", "%"), origensAmbientais);
        Campo areaQueimada = campoAreaQueimada(ambiente, queima, origensAmbientais);
        Campo renovadaInformada = opcionalMedida(ambiente.path("fracaoAreaRenovadaAnualmente"), "fracaoAreaRenovadaAnualmente", Set.of("fracao", "%"), origensAmbientais);
        Campo renovada = renovadaInformada == null
                ? new Campo(BigDecimal.ONE, "fracao", "PADRAO_MODELO:N2O_AR_E133=1")
                : renovadaInformada;
        Campo perdaC = obrigatorioMedida(ambiente.path("perdaCarbonoSoloTC"), "perdaCarbonoSoloTC", Set.of("t C", "t C/ha", "kg C", "kg C/ha"), origensAmbientais);
        exigirExtensivoDistribuido(perdaC, escopo, "perdaCarbonoSoloTC");
        Campo cn = opcionalMedida(ambiente.path("relacaoCnMateriaOrganicaSolo"), "relacaoCnMateriaOrganicaSolo", Set.of("C/N", "razao"), origensAmbientais);
        BigDecimal perdaCHa = perdaCarbonoPorHa(perdaC, escopo.areaHa());
        if (perdaCHa != null && perdaCHa.signum() > 0 && (cn == null || cn.valor().signum() <= 0))
            throw bloquear("Você informou perda de carbono do solo. Informe também a relação C/N da matéria orgânica do solo para calcular a lixiviação de nitrato.");

        BigDecimal fracaoArea = fracao(renovada);
        TipoResiduoCombustaoNitrateLeaching tipoQueimado = tipoQueimadoNitrate(queima == null
                ? texto(ambiente, "tipoResiduoQueimado", null) : queima.tipoResiduo() == null ? null : queima.tipoResiduo().name());
        BigDecimal queimada = areaQueimada == null ? null : areaQueimada.valor();
        if (queima != null && escopo.talhaoId() != null
                && plano.documento().queima().modo() == DocumentoAgricola.ModoFonte.CONSOLIDADA
                && queimada != null && queimada.signum() > 0)
            throw bloquear("Queima consolidada positiva não pode ser replicada em escopos de Talhão; distribua a ocorrência por recorte.");
        if (queima == null && escopo.talhaoId() != null && queimada != null && queimada.signum() > 0)
            throw bloquear("A área de queima precisa estar distribuída por Talhão antes de calcular Nitrate Leaching.");
        if (queimada != null && queimada.compareTo(escopo.areaHa()) > 0)
            throw bloquear("A área queimada não pode superar a área produtiva considerada no cálculo. Confira a área do Ciclo ou do Talhão.");
        if (queimada != null && queimada.signum() > 0 && tipoQueimado == null)
            throw bloquear("Você informou uma área queimada. Selecione também o tipo de resíduo queimado.");

        BigDecimal rendimentoFrescoKgHa = escopo.producaoTon().divide(escopo.areaHa(), 12, RoundingMode.HALF_UP).multiply(MIL);
        // FPRP é a soma das parcelas CPP e SO. O agregado antigo não é lido,
        // pois pedir CPP+SO e novamente N total seria uma dupla digitação.
        Campo pastejoCpp = obrigatorioMedida(ambiente.path("nitrogenioPastejoCppKgN"), "nitrogenioPastejoCppKgN",
                Set.of("kg N/ha", "kg N"), origensAmbientais);
        Campo pastejoSo = obrigatorioMedida(ambiente.path("nitrogenioPastejoSoKgN"), "nitrogenioPastejoSoKgN",
                Set.of("kg N/ha", "kg N"), origensAmbientais);
        exigirExtensivoDistribuido(pastejoCpp, escopo, "nitrogenioPastejoCppKgN");
        exigirExtensivoDistribuido(pastejoSo, escopo, "nitrogenioPastejoSoKgN");
        BigDecimal pastejoTotal = total(pastejoCpp, escopo.areaHa()).add(total(pastejoSo, escopo.areaHa()));
        BigDecimal pastejoKgNHa = pastejoTotal.divide(escopo.areaHa(), 12, RoundingMode.HALF_UP);
        Campo pastejo = new Campo(pastejoKgNHa, "kg N/ha", "DERIVADO_CPP_SO");
        EntradaNitrateLeachingRequest entrada = new EntradaNitrateLeachingRequest(
                irrigacao.valor(), precipitacao.valor(), argila.valor(), profundidadeM, corg.valor(), absorvido.valor(),
                null, totais.mineralKgNHa(), totais.manurePorCampo().get("cattleLiquidManureKgNHa"),
                totais.manurePorCampo().get("cattleSlurryKgNHa"), totais.manurePorCampo().get("cattleStapleManureKgNHa"),
                totais.manurePorCampo().get("cattleLooseHousingManureKgNHa"), totalsOrNull(totais.manurePorCampo(), "layingHenLitterKgNHa"),
                totais.manurePorCampo().get("broilerLitterKgNHa"), totais.manurePorCampo().get("layingHenManureKgNHa"),
                totais.manurePorCampo().get("pigLiquidManureKgNHa"), totais.manurePorCampo().get("pigSolidManureKgNHa"),
                totais.manurePorCampo().get("pulletLitterKgNHa"), totais.manurePorCampo().get("filterCakeKgNHa"),
                totais.vinacaKgNHa(), pastejoKgNHa, null, perfil, rendimentoFrescoKgHa,
                fracao(fracaoSeca), fracao(removida), queimada, escopo.areaHa(), tipoQueimado, fracaoArea,
                perdaCHa, cn == null ? null : cn.valor(), unidadeRegional(revisao)
        );

        ArrayNode origens = json.createArrayNode();
        escopo.aplicacoes().forEach(a -> origens.add(origemAplicacao(a)));
        if (queima != null) origens.add(origemQueima(queima, escopo.talhaoId()));
        ArrayNode origensAmbientaisJson = json.createArrayNode();
        adicionarOrigemAmbiental(origensAmbientaisJson, "irrigacaoMmAno", irrigacao);
        adicionarOrigemAmbiental(origensAmbientaisJson, "precipitacaoMmAno", precipitacao);
        adicionarOrigemAmbiental(origensAmbientaisJson, "teorArgilaPercentual", argila);
        adicionarOrigemAmbiental(origensAmbientaisJson, "carbonoOrganicoSolo", corg);
        adicionarOrigemAmbiental(origensAmbientaisJson, "profundidadeRaizM", raiz);
        adicionarOrigemAmbiental(origensAmbientaisJson, "nitrogenioAbsorvidoCulturaKgNHa", absorvido);
        adicionarOrigemAmbiental(origensAmbientaisJson, "nitrogenioPastejoKgNHa", pastejo);
        adicionarOrigemAmbiental(origensAmbientaisJson, "nitrogenioPastejoCppKgN", pastejoCpp);
        adicionarOrigemAmbiental(origensAmbientaisJson, "nitrogenioPastejoSoKgN", pastejoSo);
        adicionarOrigemAmbiental(origensAmbientaisJson, "fracaoMateriaSecaManual", fracaoSeca);
        adicionarOrigemAmbiental(origensAmbientaisJson, "fracaoResiduosRemovida", removida);
        adicionarOrigemAmbiental(origensAmbientaisJson, "areaQueimadaHa", areaQueimada);
        adicionarOrigemAmbiental(origensAmbientaisJson, "fracaoAreaRenovadaAnualmente", renovada);
        adicionarOrigemAmbiental(origensAmbientaisJson, "perdaCarbonoSoloTC", perdaC);
        if (cn != null) adicionarOrigemAmbiental(origensAmbientaisJson, "relacaoCnMateriaOrganicaSolo", cn);
        if (fracaoSeca == null) {
            adicionarOrigemAmbiental(origensAmbientaisJson, "fracaoMateriaSecaFcr",
                    new Campo(perfil.getFracaoMateriaSeca(), "fracao",
                            "CATALOGO_CULTURAS_DA_REVISAO:" + perfil.getCodigoCultura()));
        }
        ObjectNode adaptacao = json.createObjectNode().put("versaoAdaptador", VERSAO)
                .put("versaoMapeamento", VERSAO_MAPEAMENTO).put("motor", "NITRATE_LEACHING")
                .put("escopo", escopo.talhaoId() == null ? "CONSOLIDADO" : "TALHAO")
                .put("talhaoId", escopo.talhaoId() == null ? null : escopo.talhaoId().toString())
                .put("areaHa", escopo.areaHa()).put("producaoTon", escopo.producaoTon())
                .put("produtividadeTonHa", escopo.producaoTon().divide(escopo.areaHa(), 12, RoundingMode.HALF_UP))
                .put("baseTemporal", "ANUAL").put("baseProducao", baseProducao)
                .put("fonteBaseProducao", origensAmbientais.get("baseProducao"));
        adaptacao.set("entrada", json.valueToTree(entrada));
        adaptacao.set("origensAplicacoes", origens);
        adaptacao.set("origensAmbientais", origensAmbientaisJson);
        if (queima != null) adaptacao.set("queima", json.valueToTree(queima));
        adaptacao.set("unidades", unidadesNitrate());
        ArrayNode dependencias = json.createArrayNode();
        adaptacao.set("dependencias", dependencias);
        return new PreparacaoNitrate(entrada, adaptacao, origens, dependencias);
    }

    PreparacaoN2O prepararN2O(Plano plano, Escopo escopo, com.agricycle.p03.emissoes.nitrateleaching.NitrateLeachingResultado nitrate,
                              AmoniaResultado amonia, UUID snapshotNitrate, UUID snapshotAmonia) {
        exigirEscopo(escopo);
        if (nitrate == null) throw bloquear("N2O Ar depende de um resultado válido de Nitrate Leaching.");
        if (amonia == null || amonia.componentes() == null)
            throw bloquear("N2O Ar depende de um resultado válido de Amônia no mesmo escopo.");
        Totais totais = totais(escopo.aplicacoes());
        BigDecimal area = exigirPositivo(escopo.areaHa(), "área");
        QueimaAgricola.Ocorrencia queima = ocorrenciaQueima(plano.documento(), escopo);
        JsonNode ambiente = ambiente(plano.documento());
        Map<String, String> origensAmbientais = origensAmbientais(ambiente, plano.revisao().contexto());
        if (queima != null) adicionarOrigemQueima(origensAmbientais, queima);
        Campo cn = opcionalMedida(ambiente.path("relacaoCnMateriaOrganicaSolo"),
                "relacaoCnMateriaOrganicaSolo", Set.of("C/N", "razao"), origensAmbientais);
        BigDecimal fsomTotal = nz(nitrate.nitrogenioMineralizadoSoloKgNHa()).multiply(area);
        if (fsomTotal.signum() > 0 && (cn == null || cn.valor().signum() <= 0))
            throw bloquear("Informe a relação C/N da matéria orgânica do solo para calcular o nitrogênio liberado pela perda de carbono no cálculo de N2O.");
        BigDecimal perdaCarbonoTotal = cn == null ? null : fsomTotal.multiply(cn.valor()).divide(MIL, 12, RoundingMode.HALF_UP);

        Campo cpp = obrigatorioMedida(ambiente.path("nitrogenioPastejoCppKgN"), "nitrogenioPastejoCppKgN",
                Set.of("kg N/ha", "kg N"), origensAmbientais);
        Campo so = obrigatorioMedida(ambiente.path("nitrogenioPastejoSoKgN"), "nitrogenioPastejoSoKgN",
                Set.of("kg N/ha", "kg N"), origensAmbientais);
        exigirExtensivoDistribuido(cpp, escopo, "nitrogenioPastejoCppKgN");
        exigirExtensivoDistribuido(so, escopo, "nitrogenioPastejoSoKgN");
        BigDecimal cppTotal = total(cpp, area);
        BigDecimal soTotal = total(so, area);
        BigDecimal mineralNh3 = nz(amonia.componentes().fertilizantesMineraisKgNh3Ha()).multiply(area);
        BigDecimal organicoNh3 = nz(amonia.componentes().manureKgNh3Ha()).add(nz(amonia.componentes().vinhacaKgNh3Ha())).multiply(area);

        Campo areaSolo = obrigatorioMedida(ambiente.path("areaSoloOrganicoHa"), "areaSoloOrganicoHa", Set.of("ha"), origensAmbientais);
        BigDecimal areaSoloHa = areaSolo.valor();
        if (escopo.talhaoId() != null && areaSoloHa.signum() > 0)
            throw bloquear("Distribua a área de solo orgânico entre os Talhões antes de calcular N2O.");
        TipoSoloOrganicoN2OAr tipoSolo = tipoSolo(texto(ambiente, "tipoSoloOrganico", null));
        if (areaSoloHa.signum() > 0 && tipoSolo == null)
            throw bloquear("Você informou uma área de solo orgânico. Selecione também o tipo de solo orgânico.");

        BigDecimal fcrTotal = nz(nitrate.nitrogenioResiduosCulturaKgNHa()).multiply(area);
        Campo areaQueimada = queima == null ? null : campoAreaQueimada(ambiente, queima, origensAmbientais);
        TipoResiduoCombustaoN2OAr tipoQueimado = queima == null || queima.tipoResiduo() == null ? null
                : tipoQueimadoN2o(queima.tipoResiduo().name());
        EntradaN2OArRequest entrada = new EntradaN2OArRequest(
                totais.mineralKgNHa().multiply(area), totais.organicoKgNHa().multiply(area), fcrTotal,
                null, null, null, null, areaQueimada == null ? null : areaQueimada.valor(),
                areaQueimada == null ? null : area, tipoQueimado, null, perdaCarbonoTotal,
                cn == null ? null : cn.valor(), areaSoloHa, tipoSolo == null ? TipoSoloOrganicoN2OAr.SELECT : tipoSolo,
                cppTotal, soTotal, mineralNh3, organicoNh3, totais.organicoKgNHa().multiply(area),
                cppTotal.add(soTotal), nz(nitrate.nitratoTotalTecnicoKgNo3TalhaoAno())
        );
        ArrayNode origens = json.createArrayNode();
        escopo.aplicacoes().forEach(a -> origens.add(origemAplicacao(a)));
        ObjectNode origemNitrate = json.createObjectNode().put("tipo", "DEPENDENCIA")
                .put("motor", "NITRATE_LEACHING").put("versaoMotor", nitrate.versaoMotor())
                .put("campo", "nitratoTotalTecnicoKgNo3TalhaoAno").put("unidade", "kg NO3/ano")
                .put("baseTemporal", "ANUAL");
        if (snapshotNitrate != null) origemNitrate.put("snapshotId", snapshotNitrate.toString());
        origens.add(origemNitrate);
        ObjectNode origemAmonia = json.createObjectNode().put("tipo", "DEPENDENCIA")
                .put("motor", "AMONIA").put("versaoMotor", amonia.versaoMotor())
                .put("campo", "componentes").put("unidade", "kg NH3/ha")
                // A tentativa/snapshot de Amônia é uma contribuição do Ciclo.
                // N2O usa seus componentes como entrada anual do modelo; isso
                // não autoriza relabelar a origem como anual.
                .put("baseTemporal", "CICLO")
                .put("baseTemporalOrigem", "CICLO")
                .put("baseTemporalUso", "ANUAL");
        if (snapshotAmonia != null) origemAmonia.put("snapshotId", snapshotAmonia.toString());
        origens.add(origemAmonia);
        if (queima != null) origens.add(origemQueima(queima, escopo.talhaoId()));
        ObjectNode adaptacao = json.createObjectNode().put("versaoAdaptador", VERSAO)
                .put("versaoMapeamento", VERSAO_MAPEAMENTO).put("motor", "N2O_AR")
                .put("escopo", escopo.talhaoId() == null ? "CONSOLIDADO" : "TALHAO")
                .put("talhaoId", escopo.talhaoId() == null ? null : escopo.talhaoId().toString())
                .put("areaHa", area).put("producaoTon", escopo.producaoTon())
                .put("baseTemporal", "ANUAL").put("temporalidade", "ANUAL_SEM_RATEIO_DIAS")
                .put("fonteFcr", "NITRATE_LEACHING.nitrogenioResiduosCulturaKgNHa")
                .put("fonteFsom", "NITRATE_LEACHING.nitrogenioMineralizadoSoloKgNHa");
        adaptacao.set("entrada", json.valueToTree(entrada));
        adaptacao.set("origensAplicacoes", origens);
        ArrayNode origensAmbientaisJson = json.createArrayNode();
        adicionarOrigemAmbiental(origensAmbientaisJson, "nitrogenioPastejoCppKgN", cpp);
        adicionarOrigemAmbiental(origensAmbientaisJson, "nitrogenioPastejoSoKgN", so);
        adicionarOrigemAmbiental(origensAmbientaisJson, "areaSoloOrganicoHa", areaSolo);
        if (cn != null) adicionarOrigemAmbiental(origensAmbientaisJson, "relacaoCnMateriaOrganicaSolo", cn);
        adaptacao.set("origensAmbientais", origensAmbientaisJson);
        if (queima != null) {
            adicionarOrigemAmbiental(origensAmbientaisJson, "areaQueimadaHa", areaQueimada);
            adaptacao.set("queima", json.valueToTree(queima));
        }
        adaptacao.set("unidades", unidadesN2o());
        ArrayNode dependencias = json.createArrayNode();
        ObjectNode depNitrate = json.createObjectNode().put("motor", "NITRATE_LEACHING")
                .put("versaoMotor", nitrate.versaoMotor()).put("unidade", "kg NO3/ano")
                .put("baseTemporal", "ANUAL").put("campo", "nitratoTotalTecnicoKgNo3TalhaoAno");
        if (snapshotNitrate != null) depNitrate.put("snapshotId", snapshotNitrate.toString());
        dependencias.add(depNitrate);
        ObjectNode depAmonia = json.createObjectNode().put("motor", "AMONIA")
                .put("versaoMotor", amonia.versaoMotor()).put("unidade", "kg NH3/ha")
                .put("baseTemporal", "CICLO")
                .put("baseTemporalOrigem", "CICLO")
                .put("baseTemporalUso", "ANUAL")
                .put("campo", "componentes");
        if (snapshotAmonia != null) depAmonia.put("snapshotId", snapshotAmonia.toString());
        dependencias.add(depAmonia);
        adaptacao.set("dependencias", dependencias);
        return new PreparacaoN2O(entrada, adaptacao, origens, dependencias);
    }

    private void adicionarEntradas(EscopoBuilder alvo, UUID etapaId, List<DocumentoAgricola.Entrada> entradas,
                                   CatalogoComposicaoFertilizantes catalogo) {
        if (entradas == null) return;
        for (DocumentoAgricola.Entrada entrada : entradas) {
            if (entrada == null || entrada.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
            try {
                Aplicacao normalizada = normalizar(entrada, etapaId, catalogo);
                alvo.adicionar(normalizada);
            } catch (ApiException | IllegalArgumentException ex) {
                alvo.erro(MensagemCalculo.de(ex));
            }
        }
    }

    private boolean temAplicacao(List<DocumentoAgricola.Entrada> entradas) {
        if (entradas == null) return false;
        return entradas.stream().anyMatch(e -> e != null && e.declaracao() == DocumentoAgricola.Declaracao.INFORMADO
                && Set.of(DocumentoAgricola.TipoEntrada.FERTILIZANTE_MINERAL,
                DocumentoAgricola.TipoEntrada.FERTILIZANTE_ORGANICO,
                DocumentoAgricola.TipoEntrada.VINHACA).contains(e.tipo()));
    }

    /**
     * Ponto compartilhável para NO2: o total de N de esterco é composição
     * percentual do Documento. O adaptador de Amônia só carrega TAN para seu
     * próprio motor e não é uma fonte válida para este método.
     */
    Aplicacao normalizar(DocumentoAgricola.Entrada entrada, UUID etapaId, CatalogoComposicaoFertilizantes catalogo) {
        if (entrada.tipo() == DocumentoAgricola.TipoEntrada.FERTILIZANTE_MINERAL) {
            if (entrada.mineral() == null) throw bloquear("Fertilizante mineral sem composição ou grupo no Documento.");
            GrupoFertilizante grupo = enumValue(GrupoFertilizante.class, entrada.mineral().grupo(), "Grupo de fertilizante mineral não reconhecido.");
            BigDecimal dose = doseMineral(entrada);
            ComposicaoFertilizante composicao = catalogo.buscar(entrada.produto()).orElse(null);
            BigDecimal percentual;
            String fonte;
            String origem;
            if (composicao != null) {
                percentual = composicao.fracaoNitrogenio().multiply(CEM);
                fonte = composicao.fonte();
                origem = "CATALOGO_DA_REVISAO";
            } else {
                DocumentoAgricola.ComposicaoManual manual = entrada.mineral().composicaoManual();
                if (manual == null || manual.fonte() == null || manual.fonte().isBlank())
                    throw bloquear("Este fertilizante não está no catálogo. Informe o teor de nitrogênio (%) e a fonte da composição manual.");
                percentual = percentual(manual.percentualN(), "percentualN mineral");
                fonte = manual.fonte();
                origem = "COMPOSICAO_MANUAL";
            }
            return new Aplicacao(entrada.id(), etapaId, entrada.produto(), entrada.tipo(),
                    valor(entrada.quantidade(), "Quantidade mineral"), entrada.quantidade().unidade(), dose, null,
                    percentual, dose.multiply(percentual).divide(CEM, 12, RoundingMode.HALF_UP), fonte, null, null,
                    origem, "MINERAL_KG_N_HA");
        }
        if (entrada.tipo() == DocumentoAgricola.TipoEntrada.FERTILIZANTE_ORGANICO) {
            DocumentoAgricola.Esterco esterco = entrada.esterco();
            if (esterco == null) throw bloquear("Esterco sem grupo, tipo e composição percentualN no Documento.");
            GrupoAnimal grupo = enumValue(GrupoAnimal.class, esterco.grupoAnimal(), "Grupo animal do esterco não reconhecido.");
            TipoManure tipo = enumValue(TipoManure.class, esterco.tipo(), "Tipo de esterco não reconhecido.");
            BigDecimal percentual = percentualObrigatorio(esterco.percentualN(), "percentualN do esterco");
            if (esterco.fonte() == null || esterco.fonte().isBlank())
                throw bloquear("Informe a fonte do teor de nitrogênio total (%) do esterco. O nitrogênio amoniacal (TAN) usado no cálculo de Amônia não substitui o nitrogênio total.");
            BigDecimal dose = doseManure(entrada, tipo);
            return new Aplicacao(entrada.id(), etapaId, entrada.produto(), entrada.tipo(),
                    valor(entrada.quantidade(), "Quantidade de esterco"), entrada.quantidade().unidade(), dose, null,
                    percentual, dose.multiply(percentual).divide(CEM, 12, RoundingMode.HALF_UP), esterco.fonte(),
                    grupo, tipo, "COMPOSICAO_PERCENTUAL_DOCUMENTO", campoManure(grupo, tipo));
        }
        if (entrada.tipo() == DocumentoAgricola.TipoEntrada.VINHACA) {
            DocumentoAgricola.Vinhaca vinhaca = entrada.vinhaca();
            if (vinhaca == null) throw bloquear("Vinhaça sem origem do teor de N.");
            String origem = vinhaca.origemTeorN();
            BigDecimal teor;
            String fonte;
            if ("PADRAO_BR".equals(origem)) {
                if (vinhaca.nitrogenioTotalKgNM3() != null && !vinhaca.nitrogenioTotalKgNM3().isBlank())
                    throw bloquear("O teor de nitrogênio informado difere do padrão brasileiro selecionado. Use o valor padrão ou escolha a origem manual e informe sua fonte.");
                teor = N_PADRAO_VINHACA;
                fonte = "amonia/vinhaca.md; padrão brasileiro 0.38 kg N/m3";
            } else if ("MANUAL".equals(origem)) {
                teor = decimal(vinhaca.nitrogenioTotalKgNM3(), "Teor de N da vinhaça");
                if (vinhaca.fonte() == null || vinhaca.fonte().isBlank()) throw bloquear("Teor manual de vinhaça exige fonte.");
                fonte = vinhaca.fonte();
            } else throw bloquear("Origem do teor de N da vinhaça não reconhecida.");
            BigDecimal volume = volumeVinhaca(entrada);
            return new Aplicacao(entrada.id(), etapaId, entrada.produto(), entrada.tipo(),
                    valor(entrada.quantidade(), "Volume de vinhaça"), entrada.quantidade().unidade(), null, volume,
                    null, volume.multiply(teor), fonte, null, null, "TEOR_N_VINHACA", "VINHACA_KG_N_HA");
        }
        return null;
    }

    private CatalogoComposicaoFertilizantes catalogoDaRevisao(InventariosService.Revisao revisao) {
        JsonNode dados = revisao.contexto().path("catalogos").path("fertilizantes").path("dados");
        List<ComposicaoFertilizante> composicoes;
        try {
            composicoes = dados.isArray() ? json.convertValue(dados, new TypeReference<List<ComposicaoFertilizante>>() { }) : List.of();
        } catch (IllegalArgumentException ex) {
            throw bloquear("Não conseguimos ler as referências de fertilizantes salvas na Revisão. Confira os catálogos antes de tentar novamente.");
        }
        return new CatalogoComposicaoFertilizantes(composicoes);
    }

    private Totais totais(List<Aplicacao> aplicacoes) {
        BigDecimal mineral = BigDecimal.ZERO, vin = BigDecimal.ZERO, manure = BigDecimal.ZERO;
        Map<String, BigDecimal> porCampo = new LinkedHashMap<>();
        for (Aplicacao aplicacao : aplicacoes) {
            if (aplicacao == null) continue;
            if (aplicacao.tipoEntrada() == DocumentoAgricola.TipoEntrada.FERTILIZANTE_MINERAL)
                mineral = mineral.add(nz(aplicacao.nitrogenioTotalKgNHa()));
            else if (aplicacao.tipoEntrada() == DocumentoAgricola.TipoEntrada.VINHACA)
                vin = vin.add(nz(aplicacao.nitrogenioTotalKgNHa()));
            else if (aplicacao.tipoEntrada() == DocumentoAgricola.TipoEntrada.FERTILIZANTE_ORGANICO) {
                manure = manure.add(nz(aplicacao.nitrogenioTotalKgNHa()));
                porCampo.merge(aplicacao.mapeamento(), nz(aplicacao.nitrogenioTotalKgNHa()), BigDecimal::add);
            }
        }
        return new Totais(mineral, vin, manure, vin.add(manure), Map.copyOf(porCampo));
    }

    private String campoManure(GrupoAnimal grupo, TipoManure tipo) {
        return switch (grupo) {
            case CATTLE -> switch (tipo) {
                case LIQUID_MANURE, LOW_EXCREMENT_LIQUID_MANURE -> "cattleLiquidManureKgNHa";
                case CATTLE_SLURRY -> "cattleSlurryKgNHa";
                case STAPLE_MANURE -> "cattleStapleManureKgNHa";
                case SOLID_MANURE_FORM_LOOSE_HOUSING -> "cattleLooseHousingManureKgNHa";
                default -> throw bloquear("Esta combinação de grupo animal e tipo de esterco não tem referência de nitrogênio total disponível. Confira as opções selecionadas.");
            };
            case PIGS -> switch (tipo) {
                case LIQUID_MANURE -> "pigLiquidManureKgNHa";
                case SOLID_MANURE -> "pigSolidManureKgNHa";
                default -> throw bloquear("Esta combinação de grupo animal e tipo de esterco não tem referência de nitrogênio total disponível. Confira as opções selecionadas.");
            };
            case POULTRY -> switch (tipo) {
                case LAYING_HEN_LITTER -> "layingHenLitterKgNHa";
                case BROILER_MANURE, DRIED_POULTRY_LITTER -> "broilerLitterKgNHa";
                case LAYING_HEN_MANURE -> "layingHenManureKgNHa";
                default -> throw bloquear("Esta combinação de grupo animal e tipo de esterco não tem referência de nitrogênio total disponível. Confira as opções selecionadas.");
            };
        };
    }

    private BigDecimal doseMineral(DocumentoAgricola.Entrada entrada) {
        UnidadeAplicacao unidade = switch (entrada.quantidade().unidade()) {
            case "kg/ha" -> UnidadeAplicacao.KG_HA;
            case "L/ha" -> UnidadeAplicacao.L_HA;
            default -> throw bloquear("Fertilizante mineral admite apenas kg/ha ou L/ha.");
        };
        BigDecimal quantidade = valor(entrada.quantidade(), "Quantidade mineral");
        if (unidade == UnidadeAplicacao.KG_HA) return quantidade;
        BigDecimal densidade = decimalObrigatorio(entrada.mineral().densidadeKgM3(), "Densidade mineral");
        if (densidade.signum() <= 0) throw bloquear("Densidade mineral precisa ser positiva em kg/m3.");
        return quantidade.multiply(densidade).divide(MIL, 12, RoundingMode.HALF_UP);
    }

    private BigDecimal doseManure(DocumentoAgricola.Entrada entrada, TipoManure tipo) {
        String unidade = entrada.quantidade().unidade();
        BigDecimal quantidade = valor(entrada.quantidade(), "Quantidade de esterco");
        BigDecimal densidade = null;
        if (Set.of("L/ha", "m3/ha").contains(unidade)) {
            densidade = decimalObrigatorio(entrada.esterco().densidadeKgM3(), "Densidade do esterco");
            if (densidade.signum() <= 0) throw bloquear("Densidade do esterco precisa ser positiva em kg/m3.");
        }
        return switch (unidade) {
            case "kg/ha" -> quantidade;
            case "t/ha" -> quantidade.multiply(MIL);
            case "L/ha" -> quantidade.multiply(densidade).divide(MIL, 12, RoundingMode.HALF_UP);
            case "m3/ha" -> quantidade.multiply(densidade);
            default -> throw bloquear("Esterco admite apenas kg/ha, t/ha, L/ha ou m3/ha.");
        };
    }

    private BigDecimal volumeVinhaca(DocumentoAgricola.Entrada entrada) {
        BigDecimal quantidade = valor(entrada.quantidade(), "Volume de vinhaça");
        return switch (entrada.quantidade().unidade()) {
            case "m3/ha" -> quantidade;
            case "L/ha" -> quantidade.divide(MIL, 12, RoundingMode.HALF_UP);
            case "mm" -> quantidade.multiply(new BigDecimal("10"));
            default -> throw bloquear("Vinhaça admite apenas m3/ha, L/ha ou mm.");
        };
    }

    private PerfilFcrCultura perfilCongelado(String codigo, InventariosService.Revisao revisao) {
        for (JsonNode cultura : revisao.contexto().path("catalogos").path("culturas").path("dados")) {
            if (!codigo.equals(cultura.path("codigo").asText())) continue;
            String perfil = texto(cultura, "perfilFcr", texto(cultura, "perfil_fcr", ""));
            if (perfil.isBlank()) throw bloquear("A cultura selecionada não tem uma referência de matéria seca disponível para este cálculo. Confira a cultura e os catálogos da Revisão.");
            for (PerfilFcrCultura candidato : PerfilFcrCultura.values()) {
                if (candidato.name().equalsIgnoreCase(perfil) || candidato.getCodigoCultura().equalsIgnoreCase(perfil)) return candidato;
            }
            throw bloquear("Não conseguimos usar a referência de matéria seca salva para esta cultura. Confira os catálogos da Revisão.");
        }
        throw bloquear("Não encontramos a cultura no catálogo salvo na Revisão. Confira a cultura selecionada e as referências da Revisão.");
    }

    private Map<UUID, BigDecimal> producoesPorTalhao(DocumentoAgricola documento) {
        Map<UUID, BigDecimal> result = new LinkedHashMap<>();
        if (documento.producaoTerritorial() == null || documento.producaoTerritorial().parcelas() == null) return result;
        documento.producaoTerritorial().parcelas().stream()
                .filter(p -> p.declaracao() == DocumentoAgricola.Declaracao.INFORMADO)
                .forEach(p -> result.put(p.talhaoId(), toneladas(p.quantidade())));
        return result;
    }

    private Map<UUID, JsonNode> solosPorTalhao(InventariosService.Revisao revisao) {
        Map<UUID, JsonNode> result = new LinkedHashMap<>();
        revisao.contexto().path("talhoes").forEach(t -> {
            if (t.path("id").isTextual()) result.put(UUID.fromString(t.path("id").asText()), t.path("solo"));
        });
        return result;
    }

    private EscopoBuilder builder(Map<UUID, EscopoBuilder> builders, UUID talhaoId,
                                  BigDecimal area, BigDecimal producao, JsonNode solo) {
        EscopoBuilder b = builders.computeIfAbsent(talhaoId, id -> new EscopoBuilder(id, area, producao, solo));
        b.atualizar(area, producao, solo);
        return b;
    }

    private JsonNode ambiente(DocumentoAgricola documento) {
        return documento.contextoAmbiental() == null ? JsonNodeFactory.instance.objectNode()
                : json.valueToTree(documento.contextoAmbiental());
    }

    private QueimaAgricola.Ocorrencia ocorrenciaQueima(DocumentoAgricola documento, Escopo escopo) {
        return documento.queima() == null ? null : documento.queima().paraTalhao(escopo.talhaoId()).orElse(null);
    }

    private Campo campoAreaQueimada(JsonNode ambiente, QueimaAgricola.Ocorrencia queima, Map<String, String> origens) {
        if (queima == null)
            return obrigatorioMedida(ambiente.path("areaQueimadaHa"), "areaQueimadaHa", Set.of("ha"), origens);
        if (queima.declaracao() == DocumentoAgricola.Declaracao.NAO_OCORREU)
            return new Campo(BigDecimal.ZERO, "ha", queima.fonte() == null || queima.fonte().isBlank() ? "DOCUMENTO_SCHEMA6" : queima.fonte());
        if (queima.areaQueimadaHa() == null)
            throw bloquear("Informe a área efetivamente queimada em Queima de biomassa.");
        String fonte = queima.fonte() == null || queima.fonte().isBlank() ? "DOCUMENTO_SCHEMA6" : queima.fonte();
        return new Campo(decimal(queima.areaQueimadaHa().valor(), "areaQueimadaHa"), queima.areaQueimadaHa().unidade(), fonte);
    }

    private void adicionarOrigemQueima(Map<String, String> origens, QueimaAgricola.Ocorrencia queima) {
        String fonte = queima.fonte() == null || queima.fonte().isBlank() ? "DOCUMENTO_SCHEMA6" : queima.fonte();
        origens.put("areaQueimadaHa", fonte);
        origens.put("massaCombustivelKgHa", fonte);
        origens.put("tipoResiduo", fonte);
        origens.put("categoriaFatorEmissao", fonte);
    }

    private Map<String, String> origensAmbientais(JsonNode ambiente, JsonNode revisao) {
        Map<String, String> result = new LinkedHashMap<>();
        ambiente.path("origens").fields().forEachRemaining(e -> result.put(e.getKey(), e.getValue().asText()));
        revisao.path("origens").fields().forEachRemaining(e -> result.putIfAbsent(e.getKey(), e.getValue().asText()));
        return result;
    }

    private Campo campoComRegional(JsonNode revisao, String revisaoNome, String legadoNome, String fator,
                                   String unidade, Map<String, String> origens) {
        JsonNode manual = primeiro(revisao.path(revisaoNome), revisao.path(legadoNome));
        Campo valor = opcionalMedida(manual, legadoNome, Set.of(unidade), origens);
        if (valor != null) return valor;
        String regional = fatorRegional(revisao, fator);
        if (regional == null) throw bloquear("Informe " + RotulosCampos.nome(legadoNome) + " ou confira a referência regional salva na Revisão.");
        return new Campo(decimalRegional(regional, fator), unidade, "REGIONAL_FATOR_CONGELADO:" + fator);
    }

    private Campo campoSoloComRegional(Escopo escopo, JsonNode revisao, JsonNode ambiente, String campo,
                                       String fator, String unidade, Map<String, String> origens) {
        JsonNode soloTalhao = escopo.soloTalhao() == null ? JsonNodeFactory.instance.missingNode() : escopo.soloTalhao();
        JsonNode soloRevisao = revisao.path("solo");
        JsonNode manual = primeiro(soloTalhao.path(campo), soloRevisao.path(campo), revisao.path(campo), ambiente.path(campo));
        Campo valor = opcionalMedida(manual, campo, Set.of(unidade), origens);
        if (valor != null) return valor;
        String regional = fatorRegional(revisao, fator);
        if (regional == null) throw bloquear("Informe " + RotulosCampos.nome(campo) + " nos dados de solo ou confira a referência regional salva na Revisão.");
        return new Campo(decimalRegional(regional, fator), unidade, "REGIONAL_FATOR_CONGELADO:" + fator);
    }

    private String fatorRegional(JsonNode revisao, String chave) {
        JsonNode fatores = revisao.path("fatoresRegionais");
        JsonNode valor = fatores.path(chave);
        if (valor.isObject()) valor = valor.path("valor");
        String texto = valor.asText("");
        return texto.isBlank() ? null : texto;
    }

    private JsonNode primeiro(JsonNode... nodes) {
        for (JsonNode node : nodes) {
            if (node == null || node.isMissingNode() || node.isNull()) continue;
            if (node.isObject()) return node;
            if (!node.asText("").isBlank()) return node;
        }
        return JsonNodeFactory.instance.missingNode();
    }

    private Campo obrigatorioMedida(JsonNode node, String nome, Set<String> unidades, Map<String, String> origens) {
        Campo valor = opcionalMedida(node, nome, unidades, origens);
        if (valor == null) throw bloquear("Informe " + nome + " com valor, unidade e fonte antes de calcular Nitrate Leaching.");
        return valor;
    }

    private Campo opcionalMedida(JsonNode node, String nome, Set<String> unidades, Map<String, String> origens) {
        if (node == null || node.isMissingNode() || node.isNull() || node.isTextual() && node.asText().isBlank()) return null;
        String raw = node.has("valor") ? node.path("valor").asText("") : node.asText("");
        if (raw.isBlank()) return null;
        String unidade = node.has("unidade") ? node.path("unidade").asText("") : "";
        if (!unidades.contains(unidade)) throw bloquear("Unidade de " + nome + " não é compatível: esperado " + unidades + ".");
        BigDecimal valor = decimal(raw, nome);
        if (valor.signum() < 0) throw bloquear(nome + " não pode ser negativo.");
        String fonte = node.path("fonte").asText("");
        if (fonte.isBlank()) fonte = origens.getOrDefault(nome, "");
        if (fonte.isBlank()) throw bloquear("Informe a fonte de " + nome + ".");
        return new Campo(valor, unidade, fonte);
    }

    private BigDecimal perdaCarbonoPorHa(Campo campo, BigDecimal area) {
        if (campo == null) return null;
        BigDecimal valor = campo.valor();
        if ("kg C".equals(campo.unidade())) valor = valor.divide(MIL, 12, RoundingMode.HALF_UP);
        if ("kg C/ha".equals(campo.unidade())) return valor.divide(MIL, 12, RoundingMode.HALF_UP);
        if (Set.of("t C", "kg C").contains(campo.unidade())) return valor.divide(area, 12, RoundingMode.HALF_UP);
        return valor;
    }

    private BigDecimal total(Campo campo, BigDecimal area) {
        if (campo == null) return BigDecimal.ZERO;
        return "kg N/ha".equals(campo.unidade()) ? campo.valor().multiply(area) : campo.valor();
    }

    private void exigirExtensivoDistribuido(Campo campo, Escopo escopo, String nome) {
        if (escopo.talhaoId() != null && campo != null && campo.valor().signum() > 0
                && Set.of("kg N", "t C", "kg C").contains(campo.unidade()))
            throw bloquear(nome + " está em unidade extensiva e não pode ser replicado em cada Talhão; informe kg N/ha ou a distribuição territorial.");
    }

    private BigDecimal fracao(Campo campo) {
        if (campo == null) return null;
        BigDecimal valor = "%".equals(campo.unidade())
                ? campo.valor().divide(CEM, 12, RoundingMode.HALF_UP)
                : campo.valor();
        if (valor.compareTo(BigDecimal.ONE) > 0)
            throw bloquear("Uma medida de fração deve estar entre 0 e 1 (ou percentual entre 0 e 100).");
        return valor;
    }

    private TipoResiduoCombustaoNitrateLeaching tipoQueimadoNitrate(String valor) {
        if (valor == null || valor.isBlank()) return null;
        for (TipoResiduoCombustaoNitrateLeaching tipo : TipoResiduoCombustaoNitrateLeaching.values())
            if (tipo.name().equalsIgnoreCase(valor) || tipo.descricao().equalsIgnoreCase(valor)) return tipo;
        throw bloquear("Selecione um tipo de resíduo queimado disponível para o cálculo de lixiviação de nitrato.");
    }

    private TipoResiduoCombustaoN2OAr tipoQueimadoN2o(String valor) {
        if (valor == null || valor.isBlank()) return null;
        for (TipoResiduoCombustaoN2OAr tipo : TipoResiduoCombustaoN2OAr.values())
            if (tipo.name().equalsIgnoreCase(valor) || tipo.descricao().equalsIgnoreCase(valor)) return tipo;
        throw bloquear("Selecione um tipo de resíduo queimado disponível para o cálculo de N₂O.");
    }

    private TipoSoloOrganicoN2OAr tipoSolo(String valor) {
        if (valor == null || valor.isBlank()) return null;
        for (TipoSoloOrganicoN2OAr tipo : TipoSoloOrganicoN2OAr.values())
            if (tipo.name().equalsIgnoreCase(valor) || tipo.descricao().equalsIgnoreCase(valor)) return tipo;
        throw bloquear("Selecione um tipo de solo orgânico disponível para o cálculo de N₂O.");
    }

    private ObjectNode origemAplicacao(Aplicacao aplicacao) {
        ObjectNode origem = json.createObjectNode().put("entradaId", aplicacao.entradaId().toString())
                .put("etapaId", aplicacao.etapaId().toString()).put("produto", aplicacao.produto())
                .put("tipoEntrada", aplicacao.tipoEntrada().name()).put("unidadeN", "kg N/ha")
                .put("fonteN", aplicacao.fonteN()).put("fonteComposicao", aplicacao.fonteComposicao())
                .put("mapeamento", aplicacao.mapeamento());
        origem.set("quantidadeOriginal", json.createObjectNode().put("valor", aplicacao.quantidadeOriginal())
                .put("unidade", aplicacao.unidadeOriginal()));
        if (aplicacao.doseKgHa() != null) origem.put("doseKgHa", aplicacao.doseKgHa());
        if (aplicacao.volumeM3Ha() != null) origem.put("volumeM3Ha", aplicacao.volumeM3Ha());
        if (aplicacao.percentualN() != null) origem.put("percentualN", aplicacao.percentualN());
        origem.put("nitrogenioTotalKgNHa", aplicacao.nitrogenioTotalKgNHa());
        if (aplicacao.grupoAnimal() != null) origem.put("grupoAnimal", aplicacao.grupoAnimal().name());
        if (aplicacao.tipoManure() != null) origem.put("tipoManure", aplicacao.tipoManure().name());
        return origem;
    }

    private ObjectNode origemQueima(QueimaAgricola.Ocorrencia queima, UUID talhaoId) {
        ObjectNode origem = json.createObjectNode().put("tipo", "QUEIMA")
                .put("id", queima.id() == null ? null : queima.id().toString())
                .put("talhaoId", talhaoId == null ? null : talhaoId.toString())
                .put("declaracao", queima.declaracao().name())
                .put("fonte", queima.fonte());
        if (queima.areaQueimadaHa() != null) origem.set("areaQueimadaHa", json.valueToTree(queima.areaQueimadaHa()));
        if (queima.massaCombustivelKgHa() != null) origem.set("massaCombustivelKgHa", json.valueToTree(queima.massaCombustivelKgHa()));
        if (queima.tipoResiduo() != null) origem.put("tipoResiduo", queima.tipoResiduo().name()).put("nomeTipoResiduo", queima.tipoResiduo().rotulo());
        if (queima.categoriaFatorEmissao() != null) origem.put("categoriaFatorEmissao", queima.categoriaFatorEmissao().name()).put("nomeCategoriaFatorEmissao", queima.categoriaFatorEmissao().rotulo());
        return origem;
    }

    private void adicionarOrigemAmbiental(ArrayNode origens, String nome, Campo campo) {
        if (campo == null) return;
        origens.addObject().put("tipo", "AMBIENTAL").put("campo", nome).put("valor", campo.valor())
                .put("unidade", campo.unidade()).put("fonte", campo.fonte());
    }

    private ObjectNode unidadesNitrate() {
        return json.createObjectNode().put("irrigacaoMmAno", "mm/ano").put("precipitacaoMmAno", "mm/ano")
                .put("teorArgilaPercentual", "%").put("profundidadeRaizM", "m")
                .put("carbonoOrganicoSolo", "t C/ha").put("nitrogenioAbsorvidoCulturaKgNHa", "kg N/ha")
                .put("nitrogenioMineralKgNHa", "kg N/ha").put("fontesOrganicas", "kg N/ha")
                .put("nitratoTotalTecnico", "kg NO3/ha*ano");
    }

    private ObjectNode unidadesN2o() {
        return json.createObjectNode().put("nitrogenioFertilizantesMineraisKgN", "kg N")
                .put("nitrogenioFontesOrganicasKgN", "kg N").put("nitrogenioResiduosCulturaKgN", "kg N")
                .put("nitrogenioMineralizadoSoloKgN", "kg N").put("emissaoNh3MineralKg", "kg NH3")
                .put("emissaoNh3OrganicoVinhacaKg", "kg NH3").put("nitratoLixiviadoTotalKgNo3", "kg NO3/ano")
                .put("resultado", "kg N2O/ano");
    }

    private String unidadeRegional(JsonNode revisao) {
        String direto = texto(revisao, "unidadeTerritorialRegional", null);
        if (direto != null && !direto.isBlank()) return direto;
        JsonNode regiao = revisao.path("fazenda").path("regiao");
        String nome = texto(regiao, "nome", null);
        if (nome != null && !nome.isBlank()) return nome;
        return null;
    }

    private void exigirEscopo(Escopo escopo) {
        if (escopo == null) throw bloquear("Não foi possível identificar a área para calcular nitrogênio. Confira a área do Ciclo e a distribuição por Talhão.");
        if (escopo.erro() != null && !escopo.erro().isBlank()) throw bloquear(escopo.erro());
    }

    private BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        if (valor == null || valor.signum() <= 0) throw bloquear(RotulosCampos.nome(campo) + " precisa ser positivo.");
        return valor;
    }

    private BigDecimal valor(DocumentoAgricola.Medida medida, String campo) {
        if (medida == null) throw bloquear(RotulosCampos.nome(campo) + " não informado.");
        return decimal(medida.valor(), campo);
    }

    private BigDecimal medidaDecimal(DocumentoAgricola.Medida medida, String campo) {
        return valor(medida, campo);
    }

    private BigDecimal toneladas(DocumentoAgricola.Medida medida) {
        if (medida == null) return null;
        // O documento já validou as entradas; a soma territorial pode exceder
        // o limite de precisão permitido para uma entrada individual.
        BigDecimal valor = new BigDecimal(medida.valor());
        return "kg".equals(medida.unidade()) ? valor.divide(MIL, 12, RoundingMode.HALF_UP) : valor;
    }

    private BigDecimal decimal(String raw, String campo) {
        // A mesma fronteira lexical/precisão do adaptador de Amônia evita que
        // os motores recebam exponentes, negativos ou casas além do contrato.
        return AdaptadorAmoniaCiclo.decimal(raw, campo);
    }

    private BigDecimal decimalRegional(String raw, String campo) {
        try {
            if (raw == null || !raw.matches("\\d+(\\.\\d+)?")) throw new NumberFormatException();
            BigDecimal valor = new BigDecimal(raw);
            if (valor.precision() - valor.scale() > 18) throw new NumberFormatException();
            return valor;
        } catch (NumberFormatException ex) {
            throw bloquear("Não conseguimos ler a referência regional de " + RotulosCampos.nome(campo) + ". Confira os dados salvos na Revisão.");
        }
    }

    private BigDecimal decimalObrigatorio(String raw, String campo) {
        return decimal(raw, campo);
    }

    private BigDecimal percentualObrigatorio(String raw, String campo) {
        if (raw == null || raw.isBlank()) throw bloquear(RotulosCampos.nome(campo) + " é obrigatório para N total.");
        return percentual(raw, campo);
    }

    private BigDecimal percentual(String raw, String campo) {
        BigDecimal valor = decimal(raw, campo);
        if (valor.compareTo(CEM) > 0) throw bloquear(RotulosCampos.nome(campo) + " precisa estar entre 0 e 100%.");
        return valor;
    }

    private <E extends Enum<E>> E enumValue(Class<E> type, String raw, String mensagem) {
        if (raw == null || raw.isBlank()) throw bloquear(mensagem);
        for (E valor : EnumSet.allOf(type)) if (valor.name().equalsIgnoreCase(raw)) return valor;
        throw bloquear(mensagem);
    }

    private String texto(JsonNode node, String campo, String padrao) {
        if (node == null || node.isMissingNode() || node.isNull()) return padrao;
        String valor = node.path(campo).asText("");
        return valor.isBlank() ? padrao : valor;
    }

    private BigDecimal nz(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private BigDecimal totalsOrNull(Map<String, BigDecimal> mapa, String chave) {
        return mapa.get(chave);
    }

    private void exigirFonte(Map<String, String> origens, String campo, String mensagem) {
        if (origens.getOrDefault(campo, "").isBlank()) throw bloquear(mensagem);
    }

    private ApiException bloquear(String mensagem) {
        return new ApiException(org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY, mensagem);
    }
}
