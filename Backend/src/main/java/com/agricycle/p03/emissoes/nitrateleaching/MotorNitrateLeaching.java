package com.agricycle.p03.emissoes.nitrateleaching;

import com.agricycle.p03.culturas.PerfilFcrCultura;
import com.agricycle.p03.emissoes.territorializacao.CatalogoFatoresRegionais;
import com.agricycle.p03.emissoes.territorializacao.FatorRegional;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class MotorNitrateLeaching {

    public static final String VERSAO = "nitrate-leaching-sqcb-no3-wfldb-br";
    private static final String MANUAL = "MANUAL";
    private static final String INSUMOS_PONDERADOS = "INSUMOS_PONDERADOS";

    private final CatalogoFatoresRegionais catalogoFatoresRegionais;

    public MotorNitrateLeaching() {
        this(CatalogoFatoresRegionais.padrao());
    }

    MotorNitrateLeaching(CatalogoFatoresRegionais catalogoFatoresRegionais) {
        this.catalogoFatoresRegionais = catalogoFatoresRegionais;
    }

    public NitrateLeachingResultado calcular(
            EntradaNitrateLeachingRequest entrada,
            BigDecimal hectaresTalhao,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha os dados de água, solo e nitrogênio necessários ao cálculo de lixiviação de nitrato.");
        }
        BigDecimal hectares = NitrateLeachingMath.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BigDecimal produtividade = NitrateLeachingMath.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");
        validarNaoNegativos(entrada);

        FatorResolvido precipitacao = fator(entrada.precipitacaoMmAno(), entrada.unidadeTerritorialRegional(), FatorRegional.PRECIPITATION_FACTOR);
        FatorResolvido argilaResolvida = fator(entrada.teorArgilaPercentual(), entrada.unidadeTerritorialRegional(), FatorRegional.CLAY_CONTENT);
        FatorResolvido carbonoOrganicoSoloResolvido = fator(entrada.carbonoOrganicoSolo(), entrada.unidadeTerritorialRegional(), FatorRegional.CORG);
        BigDecimal aguaAnual = NitrateLeachingMath.zeroSeNulo(entrada.irrigacaoMmAno())
                .add(precipitacao.valor());
        BigDecimal argila = argilaResolvida.valor();
        BigDecimal profundidadeRaiz = NitrateLeachingMath.zeroSeNulo(entrada.profundidadeRaizM());
        ValorComOrigem suprimentoNitrogenio = suprimentoNitrogenio(entrada);
        BigDecimal carbonoOrganicoPercentual = carbonoOrganicoPercentual(carbonoOrganicoSoloResolvido.valor());
        BigDecimal nitrogenioOrganicoSolo = nitrogenioOrganicoSolo(carbonoOrganicoPercentual);
        BigDecimal nitrogenioAbsorvido = NitrateLeachingMath.zeroSeNulo(entrada.nitrogenioAbsorvidoCulturaKgNHa());

        BigDecimal nitratoDireto = nitratoLixiviadoDireto(
                aguaAnual,
                argila,
                profundidadeRaiz,
                suprimentoNitrogenio.valor(),
                nitrogenioOrganicoSolo,
                nitrogenioAbsorvido
        );
        BigDecimal nitrogenioPastejo = NitrateLeachingMath.zeroSeNulo(entrada.nitrogenioPastejoKgNHa());
        ValorComOrigem fcr = nitrogenioResiduosCultura(entrada);
        BigDecimal fsom = nitrogenioMineralizadoSolo(entrada);
        BigDecimal nitratoResiduosSolo = nitrogenioPastejo.add(fcr.valor()).add(fsom)
                .multiply(NitrateLeachingMath.FRAC_LEACH)
                .multiply(NitrateLeachingMath.CONVERSAO_N_PARA_NO3);
        BigDecimal nitratoTotalTecnico = nitratoDireto.add(nitratoResiduosSolo);
        BigDecimal nitratoTalhao = nitratoTotalTecnico.multiply(hectares);
        BigDecimal porTonelada = nitratoTotalTecnico.divide(produtividade, NitrateLeachingMath.SCALE, RoundingMode.HALF_UP);

        List<DetalheCalculoNitrateLeaching> detalhes = List.of(
                new DetalheCalculoNitrateLeaching(
                        "nitratoLixiviadoDiretoKgNo3HaAno",
                        NitrateLeachingMath.escala(nitratoDireto),
                        Map.of(
                                "aguaAnualMmAno", NitrateLeachingMath.escala(aguaAnual),
                                "teorArgilaPercentual", NitrateLeachingMath.escala(argila),
                                "profundidadeRaizM", NitrateLeachingMath.escala(profundidadeRaiz),
                                "suprimentoNitrogenioKgNHa", NitrateLeachingMath.escala(suprimentoNitrogenio.valor()),
                                "nitrogenioOrganicoSoloKgNHa", NitrateLeachingMath.escala(nitrogenioOrganicoSolo),
                                "nitrogenioAbsorvidoCulturaKgNHa", NitrateLeachingMath.escala(nitrogenioAbsorvido)
                        )
                ),
                new DetalheCalculoNitrateLeaching(
                        "nitratoResiduosSoloKgNo3HaAno",
                        NitrateLeachingMath.escala(nitratoResiduosSolo),
                        Map.of(
                                "nitrogenioPastejoKgNHa", NitrateLeachingMath.escala(nitrogenioPastejo),
                                "nitrogenioResiduosCulturaKgNHa", NitrateLeachingMath.escala(fcr.valor()),
                                "nitrogenioMineralizadoSoloKgNHa", NitrateLeachingMath.escala(fsom),
                                "fracLeach", NitrateLeachingMath.escala(NitrateLeachingMath.FRAC_LEACH)
                        )
                ),
                new DetalheCalculoNitrateLeaching(
                        "nitratoTotalTecnicoKgNo3HaAno",
                        NitrateLeachingMath.escala(nitratoTotalTecnico),
                        Map.of(
                                "nitratoLixiviadoDiretoKgNo3HaAno", NitrateLeachingMath.escala(nitratoDireto),
                                "nitratoResiduosSoloKgNo3HaAno", NitrateLeachingMath.escala(nitratoResiduosSolo),
                                "nitratoLciKgNo3HaAno", NitrateLeachingMath.escala(nitratoDireto)
                        )
                )
        );

        return new NitrateLeachingResultado(
                VERSAO,
                NitrateLeachingMath.escala(NitrateLeachingMath.zeroSeNulo(entrada.irrigacaoMmAno())),
                NitrateLeachingMath.escala(precipitacao.valor()),
                NitrateLeachingMath.escala(aguaAnual),
                NitrateLeachingMath.escala(argila),
                NitrateLeachingMath.escala(profundidadeRaiz),
                NitrateLeachingMath.escala(suprimentoNitrogenio.valor()),
                suprimentoNitrogenio.origem(),
                NitrateLeachingMath.escala(carbonoOrganicoSoloResolvido.valor()),
                NitrateLeachingMath.escala(carbonoOrganicoPercentual),
                NitrateLeachingMath.escala(nitrogenioOrganicoSolo),
                NitrateLeachingMath.escala(nitrogenioAbsorvido),
                NitrateLeachingMath.escala(nitratoDireto),
                NitrateLeachingMath.escala(nitrogenioPastejo),
                NitrateLeachingMath.escala(fcr.valor()),
                fcr.origem(),
                NitrateLeachingMath.escala(fsom),
                NitrateLeachingMath.escala(NitrateLeachingMath.FRAC_LEACH),
                NitrateLeachingMath.escala(nitratoResiduosSolo),
                NitrateLeachingMath.escala(nitratoTotalTecnico),
                NitrateLeachingMath.escala(nitratoDireto),
                NitrateLeachingMath.escala(nitratoTalhao),
                NitrateLeachingMath.escala(porTonelada),
                NitrateLeachingMath.escala(hectares),
                NitrateLeachingMath.escala(produtividade),
                detalhes,
                alertas(argila, profundidadeRaiz, nitratoDireto, fcr, entrada)
        );
    }

    private BigDecimal nitratoLixiviadoDireto(
            BigDecimal aguaAnual,
            BigDecimal argila,
            BigDecimal profundidadeRaiz,
            BigDecimal suprimentoNitrogenio,
            BigDecimal nitrogenioOrganicoSolo,
            BigDecimal nitrogenioAbsorvido
    ) {
        if (argila.compareTo(NitrateLeachingMath.ZERO) == 0 || profundidadeRaiz.compareTo(NitrateLeachingMath.ZERO) == 0) {
            return NitrateLeachingMath.ZERO;
        }
        BigDecimal divisaoAguaSolo = aguaAnual.divide(argila.multiply(profundidadeRaiz), 12, RoundingMode.HALF_UP);
        BigDecimal termoNitrogenio = new BigDecimal("0.0037").multiply(suprimentoNitrogenio)
                .add(new BigDecimal("0.0000601").multiply(nitrogenioOrganicoSolo))
                .subtract(new BigDecimal("0.00362").multiply(nitrogenioAbsorvido));
        return NitrateLeachingMath.CONVERSAO_N_PARA_NO3
                .multiply(new BigDecimal("21.37").add(divisaoAguaSolo.multiply(termoNitrogenio)));
    }

    private ValorComOrigem suprimentoNitrogenio(EntradaNitrateLeachingRequest entrada) {
        if (entrada.suprimentoNitrogenioManualKgNHa() != null) {
            return new ValorComOrigem(entrada.suprimentoNitrogenioManualKgNHa(), MANUAL);
        }
        BigDecimal valor = NitrateLeachingMath.zeroSeNulo(entrada.nitrogenioMineralKgNHa())
                .add(NitrateLeachingMath.zeroSeNulo(entrada.cattleLiquidManureKgNHa()).multiply(new BigDecimal("2.3")))
                .add(NitrateLeachingMath.zeroSeNulo(entrada.cattleSlurryKgNHa()).multiply(new BigDecimal("2.3")))
                .add(NitrateLeachingMath.zeroSeNulo(entrada.cattleStapleManureKgNHa()).multiply(new BigDecimal("0.8")))
                .add(NitrateLeachingMath.zeroSeNulo(entrada.cattleLooseHousingManureKgNHa()).multiply(new BigDecimal("1.3")))
                .add(NitrateLeachingMath.zeroSeNulo(entrada.layingHenLitterKgNHa()).multiply(new BigDecimal("7.0")))
                .add(NitrateLeachingMath.zeroSeNulo(entrada.broilerLitterKgNHa()).multiply(new BigDecimal("10.0")))
                .add(NitrateLeachingMath.zeroSeNulo(entrada.layingHenManureKgNHa()).multiply(new BigDecimal("6.3")))
                .add(NitrateLeachingMath.zeroSeNulo(entrada.pigLiquidManureKgNHa()).multiply(new BigDecimal("4.2")))
                .add(NitrateLeachingMath.zeroSeNulo(entrada.pigSolidManureKgNHa()).multiply(new BigDecimal("2.3")))
                .add(NitrateLeachingMath.zeroSeNulo(entrada.pulletLitterKgNHa()).multiply(new BigDecimal("9.0")))
                .add(NitrateLeachingMath.zeroSeNulo(entrada.filterCakeKgNHa()).multiply(new BigDecimal("0.6")))
                .add(NitrateLeachingMath.zeroSeNulo(entrada.vinhacaKgNHa()).multiply(new BigDecimal("0.6")));
        return new ValorComOrigem(valor, INSUMOS_PONDERADOS);
    }

    private BigDecimal carbonoOrganicoPercentual(BigDecimal carbonoOrganicoSolo) {
        return carbonoOrganicoSolo
                .divide(NitrateLeachingMath.TRES_MIL, 12, RoundingMode.HALF_UP)
                .multiply(NitrateLeachingMath.CEM)
                .multiply(NitrateLeachingMath.UM_SOBRE_UM_TRES);
    }

    private BigDecimal nitrogenioOrganicoSolo(BigDecimal carbonoOrganicoPercentual) {
        return carbonoOrganicoPercentual.divide(NitrateLeachingMath.CEM, 12, RoundingMode.HALF_UP)
                .multiply(NitrateLeachingMath.VOLUME_SOLO_M3_HA)
                .multiply(NitrateLeachingMath.DENSIDADE_SOLO_KG_M3)
                .divide(NitrateLeachingMath.RAZAO_CN_PADRAO, 12, RoundingMode.HALF_UP)
                .multiply(NitrateLeachingMath.R_NORG);
    }

    private ValorComOrigem nitrogenioResiduosCultura(EntradaNitrateLeachingRequest entrada) {
        if (entrada.nitrogenioResiduosCulturaKgNHa() != null) {
            return new ValorComOrigem(entrada.nitrogenioResiduosCulturaKgNHa(), "INFORMADO");
        }
        if (entrada.culturaFcr() == null || entrada.rendimentoFrescoKgHa() == null) {
            return new ValorComOrigem(NitrateLeachingMath.ZERO, "NAO_INFORMADO");
        }
        PerfilFcrCultura cultura = entrada.culturaFcr();
        BigDecimal fracaoMateriaSeca = entrada.fracaoMateriaSecaManual() == null
                || entrada.fracaoMateriaSecaManual().compareTo(NitrateLeachingMath.ZERO) == 0
                ? cultura.getFracaoMateriaSeca()
                : entrada.fracaoMateriaSecaManual();
        BigDecimal rendimentoMateriaSeca = entrada.rendimentoFrescoKgHa().multiply(fracaoMateriaSeca);
        BigDecimal biomassaResiduoAcimaSolo = rendimentoMateriaSeca.multiply(cultura.getRazaoResiduoAcimaSolo());
        BigDecimal biomassaAcimaSoloTotal = rendimentoMateriaSeca.add(
                cultura.getRazaoResiduoAcimaSolo().multiply(rendimentoMateriaSeca)
        );
        BigDecimal biomassaAbaixoSolo = biomassaAcimaSoloTotal
                .multiply(cultura.getRazaoBiomassaAbaixoSolo())
                .multiply(fracaoAreaRenovada(entrada));
        BigDecimal fracaoQueimada = NitrateLeachingMath.dividirOuZero(
                NitrateLeachingMath.zeroSeNulo(entrada.areaQueimadaHa()),
                entrada.hectaresProdutivos()
        );
        BigDecimal fatorCombustao = entrada.tipoResiduoQueimado() == null
                ? NitrateLeachingMath.ZERO
                : entrada.tipoResiduoQueimado().fatorCombustao();
        BigDecimal fracaoDisponivelAcimaSolo = NitrateLeachingMath.UM
                .subtract(NitrateLeachingMath.zeroSeNulo(entrada.fracaoResiduosRemovida()))
                .subtract(fracaoQueimada.multiply(fatorCombustao));
        BigDecimal nitrogenioAcimaSolo = biomassaResiduoAcimaSolo
                .multiply(cultura.getNitrogenioAcimaSolo())
                .multiply(fracaoDisponivelAcimaSolo);
        BigDecimal nitrogenioAbaixoSolo = biomassaAbaixoSolo.multiply(cultura.getNitrogenioAbaixoSolo());
        return new ValorComOrigem(nitrogenioAcimaSolo.add(nitrogenioAbaixoSolo), "FCR_DATA");
    }

    private BigDecimal fracaoAreaRenovada(EntradaNitrateLeachingRequest entrada) {
        if (entrada.fracaoAreaRenovadaAnualmente() == null) {
            return NitrateLeachingMath.UM;
        }
        return entrada.fracaoAreaRenovadaAnualmente();
    }

    private BigDecimal nitrogenioMineralizadoSolo(EntradaNitrateLeachingRequest entrada) {
        BigDecimal cn = entrada.relacaoCnMateriaOrganicaSolo();
        if (cn == null || cn.compareTo(NitrateLeachingMath.ZERO) == 0) {
            return NitrateLeachingMath.ZERO;
        }
        return NitrateLeachingMath.zeroSeNulo(entrada.perdaCarbonoSoloTC())
                .multiply(BigDecimal.ONE.divide(cn, 12, RoundingMode.HALF_UP))
                .multiply(new BigDecimal("1000"));
    }

    private void validarNaoNegativos(EntradaNitrateLeachingRequest entrada) {
        NitrateLeachingMath.exigirNaoNegativo(entrada.irrigacaoMmAno(), "irrigacaoMmAno");
        NitrateLeachingMath.exigirNaoNegativo(entrada.precipitacaoMmAno(), "precipitacaoMmAno");
        NitrateLeachingMath.exigirNaoNegativo(entrada.teorArgilaPercentual(), "teorArgilaPercentual");
        NitrateLeachingMath.exigirNaoNegativo(entrada.profundidadeRaizM(), "profundidadeRaizM");
        NitrateLeachingMath.exigirNaoNegativo(entrada.carbonoOrganicoSolo(), "carbonoOrganicoSolo");
        NitrateLeachingMath.exigirNaoNegativo(entrada.nitrogenioAbsorvidoCulturaKgNHa(), "nitrogenioAbsorvidoCulturaKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.suprimentoNitrogenioManualKgNHa(), "suprimentoNitrogenioManualKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.nitrogenioMineralKgNHa(), "nitrogenioMineralKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.cattleLiquidManureKgNHa(), "cattleLiquidManureKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.cattleSlurryKgNHa(), "cattleSlurryKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.cattleStapleManureKgNHa(), "cattleStapleManureKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.cattleLooseHousingManureKgNHa(), "cattleLooseHousingManureKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.layingHenLitterKgNHa(), "layingHenLitterKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.broilerLitterKgNHa(), "broilerLitterKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.layingHenManureKgNHa(), "layingHenManureKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.pigLiquidManureKgNHa(), "pigLiquidManureKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.pigSolidManureKgNHa(), "pigSolidManureKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.pulletLitterKgNHa(), "pulletLitterKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.filterCakeKgNHa(), "filterCakeKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.vinhacaKgNHa(), "vinhacaKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.nitrogenioPastejoKgNHa(), "nitrogenioPastejoKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.nitrogenioResiduosCulturaKgNHa(), "nitrogenioResiduosCulturaKgNHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.rendimentoFrescoKgHa(), "rendimentoFrescoKgHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.fracaoMateriaSecaManual(), "fracaoMateriaSecaManual");
        NitrateLeachingMath.exigirNaoNegativo(entrada.fracaoResiduosRemovida(), "fracaoResiduosRemovida");
        NitrateLeachingMath.exigirNaoNegativo(entrada.areaQueimadaHa(), "areaQueimadaHa");
        NitrateLeachingMath.exigirNaoNegativo(entrada.hectaresProdutivos(), "hectaresProdutivos");
        NitrateLeachingMath.exigirNaoNegativo(entrada.fracaoAreaRenovadaAnualmente(), "fracaoAreaRenovadaAnualmente");
        NitrateLeachingMath.exigirNaoNegativo(entrada.perdaCarbonoSoloTC(), "perdaCarbonoSoloTC");
        NitrateLeachingMath.exigirNaoNegativo(entrada.relacaoCnMateriaOrganicaSolo(), "relacaoCnMateriaOrganicaSolo");
    }

    private List<String> alertas(
            BigDecimal argila,
            BigDecimal profundidadeRaiz,
            BigDecimal nitratoDireto,
            ValorComOrigem fcr,
            EntradaNitrateLeachingRequest entrada
    ) {
        List<String> alertas = new ArrayList<>();
        if (argila.compareTo(NitrateLeachingMath.ZERO) == 0 || profundidadeRaiz.compareTo(NitrateLeachingMath.ZERO) == 0) {
            alertas.add("A lixiviação direta ficou em zero porque o teor de argila ou a profundidade efetiva das raízes está em zero. Confira esses dados antes de usar o resultado.");
        }
        if ("NAO_INFORMADO".equals(fcr.origem())) {
            alertas.add("O nitrogênio dos resíduos da cultura ficou em zero. Confira esse resultado; você pode informar o nitrogênio em kg N/ha ou completar os dados de resíduos da cultura (FCR).");
        }
        if (nitratoDireto.compareTo(NitrateLeachingMath.ZERO) < 0) {
            alertas.add("A fórmula SQCB-NO3 gerou uma lixiviação direta negativa. O valor foi mantido conforme o método; confira os dados de solo, água e nitrogênio antes de interpretar o resultado.");
        }
        if (entrada.suprimentoNitrogenioManualKgNHa() == null
                && (NitrateLeachingMath.zeroSeNulo(entrada.filterCakeKgNHa()).compareTo(NitrateLeachingMath.ZERO) > 0
                || NitrateLeachingMath.zeroSeNulo(entrada.vinhacaKgNHa()).compareTo(NitrateLeachingMath.ZERO) > 0)) {
            // Proveniência: coeficiente BR - Calc!C811, aplicado em F68; mantido sem expor células no aviso agrícola.
            alertas.add("Para torta de filtro e vinhaça, o cálculo usa o coeficiente 0,6 previsto no método de referência. Considere essa regra ao interpretar o nitrogênio disponível.");
        }
        return alertas;
    }

    private FatorResolvido fator(BigDecimal manual, String unidadeTerritorial, FatorRegional fator) {
        if (manual != null) {
            return new FatorResolvido(manual, false);
        }
        if (temUnidadeRegional(unidadeTerritorial)) {
            return new FatorResolvido(catalogoFatoresRegionais.exigirFator(unidadeTerritorial, fator), true);
        }
        return new FatorResolvido(NitrateLeachingMath.ZERO, false);
    }

    private record ValorComOrigem(BigDecimal valor, String origem) {
    }

    private record FatorResolvido(BigDecimal valor, boolean regional) {
    }

    private boolean temUnidadeRegional(String unidadeTerritorial) {
        return unidadeTerritorial != null
                && !unidadeTerritorial.isBlank()
                && !"[Select]".equalsIgnoreCase(unidadeTerritorial.trim());
    }
}
