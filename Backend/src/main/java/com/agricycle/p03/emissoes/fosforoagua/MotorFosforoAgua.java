package com.agricycle.p03.emissoes.fosforoagua;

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

    public FosforoAguaResultado calcular(
            EntradaFosforoAguaRequest entrada,
            BigDecimal hectaresTalhao,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Entrada de Fosforo agua nao foi informada.");
        }
        BigDecimal hectares = FosforoAguaMath.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BigDecimal produtividade = FosforoAguaMath.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");

        validarNaoNegativos(entrada);

        ValorComOrigem soloErodido = soloErodido(entrada);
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
                FosforoAguaMath.escala(FosforoAguaMath.zeroSeNulo(entrada.kErodibilidade())),
                FosforoAguaMath.escala(FosforoAguaMath.zeroSeNulo(entrada.lsDeclividade())),
                FosforoAguaMath.escala(FosforoAguaMath.zeroSeNulo(entrada.c1FatorCultura())),
                FosforoAguaMath.escala(FosforoAguaMath.zeroSeNulo(entrada.c2FatorPreparoSolo())),
                FosforoAguaMath.escala(fatorPratica),
                FosforoAguaMath.escala(FosforoAguaMath.zeroSeNulo(entrada.rErosividade())),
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

    private ValorComOrigem soloErodido(EntradaFosforoAguaRequest entrada) {
        if (entrada.soloErodidoMedidoKgHaAno() != null) {
            return new ValorComOrigem(entrada.soloErodidoMedidoKgHaAno(), "MEDIDO");
        }
        BigDecimal k = FosforoAguaMath.zeroSeNulo(entrada.kErodibilidade());
        if (k.compareTo(FosforoAguaMath.ZERO) == 0) {
            return new ValorComOrigem(FosforoAguaMath.ZERO, "FATORES_EROSAO");
        }
        BigDecimal fatorPratica = entrada.fatorPraticaConservacionista() == null
                ? FosforoAguaMath.FATOR_PRATICA_CONSERVACIONISTA_PADRAO
                : entrada.fatorPraticaConservacionista();
        BigDecimal soloErodido = FosforoAguaMath.MIL
                .multiply(FosforoAguaMath.zeroSeNulo(entrada.rErosividade()))
                .multiply(k)
                .multiply(FosforoAguaMath.zeroSeNulo(entrada.lsDeclividade()))
                .multiply(FosforoAguaMath.zeroSeNulo(entrada.c1FatorCultura()))
                .multiply(FosforoAguaMath.zeroSeNulo(entrada.c2FatorPreparoSolo()))
                .multiply(fatorPratica);
        return new ValorComOrigem(soloErodido, "FATORES_EROSAO");
    }

    private ValorComOrigem padraoQuandoNulo(BigDecimal valor, BigDecimal padrao) {
        if (valor == null) {
            return new ValorComOrigem(padrao, PADRAO);
        }
        return new ValorComOrigem(valor, MANUAL);
    }

    private record ValorComOrigem(BigDecimal valor, String origem) {
    }
}
