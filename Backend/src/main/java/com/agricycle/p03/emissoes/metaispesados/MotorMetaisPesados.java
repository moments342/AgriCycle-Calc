package com.agricycle.p03.emissoes.metaispesados;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class MotorMetaisPesados {

    public static final String VERSAO = "metais-pesados-salca-wfldb-br";
    private static final String PADRAO = "PADRAO_WFLDB_BR";
    private static final String MANUAL = "MANUAL";

    public MetaisPesadosResultado calcular(
            EntradaMetaisPesadosRequest entrada,
            BigDecimal hectaresTalhao,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Entrada de Metais Pesados nao foi informada.");
        }
        BigDecimal hectares = MetaisPesadosMath.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BigDecimal produtividade = MetaisPesadosMath.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");
        validarNaoNegativos(entrada);

        ValorComOrigem soloErodido = soloErodido(entrada);
        ValorComOrigem fatorAcumulacao = padraoQuandoNulo(
                entrada.fatorAcumulacao(),
                MetaisPesadosMath.FATOR_ACUMULACAO_PADRAO
        );
        ValorComOrigem fatorErosao = padraoQuandoNulo(
                entrada.fatorErosaoAteAgua(),
                MetaisPesadosMath.FATOR_EROSAO_ATE_AGUA_PADRAO
        );
        BigDecimal fatorPratica = entrada.fatorPraticaConservacionista() == null
                ? MetaisPesadosMath.FATOR_PRATICA_CONSERVACIONISTA_PADRAO
                : entrada.fatorPraticaConservacionista();

        MetaisPesadosValores erosaoMgHa = soloErodido.valor().compareTo(MetaisPesadosMath.ZERO) == 0
                ? MetaisPesadosMath.ZERO_VALORES
                : MetaisPesadosMath.multiplicar(
                MetaisPesadosMath.TEOR_SOLO_PADRAO_MG_KG,
                soloErodido.valor().multiply(fatorAcumulacao.valor()).multiply(fatorErosao.valor())
        );
        MetaisPesadosValores erosaoKgHa = mgParaKg(erosaoMgHa);
        MetaisPesadosValores erosaoKgTalhao = MetaisPesadosMath.multiplicar(erosaoKgHa, hectares);
        MetaisPesadosValores erosaoPorTonelada = MetaisPesadosMath.dividir(erosaoKgHa, produtividade);

        MetaisPesadosValores entradaMineral = MetaisPesadosMath.zeroSeNulo(entrada.entradaMineralMgHaAno());
        MetaisPesadosValores entradaManure = MetaisPesadosMath.zeroSeNulo(entrada.entradaManureMgHaAno());
        BigDecimal rendimento = MetaisPesadosMath.zeroSeNulo(entrada.rendimentoMateriaSecaKgHaAno());
        MetaisPesadosValores teorCrop = MetaisPesadosMath.zeroSeNulo(entrada.teorCropMgKgMateriaSeca());
        MetaisPesadosValores retiradaColheita = MetaisPesadosMath.multiplicar(teorCrop, rendimento);
        MetaisPesadosValores soloMgHa = MetaisPesadosMath.subtrair(
                MetaisPesadosMath.somar(entradaMineral, entradaManure),
                retiradaColheita
        );
        MetaisPesadosValores soloKgHa = mgParaKg(soloMgHa);
        MetaisPesadosValores soloKgTalhao = MetaisPesadosMath.multiplicar(soloKgHa, hectares);
        MetaisPesadosValores soloPorTonelada = MetaisPesadosMath.dividir(soloKgHa, produtividade);

        List<String> alertas = alertas(soloErodido.valor(), rendimento, teorCrop);
        List<DetalheCalculoMetaisPesados> detalhes = List.of(
                new DetalheCalculoMetaisPesados(
                        "erosaoAguaSuperficialKgHaAno",
                        MetaisPesadosMath.escala(erosaoKgHa),
                        Map.of(
                                "teorSoloMgKg", MetaisPesadosMath.escala(MetaisPesadosMath.TEOR_SOLO_PADRAO_MG_KG),
                                "soloErodidoKgHaAno", MetaisPesadosMath.escala(soloErodido.valor()),
                                "fatorAcumulacao", MetaisPesadosMath.escala(fatorAcumulacao.valor()),
                                "fatorErosaoAteAgua", MetaisPesadosMath.escala(fatorErosao.valor())
                        )
                ),
                new DetalheCalculoMetaisPesados(
                        "soloAgricolaKgHaAno",
                        MetaisPesadosMath.escala(soloKgHa),
                        Map.of(
                                "entradaMineralMgHaAno", MetaisPesadosMath.escala(entradaMineral),
                                "entradaManureMgHaAno", MetaisPesadosMath.escala(entradaManure),
                                "rendimentoMateriaSecaKgHaAno", MetaisPesadosMath.escala(rendimento),
                                "teorCropMgKgMateriaSeca", MetaisPesadosMath.escala(teorCrop)
                        )
                )
        );

        return new MetaisPesadosResultado(
                VERSAO,
                MetaisPesadosMath.escala(soloErodido.valor()),
                soloErodido.origem(),
                MetaisPesadosMath.escala(fatorAcumulacao.valor()),
                fatorAcumulacao.origem(),
                MetaisPesadosMath.escala(fatorErosao.valor()),
                fatorErosao.origem(),
                MetaisPesadosMath.escala(fatorPratica),
                MetaisPesadosMath.escala(MetaisPesadosMath.zeroSeNulo(entrada.rErosividade())),
                MetaisPesadosMath.escala(MetaisPesadosMath.zeroSeNulo(entrada.kErodibilidade())),
                MetaisPesadosMath.escala(MetaisPesadosMath.zeroSeNulo(entrada.lsDeclividade())),
                MetaisPesadosMath.escala(MetaisPesadosMath.zeroSeNulo(entrada.c1FatorCultura())),
                MetaisPesadosMath.escala(MetaisPesadosMath.zeroSeNulo(entrada.c2FatorPreparoSolo())),
                MetaisPesadosMath.escala(MetaisPesadosMath.TEOR_SOLO_PADRAO_MG_KG),
                MetaisPesadosMath.escala(erosaoMgHa),
                MetaisPesadosMath.escala(erosaoKgHa),
                MetaisPesadosMath.escala(erosaoKgTalhao),
                MetaisPesadosMath.escala(erosaoPorTonelada),
                MetaisPesadosMath.escala(entradaMineral),
                MetaisPesadosMath.escala(entradaManure),
                MetaisPesadosMath.escala(rendimento),
                MetaisPesadosMath.escala(teorCrop),
                textoOuNulo(entrada.origemTeorCrop()),
                MetaisPesadosMath.escala(retiradaColheita),
                MetaisPesadosMath.escala(soloMgHa),
                MetaisPesadosMath.escala(soloKgHa),
                MetaisPesadosMath.escala(soloKgTalhao),
                MetaisPesadosMath.escala(soloPorTonelada),
                detalhes,
                alertas
        );
    }

    private MetaisPesadosValores mgParaKg(MetaisPesadosValores valoresMg) {
        return MetaisPesadosMath.mapear(valoresMg, valor -> valor.divide(
                MetaisPesadosMath.UM_MILHAO,
                12,
                RoundingMode.HALF_UP
        ));
    }

    private void validarNaoNegativos(EntradaMetaisPesadosRequest entrada) {
        MetaisPesadosMath.exigirNaoNegativo(entrada.soloErodidoMedidoKgHaAno(), "soloErodidoMedidoKgHaAno");
        MetaisPesadosMath.exigirNaoNegativo(entrada.kErodibilidade(), "kErodibilidade");
        MetaisPesadosMath.exigirNaoNegativo(entrada.lsDeclividade(), "lsDeclividade");
        MetaisPesadosMath.exigirNaoNegativo(entrada.c1FatorCultura(), "c1FatorCultura");
        MetaisPesadosMath.exigirNaoNegativo(entrada.c2FatorPreparoSolo(), "c2FatorPreparoSolo");
        MetaisPesadosMath.exigirNaoNegativo(entrada.fatorPraticaConservacionista(), "fatorPraticaConservacionista");
        MetaisPesadosMath.exigirNaoNegativo(entrada.rErosividade(), "rErosividade");
        MetaisPesadosMath.exigirNaoNegativo(entrada.fatorAcumulacao(), "fatorAcumulacao");
        MetaisPesadosMath.exigirNaoNegativo(entrada.fatorErosaoAteAgua(), "fatorErosaoAteAgua");
        MetaisPesadosMath.exigirNaoNegativo(entrada.entradaMineralMgHaAno(), "entradaMineralMgHaAno");
        MetaisPesadosMath.exigirNaoNegativo(entrada.entradaManureMgHaAno(), "entradaManureMgHaAno");
        MetaisPesadosMath.exigirNaoNegativo(entrada.rendimentoMateriaSecaKgHaAno(), "rendimentoMateriaSecaKgHaAno");
        MetaisPesadosMath.exigirNaoNegativo(entrada.teorCropMgKgMateriaSeca(), "teorCropMgKgMateriaSeca");
    }

    private ValorComOrigem soloErodido(EntradaMetaisPesadosRequest entrada) {
        if (entrada.soloErodidoMedidoKgHaAno() != null) {
            return new ValorComOrigem(entrada.soloErodidoMedidoKgHaAno(), "MEDIDO");
        }
        BigDecimal k = MetaisPesadosMath.zeroSeNulo(entrada.kErodibilidade());
        if (k.compareTo(MetaisPesadosMath.ZERO) == 0) {
            return new ValorComOrigem(MetaisPesadosMath.ZERO, "FATORES_EROSAO");
        }
        BigDecimal fatorPratica = entrada.fatorPraticaConservacionista() == null
                ? MetaisPesadosMath.FATOR_PRATICA_CONSERVACIONISTA_PADRAO
                : entrada.fatorPraticaConservacionista();
        BigDecimal soloErodido = MetaisPesadosMath.MIL
                .multiply(MetaisPesadosMath.zeroSeNulo(entrada.rErosividade()))
                .multiply(k)
                .multiply(MetaisPesadosMath.zeroSeNulo(entrada.lsDeclividade()))
                .multiply(MetaisPesadosMath.zeroSeNulo(entrada.c1FatorCultura()))
                .multiply(MetaisPesadosMath.zeroSeNulo(entrada.c2FatorPreparoSolo()))
                .multiply(fatorPratica);
        return new ValorComOrigem(soloErodido, "FATORES_EROSAO");
    }

    private ValorComOrigem padraoQuandoNulo(BigDecimal valor, BigDecimal padrao) {
        if (valor == null) {
            return new ValorComOrigem(padrao, PADRAO);
        }
        return new ValorComOrigem(valor, MANUAL);
    }

    private List<String> alertas(BigDecimal soloErodido, BigDecimal rendimento, MetaisPesadosValores teorCrop) {
        List<String> alertas = new ArrayList<>();
        if (soloErodido.compareTo(MetaisPesadosMath.ZERO) == 0) {
            alertas.add("Solo erodido calculado como zero; emissoes por erosao para agua superficial ficam zeradas.");
        }
        if (rendimento.compareTo(MetaisPesadosMath.ZERO) == 0 && !ehZero(teorCrop)) {
            alertas.add("Teor de metais no crop informado sem rendimento de materia seca; retirada pela colheita ficou zerada.");
        }
        return alertas;
    }

    private boolean ehZero(MetaisPesadosValores valores) {
        return valores.cd().compareTo(MetaisPesadosMath.ZERO) == 0
                && valores.cu().compareTo(MetaisPesadosMath.ZERO) == 0
                && valores.pb().compareTo(MetaisPesadosMath.ZERO) == 0
                && valores.cr().compareTo(MetaisPesadosMath.ZERO) == 0
                && valores.hg().compareTo(MetaisPesadosMath.ZERO) == 0
                && valores.as().compareTo(MetaisPesadosMath.ZERO) == 0;
    }

    private String textoOuNulo(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    private record ValorComOrigem(BigDecimal valor, String origem) {
    }
}
