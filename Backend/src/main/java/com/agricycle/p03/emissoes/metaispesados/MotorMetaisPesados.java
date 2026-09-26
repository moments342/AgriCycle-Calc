package com.agricycle.p03.emissoes.metaispesados;

import com.agricycle.p03.emissoes.territorializacao.CatalogoFatoresRegionais;
import com.agricycle.p03.emissoes.territorializacao.FatorRegional;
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
    private static final String FATORES_EROSAO = "FATORES_EROSAO";
    private static final String FATORES_EROSAO_REGIONAL = "FATORES_EROSAO_REGIONAL";

    private final CatalogoFatoresRegionais catalogoFatoresRegionais;

    public MotorMetaisPesados() {
        this(CatalogoFatoresRegionais.padrao());
    }

    MotorMetaisPesados(CatalogoFatoresRegionais catalogoFatoresRegionais) {
        this.catalogoFatoresRegionais = catalogoFatoresRegionais;
    }

    public MetaisPesadosResultado calcular(
            EntradaMetaisPesadosRequest entrada,
            BigDecimal hectaresTalhao,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha os teores e as quantidades necessários ao cálculo de metais pesados.");
        }
        BigDecimal hectares = MetaisPesadosMath.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BigDecimal produtividade = MetaisPesadosMath.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");
        validarNaoNegativos(entrada);

        FatoresErosao fatoresErosao = fatoresErosao(entrada);
        ValorComOrigem soloErodido = soloErodido(entrada, fatoresErosao);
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
                MetaisPesadosMath.escala(fatoresErosao.rErosividade()),
                MetaisPesadosMath.escala(fatoresErosao.kErodibilidade()),
                MetaisPesadosMath.escala(fatoresErosao.lsDeclividade()),
                MetaisPesadosMath.escala(fatoresErosao.c1FatorCultura()),
                MetaisPesadosMath.escala(fatoresErosao.c2FatorPreparoSolo()),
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

    private ValorComOrigem soloErodido(EntradaMetaisPesadosRequest entrada, FatoresErosao fatores) {
        if (entrada.soloErodidoMedidoKgHaAno() != null) {
            return new ValorComOrigem(entrada.soloErodidoMedidoKgHaAno(), "MEDIDO");
        }
        BigDecimal k = fatores.kErodibilidade();
        if (k.compareTo(MetaisPesadosMath.ZERO) == 0) {
            return new ValorComOrigem(MetaisPesadosMath.ZERO, fatores.origem());
        }
        BigDecimal fatorPratica = entrada.fatorPraticaConservacionista() == null
                ? MetaisPesadosMath.FATOR_PRATICA_CONSERVACIONISTA_PADRAO
                : entrada.fatorPraticaConservacionista();
        BigDecimal soloErodido = MetaisPesadosMath.MIL
                .multiply(fatores.rErosividade())
                .multiply(k)
                .multiply(fatores.lsDeclividade())
                .multiply(fatores.c1FatorCultura())
                .multiply(fatores.c2FatorPreparoSolo())
                .multiply(fatorPratica);
        return new ValorComOrigem(soloErodido, fatores.origem());
    }

    private FatoresErosao fatoresErosao(EntradaMetaisPesadosRequest entrada) {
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
        return new FatorResolvido(MetaisPesadosMath.ZERO, false);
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
            alertas.add("O solo erodido foi calculado como zero. Por isso, as emissões de metais por erosão para a água superficial também ficaram em zero. Confira a medição ou os fatores de erosão usados.");
        }
        if (rendimento.compareTo(MetaisPesadosMath.ZERO) == 0 && !ehZero(teorCrop)) {
            alertas.add("Há teores de metais na cultura, mas falta o rendimento de matéria seca. A retirada de metais pela colheita ficou em zero. Complete a matéria seca para representar a retirada pela colheita.");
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
