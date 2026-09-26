package com.agricycle.p03.emissoes.fosforoagua;

import com.agricycle.p03.emissoes.territorializacao.CatalogoFatoresRegionais;
import com.agricycle.p03.emissoes.territorializacao.FatorRegional;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Component
public class MotorFosforoAgua {

    public static final String VERSAO = "fosforo-agua-wfldb-br";
    private static final String PADRAO = "PADRAO_WFLDB_BR";
    private static final String MANUAL = "MANUAL";
    private static final String FATORES_EROSAO = "FATORES_EROSAO";
    private static final String FATORES_EROSAO_REGIONAL = "FATORES_EROSAO_REGIONAL";

    private final CatalogoFatoresRegionais catalogoFatoresRegionais;

    public MotorFosforoAgua() {
        this(CatalogoFatoresRegionais.padrao());
    }

    MotorFosforoAgua(CatalogoFatoresRegionais catalogoFatoresRegionais) {
        this.catalogoFatoresRegionais = catalogoFatoresRegionais;
    }

    public FosforoAguaResultado calcular(
            EntradaFosforoAguaRequest entrada,
            BigDecimal hectaresTalhao,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha os dados de erosão e fósforo antes de calcular.");
        }
        BigDecimal hectares = FosforoAguaMath.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BigDecimal produtividade = FosforoAguaMath.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");

        validarNaoNegativos(entrada);

        FatoresErosao fatoresErosao = fatoresErosao(entrada);
        ValorComOrigem soloErodido = soloErodido(entrada, fatoresErosao);
        ValorComOrigem teorFosforo = padraoQuandoNulo(
                entrada.teorFosforoTopsoilKgPKgSolo(),
                FosforoAguaMath.TEOR_FOSFORO_TOPSOIL_PADRAO
        );
        ValorComOrigem fatorEnriquecimento = padraoQuandoNulo(
                entrada.fatorEnriquecimentoFosforo(),
                FosforoAguaMath.FATOR_ENRIQUECIMENTO_FOSFORO_PADRAO
        );
        ValorComOrigem fracaoChegaRio = padraoQuandoNulo(
                entrada.fracaoSoloErodidoChegaRio(),
                FosforoAguaMath.FRACAO_SOLO_ERODIDO_CHEGA_RIO_PADRAO
        );
        BigDecimal fatorPratica = entrada.fatorPraticaConservacionista() == null
                ? FosforoAguaMath.FATOR_PRATICA_CONSERVACIONISTA_PADRAO
                : entrada.fatorPraticaConservacionista();

        BigDecimal fosforoAguaHa = soloErodido.valor()
                .multiply(teorFosforo.valor())
                .multiply(fatorEnriquecimento.valor())
                .multiply(fracaoChegaRio.valor());
        BigDecimal fosforoAguaTalhao = fosforoAguaHa.multiply(hectares);
        BigDecimal porTonelada = fosforoAguaHa.divide(produtividade, FosforoAguaMath.SCALE, RoundingMode.HALF_UP);

        List<String> alertas = soloErodido.valor().compareTo(FosforoAguaMath.ZERO) == 0
                ? List.of("Solo erodido calculado como zero; verifique solo medido ou fatores de erosao.")
                : List.of();
        DetalheCalculoFosforoAgua detalhe = new DetalheCalculoFosforoAgua(
                "fosforoAguaKgPHaAno",
                FosforoAguaMath.escala(fosforoAguaHa),
                Map.of(
                        "soloErodidoKgHaAno", FosforoAguaMath.escala(soloErodido.valor()),
                        "teorFosforoTopsoilKgPKgSolo", FosforoAguaMath.escala(teorFosforo.valor()),
                        "fatorEnriquecimentoFosforo", FosforoAguaMath.escala(fatorEnriquecimento.valor()),
                        "fracaoSoloErodidoChegaRio", FosforoAguaMath.escala(fracaoChegaRio.valor())
                )
        );

        return new FosforoAguaResultado(
                VERSAO,
                FosforoAguaMath.escala(soloErodido.valor()),
                soloErodido.origem(),
                FosforoAguaMath.escala(teorFosforo.valor()),
                teorFosforo.origem(),
                FosforoAguaMath.escala(fatorEnriquecimento.valor()),
                fatorEnriquecimento.origem(),
                FosforoAguaMath.escala(fracaoChegaRio.valor()),
                fracaoChegaRio.origem(),
                FosforoAguaMath.escala(fatoresErosao.kErodibilidade()),
                FosforoAguaMath.escala(fatoresErosao.lsDeclividade()),
                FosforoAguaMath.escala(fatoresErosao.c1FatorCultura()),
                FosforoAguaMath.escala(fatoresErosao.c2FatorPreparoSolo()),
                FosforoAguaMath.escala(fatorPratica),
                FosforoAguaMath.escala(fatoresErosao.rErosividade()),
                FosforoAguaMath.escala(fosforoAguaHa),
                FosforoAguaMath.escala(fosforoAguaTalhao),
                FosforoAguaMath.escala(porTonelada),
                List.of(detalhe),
                alertas
        );
    }

    private void validarNaoNegativos(EntradaFosforoAguaRequest entrada) {
        FosforoAguaMath.exigirNaoNegativo(entrada.soloErodidoMedidoKgHaAno(), "soloErodidoMedidoKgHaAno");
        FosforoAguaMath.exigirNaoNegativo(entrada.teorFosforoTopsoilKgPKgSolo(), "teorFosforoTopsoilKgPKgSolo");
        FosforoAguaMath.exigirNaoNegativo(entrada.fatorEnriquecimentoFosforo(), "fatorEnriquecimentoFosforo");
        FosforoAguaMath.exigirNaoNegativo(entrada.fracaoSoloErodidoChegaRio(), "fracaoSoloErodidoChegaRio");
        FosforoAguaMath.exigirNaoNegativo(entrada.kErodibilidade(), "kErodibilidade");
        FosforoAguaMath.exigirNaoNegativo(entrada.lsDeclividade(), "lsDeclividade");
        FosforoAguaMath.exigirNaoNegativo(entrada.c1FatorCultura(), "c1FatorCultura");
        FosforoAguaMath.exigirNaoNegativo(entrada.c2FatorPreparoSolo(), "c2FatorPreparoSolo");
        FosforoAguaMath.exigirNaoNegativo(entrada.fatorPraticaConservacionista(), "fatorPraticaConservacionista");
        FosforoAguaMath.exigirNaoNegativo(entrada.rErosividade(), "rErosividade");
    }

    private ValorComOrigem soloErodido(EntradaFosforoAguaRequest entrada, FatoresErosao fatores) {
        if (entrada.soloErodidoMedidoKgHaAno() != null) {
            return new ValorComOrigem(entrada.soloErodidoMedidoKgHaAno(), "MEDIDO");
        }
        BigDecimal k = fatores.kErodibilidade();
        if (k.compareTo(FosforoAguaMath.ZERO) == 0) {
            return new ValorComOrigem(FosforoAguaMath.ZERO, fatores.origem());
        }
        BigDecimal fatorPratica = entrada.fatorPraticaConservacionista() == null
                ? FosforoAguaMath.FATOR_PRATICA_CONSERVACIONISTA_PADRAO
                : entrada.fatorPraticaConservacionista();
        BigDecimal soloErodido = FosforoAguaMath.MIL
                .multiply(fatores.rErosividade())
                .multiply(k)
                .multiply(fatores.lsDeclividade())
                .multiply(fatores.c1FatorCultura())
                .multiply(fatores.c2FatorPreparoSolo())
                .multiply(fatorPratica);
        return new ValorComOrigem(soloErodido, fatores.origem());
    }

    private FatoresErosao fatoresErosao(EntradaFosforoAguaRequest entrada) {
        FatorResolvido k = fator(entrada.kErodibilidade(), entrada.unidadeTerritorialRegional(), FatorRegional.ERODIBILITY_FACTOR);
        FatorResolvido ls = fator(entrada.lsDeclividade(), entrada.unidadeTerritorialRegional(), FatorRegional.SLOPE_FACTOR);
        FatorResolvido c1 = fator(entrada.c1FatorCultura(), entrada.unidadeTerritorialRegional(), FatorRegional.CROP_FACTOR);
        FatorResolvido c2 = fator(entrada.c2FatorPreparoSolo(), entrada.unidadeTerritorialRegional(), FatorRegional.TILLAGE_FACTOR);
        FatorResolvido r = fator(entrada.rErosividade(), entrada.unidadeTerritorialRegional(), FatorRegional.EROSIVITY_FACTOR);
        boolean usaRegional = k.regional() || ls.regional() || c1.regional() || c2.regional() || r.regional();
        return new FatoresErosao(
                k.valor(),
                ls.valor(),
                c1.valor(),
                c2.valor(),
                r.valor(),
                usaRegional ? FATORES_EROSAO_REGIONAL : FATORES_EROSAO
        );
    }

    private FatorResolvido fator(BigDecimal manual, String unidadeTerritorial, FatorRegional fator) {
        if (manual != null) {
            return new FatorResolvido(manual, false);
        }
        if (temUnidadeRegional(unidadeTerritorial)) {
            return new FatorResolvido(catalogoFatoresRegionais.exigirFator(unidadeTerritorial, fator), true);
        }
        return new FatorResolvido(FosforoAguaMath.ZERO, false);
    }

    private ValorComOrigem padraoQuandoNulo(BigDecimal valor, BigDecimal padrao) {
        if (valor == null) {
            return new ValorComOrigem(padrao, PADRAO);
        }
        return new ValorComOrigem(valor, MANUAL);
    }

    private record ValorComOrigem(BigDecimal valor, String origem) {
    }

    private record FatoresErosao(
            BigDecimal kErodibilidade,
            BigDecimal lsDeclividade,
            BigDecimal c1FatorCultura,
            BigDecimal c2FatorPreparoSolo,
            BigDecimal rErosividade,
            String origem
    ) {
    }

    private record FatorResolvido(BigDecimal valor, boolean regional) {
    }

    private boolean temUnidadeRegional(String unidadeTerritorial) {
        return unidadeTerritorial != null
                && !unidadeTerritorial.isBlank()
                && !"[Select]".equalsIgnoreCase(unidadeTerritorial.trim());
    }
}
