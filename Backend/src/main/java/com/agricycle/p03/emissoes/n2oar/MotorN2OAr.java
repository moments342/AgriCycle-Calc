package com.agricycle.p03.emissoes.n2oar;

import com.agricycle.p03.culturas.PerfilFcrCultura;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class MotorN2OAr {

    public static final String VERSAO = "n2o-ar-ipcc-2019-adaptado-v2";

    public N2OArResultado calcular(
            EntradaN2OArRequest entrada,
            BigDecimal hectaresTalhao,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha as entradas de nitrogênio e os dados necessários ao cálculo de N2O.");
        }
        BigDecimal hectares = N2OArMath.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BigDecimal produtividade = N2OArMath.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");
        validarNaoNegativos(entrada);

        BigDecimal fsn = N2OArMath.zeroSeNulo(entrada.nitrogenioFertilizantesMineraisKgN());
        BigDecimal fon = N2OArMath.zeroSeNulo(entrada.nitrogenioFontesOrganicasKgN());
        ValorComOrigem fcr = nitrogenioResiduosCultura(entrada);
        BigDecimal fsom = nitrogenioMineralizadoSolo(entrada);
        TipoSoloOrganicoN2OAr tipoSoloOrganico = entrada.tipoSoloOrganico() == null
                ? TipoSoloOrganicoN2OAr.SELECT
                : entrada.tipoSoloOrganico();
        BigDecimal areaSoloOrganico = N2OArMath.zeroSeNulo(entrada.areaSoloOrganicoHa());
        BigDecimal fatorSoloOrganico = tipoSoloOrganico.fatorEmissaoKgN2ONHaAno();
        BigDecimal fprpCpp = N2OArMath.zeroSeNulo(entrada.nitrogenioUrinaEstercoCppKgN());
        BigDecimal fprpSo = N2OArMath.zeroSeNulo(entrada.nitrogenioUrinaEstercoSoKgN());

        BigDecimal n2oNInsumos = fsn.add(fon).add(fcr.valor()).add(fsom).multiply(N2OArMath.EF1_INSUMOS_N);
        BigDecimal n2oNSolosOrganicos = areaSoloOrganico.multiply(fatorSoloOrganico);
        BigDecimal n2oNPastejo = fprpCpp.multiply(N2OArMath.EF3_CPP).add(fprpSo.multiply(N2OArMath.EF3_SO));
        BigDecimal n2oDireto = n2oNInsumos.add(n2oNSolosOrganicos).add(n2oNPastejo)
                .multiply(N2OArMath.CONVERSAO_N2O_N_PARA_N2O);

        BigDecimal nh3MineralComoN = nitrogenioDaAmonia(entrada.emissaoNh3MineralKg(), fsn, "mineral");
        BigDecimal noxMineralComoN = fsn.subtract(nh3MineralComoN).multiply(N2OArMath.EF_NOX_N);
        BigDecimal fracGasf = N2OArMath.dividirOuZero(nh3MineralComoN.add(noxMineralComoN), fsn);
        if (entrada.nitrogenioOrganicoAplicadoParaVolatilizacaoKgN() != null
                && entrada.nitrogenioOrganicoAplicadoParaVolatilizacaoKgN().compareTo(fon) != 0) {
            throw new IllegalArgumentException("O nitrogênio orgânico para volatilização deve ser igual ao total de nitrogênio das fontes orgânicas. Confira os dois campos ou deixe o campo opcional vazio.");
        }
        BigDecimal nh3OrganicoComoN = nitrogenioDaAmonia(entrada.emissaoNh3OrganicoVinhacaKg(), fon, "orgânico");
        BigDecimal noxOrganicoComoN = fon.subtract(nh3OrganicoComoN)
                .multiply(N2OArMath.EF_NOX_N);
        BigDecimal fracGasm = N2OArMath.dividirOuZero(nh3OrganicoComoN.add(noxOrganicoComoN), fon);
        BigDecimal fprpIndireto = entrada.nitrogenioPastejoIndiretoKgN() == null
                ? fprpCpp.add(fprpSo)
                : entrada.nitrogenioPastejoIndiretoKgN();

        BigDecimal nVolatilizadoMineral = nh3MineralComoN.add(noxMineralComoN);
        BigDecimal nVolatilizadoOrganico = nh3OrganicoComoN.add(noxOrganicoComoN);
        BigDecimal nVolatilizadoPastejo = fprpIndireto.multiply(N2OArMath.FRAC_GAS_PASTEJO);
        BigDecimal n2oNDeposicao = nVolatilizadoMineral.add(nVolatilizadoOrganico).add(nVolatilizadoPastejo)
                .multiply(N2OArMath.EF4_DEPOSICAO);
        BigDecimal n2oNLixiviacao = N2OArMath.zeroSeNulo(entrada.nitratoLixiviadoTotalKgNo3())
                .multiply(N2OArMath.CONVERSAO_NO3_PARA_N)
                .multiply(N2OArMath.EF5_LIXIVIACAO);
        BigDecimal n2oIndireto = n2oNDeposicao.add(n2oNLixiviacao)
                .multiply(N2OArMath.CONVERSAO_N2O_N_PARA_N2O);

        BigDecimal n2oTotal = n2oDireto.add(n2oIndireto);
        BigDecimal n2oHa = n2oTotal.divide(hectares, N2OArMath.SCALE, java.math.RoundingMode.HALF_UP);
        BigDecimal porTonelada = n2oHa.divide(produtividade, N2OArMath.SCALE, java.math.RoundingMode.HALF_UP);

        List<DetalheCalculoN2OAr> detalhes = List.of(
                new DetalheCalculoN2OAr(
                        "n2oDiretoKg",
                        N2OArMath.escala(n2oDireto),
                        Map.of(
                                "n2oNInsumosKg", N2OArMath.escala(n2oNInsumos),
                                "n2oNSolosOrganicosKg", N2OArMath.escala(n2oNSolosOrganicos),
                                "n2oNPastejoKg", N2OArMath.escala(n2oNPastejo),
                                "conversaoN2ONParaN2O", N2OArMath.escala(N2OArMath.CONVERSAO_N2O_N_PARA_N2O)
                        )
                ),
                new DetalheCalculoN2OAr(
                        "n2oIndiretoKg",
                        N2OArMath.escala(n2oIndireto),
                        Map.of(
                                "n2oNDeposicaoAtmosfericaKg", N2OArMath.escala(n2oNDeposicao),
                                "n2oNLixiviacaoEscoamentoKg", N2OArMath.escala(n2oNLixiviacao),
                                "fracGasf", N2OArMath.escala(fracGasf),
                                "fracGasm", N2OArMath.escala(fracGasm),
                                "nitrogenioVolatilizadoMineralKgN", N2OArMath.escala(nVolatilizadoMineral),
                                "nitrogenioVolatilizadoOrganicoKgN", N2OArMath.escala(nVolatilizadoOrganico),
                                "nitrogenioVolatilizadoPastejoKgN", N2OArMath.escala(nVolatilizadoPastejo),
                                "fatorNoxN", N2OArMath.EF_NOX_N,
                                "fracaoVolatilizacaoPastejo", N2OArMath.FRAC_GAS_PASTEJO,
                                "fatorLixiviacaoEf5", N2OArMath.EF5_LIXIVIACAO
                        )
                ),
                new DetalheCalculoN2OAr(
                        "n2oTotalKg",
                        N2OArMath.escala(n2oTotal),
                        Map.of(
                                "n2oDiretoKg", N2OArMath.escala(n2oDireto),
                                "n2oIndiretoKg", N2OArMath.escala(n2oIndireto),
                                "hectaresTalhao", N2OArMath.escala(hectares),
                                "produtividadeTonHa", N2OArMath.escala(produtividade)
                        )
                )
        );

        return new N2OArResultado(
                VERSAO,
                N2OArMath.escala(fsn),
                N2OArMath.escala(fon),
                N2OArMath.escala(fcr.valor()),
                fcr.origem(),
                N2OArMath.escala(fsom),
                N2OArMath.escala(n2oNInsumos),
                N2OArMath.escala(n2oNSolosOrganicos),
                N2OArMath.escala(fatorSoloOrganico),
                N2OArMath.escala(n2oNPastejo),
                N2OArMath.escala(n2oDireto),
                N2OArMath.escala(fracGasf),
                N2OArMath.escala(fracGasm),
                N2OArMath.escala(fprpIndireto),
                N2OArMath.escala(n2oNDeposicao),
                N2OArMath.escala(n2oNLixiviacao),
                N2OArMath.escala(n2oIndireto),
                N2OArMath.escala(n2oTotal),
                N2OArMath.escala(n2oHa),
                N2OArMath.escala(porTonelada),
                N2OArMath.escala(hectares),
                N2OArMath.escala(produtividade),
                detalhes,
                alertas(entrada, fcr, fprpIndireto)
        );
    }

    private BigDecimal nitrogenioDaAmonia(BigDecimal nh3, BigDecimal aplicado, String fonte) {
        BigDecimal nitrogenio = N2OArMath.zeroSeNulo(nh3).multiply(new BigDecimal("14"))
                .divide(new BigDecimal("17"), 12, java.math.RoundingMode.HALF_UP);
        // Componentes de NH3 vindos dos snapshots têm seis casas; tolera apenas essa resolução.
        if (nitrogenio.subtract(aplicado).compareTo(new BigDecimal("0.000001")) > 0
                || (aplicado.signum() == 0 && nitrogenio.signum() > 0)) {
            throw new IllegalArgumentException("A amônia informada contém mais nitrogênio que o total " + fonte
                    + " aplicado. Confira as massas e use kg NH₃ para amônia e kg N para nitrogênio, na mesma área.");
        }
        return nitrogenio.min(aplicado);
    }

    private ValorComOrigem nitrogenioResiduosCultura(EntradaN2OArRequest entrada) {
        if (entrada.nitrogenioResiduosCulturaKgN() != null) {
            return new ValorComOrigem(entrada.nitrogenioResiduosCulturaKgN(), "INFORMADO");
        }
        if (entrada.culturaFcr() == null || entrada.rendimentoFrescoKgHa() == null) {
            return new ValorComOrigem(N2OArMath.ZERO, "NAO_INFORMADO");
        }
        PerfilFcrCultura cultura = entrada.culturaFcr();
        BigDecimal fracaoMateriaSeca = entrada.fracaoMateriaSecaManual() == null
                || entrada.fracaoMateriaSecaManual().compareTo(N2OArMath.ZERO) == 0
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
        BigDecimal fracaoQueimada = N2OArMath.dividirOuZero(
                N2OArMath.zeroSeNulo(entrada.areaQueimadaHa()),
                entrada.hectaresProdutivos()
        );
        BigDecimal fatorCombustao = entrada.tipoResiduoQueimado() == null
                ? N2OArMath.ZERO
                : entrada.tipoResiduoQueimado().fatorCombustao();
        BigDecimal fracaoDisponivelAcimaSolo = N2OArMath.UM
                .subtract(N2OArMath.zeroSeNulo(entrada.fracaoResiduosRemovida()))
                .subtract(fracaoQueimada.multiply(fatorCombustao));
        BigDecimal nitrogenioAcimaSolo = biomassaResiduoAcimaSolo
                .multiply(cultura.getNitrogenioAcimaSolo())
                .multiply(fracaoDisponivelAcimaSolo);
        BigDecimal nitrogenioAbaixoSolo = biomassaAbaixoSolo.multiply(cultura.getNitrogenioAbaixoSolo());
        return new ValorComOrigem(nitrogenioAcimaSolo.add(nitrogenioAbaixoSolo), "FCR_DATA");
    }

    private BigDecimal fracaoAreaRenovada(EntradaN2OArRequest entrada) {
        if (entrada.fracaoAreaRenovadaAnualmente() == null) {
            return N2OArMath.UM;
        }
        return entrada.fracaoAreaRenovadaAnualmente();
    }

    private BigDecimal nitrogenioMineralizadoSolo(EntradaN2OArRequest entrada) {
        BigDecimal cn = entrada.relacaoCnMateriaOrganicaSolo();
        if (cn == null || cn.compareTo(N2OArMath.ZERO) == 0) {
            return N2OArMath.ZERO;
        }
        return N2OArMath.zeroSeNulo(entrada.perdaCarbonoSoloTC())
                .multiply(BigDecimal.ONE.divide(cn, 12, java.math.RoundingMode.HALF_UP))
                .multiply(new BigDecimal("1000"));
    }

    private void validarNaoNegativos(EntradaN2OArRequest entrada) {
        N2OArMath.exigirNaoNegativo(entrada.nitrogenioFertilizantesMineraisKgN(), "nitrogenioFertilizantesMineraisKgN");
        N2OArMath.exigirNaoNegativo(entrada.nitrogenioFontesOrganicasKgN(), "nitrogenioFontesOrganicasKgN");
        N2OArMath.exigirNaoNegativo(entrada.nitrogenioResiduosCulturaKgN(), "nitrogenioResiduosCulturaKgN");
        N2OArMath.exigirNaoNegativo(entrada.rendimentoFrescoKgHa(), "rendimentoFrescoKgHa");
        N2OArMath.exigirNaoNegativo(entrada.fracaoMateriaSecaManual(), "fracaoMateriaSecaManual");
        N2OArMath.exigirNaoNegativo(entrada.fracaoResiduosRemovida(), "fracaoResiduosRemovida");
        N2OArMath.exigirNaoNegativo(entrada.areaQueimadaHa(), "areaQueimadaHa");
        N2OArMath.exigirNaoNegativo(entrada.hectaresProdutivos(), "hectaresProdutivos");
        N2OArMath.exigirNaoNegativo(entrada.fracaoAreaRenovadaAnualmente(), "fracaoAreaRenovadaAnualmente");
        N2OArMath.exigirNaoNegativo(entrada.perdaCarbonoSoloTC(), "perdaCarbonoSoloTC");
        N2OArMath.exigirNaoNegativo(entrada.relacaoCnMateriaOrganicaSolo(), "relacaoCnMateriaOrganicaSolo");
        N2OArMath.exigirNaoNegativo(entrada.areaSoloOrganicoHa(), "areaSoloOrganicoHa");
        N2OArMath.exigirNaoNegativo(entrada.nitrogenioUrinaEstercoCppKgN(), "nitrogenioUrinaEstercoCppKgN");
        N2OArMath.exigirNaoNegativo(entrada.nitrogenioUrinaEstercoSoKgN(), "nitrogenioUrinaEstercoSoKgN");
        N2OArMath.exigirNaoNegativo(entrada.emissaoNh3MineralKg(), "emissaoNh3MineralKg");
        N2OArMath.exigirNaoNegativo(entrada.emissaoNh3OrganicoVinhacaKg(), "emissaoNh3OrganicoVinhacaKg");
        N2OArMath.exigirNaoNegativo(entrada.nitrogenioOrganicoAplicadoParaVolatilizacaoKgN(), "nitrogenioOrganicoAplicadoParaVolatilizacaoKgN");
        N2OArMath.exigirNaoNegativo(entrada.nitrogenioPastejoIndiretoKgN(), "nitrogenioPastejoIndiretoKgN");
        N2OArMath.exigirNaoNegativo(entrada.nitratoLixiviadoTotalKgNo3(), "nitratoLixiviadoTotalKgNo3");
    }

    private List<String> alertas(
            EntradaN2OArRequest entrada,
            ValorComOrigem fcr,
            BigDecimal fprpIndireto
    ) {
        List<String> alertas = new ArrayList<>();
        if ("NAO_INFORMADO".equals(fcr.origem())) {
            alertas.add("O nitrogênio dos resíduos da cultura ficou em zero. Confira esse resultado; você pode informar o nitrogênio em kg N ou completar os dados de resíduos da cultura (FCR).");
        }
        if (entrada.nitrogenioPastejoIndiretoKgN() == null
                && (N2OArMath.zeroSeNulo(entrada.nitrogenioUrinaEstercoCppKgN()).compareTo(N2OArMath.ZERO) > 0
                || N2OArMath.zeroSeNulo(entrada.nitrogenioUrinaEstercoSoKgN()).compareTo(N2OArMath.ZERO) > 0)) {
            alertas.add("O nitrogênio de pastejo usado na emissão indireta foi obtido pela soma das categorias CPP e SO da emissão direta. Confira se esses dados representam o pastejo informado.");
        }
        if (fprpIndireto.signum() > 0) {
            alertas.add("A deposição atmosférica do pastejo usa a fração padrão de volatilização de 0,21 do IPCC 2019 (Tabela 11.3), aplicada ao nitrogênio de urina e esterco informado.");
        }
        return alertas;
    }

    private record ValorComOrigem(BigDecimal valor, String origem) {
    }
}
