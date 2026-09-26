package com.agricycle.p03.emissoes.biomassaqueimada;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Component
public class MotorBiomassaQueimada {

    public static final String VERSAO = "biomassa-queimada-ipcc-2006-2019";

    public BiomassaQueimadaResultado calcular(
            EntradaBiomassaQueimadaRequest entrada,
            BigDecimal hectaresTalhao,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha a ocorrência de queima de biomassa antes de calcular.");
        }
        BigDecimal hectares = BiomassaQueimadaMath.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BiomassaQueimadaMath.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");
        BigDecimal areaQueimada = BiomassaQueimadaMath.exigirPositivo(entrada.areaQueimadaHa(), "areaQueimadaHa");
        if (areaQueimada.compareTo(hectares) > 0) {
            throw new IllegalArgumentException("A área queimada não pode superar a área do Talhão. Confira as áreas informadas.");
        }
        BigDecimal massaCombustivel = BiomassaQueimadaMath.exigirPositivo(entrada.massaCombustivelKgHa(), "massaCombustivelKgHa");
        TipoResiduoBiomassa tipoResiduo = exigirTipoResiduo(entrada.tipoResiduo());
        CategoriaFatorEmissaoBiomassa categoria = exigirCategoria(entrada.categoriaFatorEmissao());

        BigDecimal fatorCombustao = tipoResiduo.fatorCombustao();
        BigDecimal massaQueimada = areaQueimada.multiply(massaCombustivel).multiply(fatorCombustao);

        Fonte fonteCo2 = calcularFonte("CO2", massaQueimada, categoria.co2GKg(), true);
        Fonte fonteCo = calcularFonte("CO", massaQueimada, categoria.coGKg(), false);
        Fonte fonteCh4 = calcularFonte("CH4", massaQueimada, categoria.ch4GKg(), false);
        Fonte fonteN2o = calcularFonte("N2O", massaQueimada, categoria.n2oGKg(), false);
        Fonte fonteNox = calcularFonte("NOx", massaQueimada, categoria.noxGKg(), false);

        return new BiomassaQueimadaResultado(
                VERSAO,
                BiomassaQueimadaMath.escala(areaQueimada),
                BiomassaQueimadaMath.escala(massaCombustivel),
                tipoResiduo,
                tipoResiduo.rotulo(),
                categoria,
                categoria.rotulo(),
                BiomassaQueimadaMath.escala(fatorCombustao),
                new BiomassaQueimadaFatoresEmissao(
                        BiomassaQueimadaMath.escala(categoria.co2GKg()),
                        BiomassaQueimadaMath.escala(categoria.coGKg()),
                        BiomassaQueimadaMath.escala(categoria.ch4GKg()),
                        BiomassaQueimadaMath.escala(categoria.n2oGKg()),
                        BiomassaQueimadaMath.escala(categoria.noxGKg())
                ),
                BiomassaQueimadaMath.escala(massaQueimada),
                new BiomassaQueimadaEmissoes(
                        fonteCo2.emissaoKgEscalada(),
                        fonteCo.emissaoKgEscalada(),
                        fonteCh4.emissaoKgEscalada(),
                        fonteN2o.emissaoKgEscalada(),
                        fonteNox.emissaoKgEscalada()
                ),
                List.of(
                        fonteCo2.toDetalhe(),
                        fonteCo.toDetalhe(),
                        fonteCh4.toDetalhe(),
                        fonteN2o.toDetalhe(),
                        fonteNox.toDetalhe()
                ),
                List.of(
                        "CO2 biogenico zerado para residuos agricolas conforme formula ativa G212.",
                        "A queima calcula NOx. Na referência de inventário, a linha que reúne esse resultado é apresentada como NO2. Considere essa diferença de identificação ao interpretar o total."
                )
        );
    }

    private TipoResiduoBiomassa exigirTipoResiduo(TipoResiduoBiomassa tipoResiduo) {
        if (tipoResiduo == null) {
            throw new IllegalArgumentException("Selecione o tipo de resíduo da queima de biomassa.");
        }
        return tipoResiduo;
    }

    private CategoriaFatorEmissaoBiomassa exigirCategoria(CategoriaFatorEmissaoBiomassa categoria) {
        if (categoria == null) {
            throw new IllegalArgumentException("Selecione a categoria dos fatores de emissão da queima de biomassa.");
        }
        return categoria;
    }

    private Fonte calcularFonte(String gas, BigDecimal massaQueimadaKg, BigDecimal fatorEmissaoGKg, boolean zerarEmissao) {
        BigDecimal emissaoKg = zerarEmissao
                ? BigDecimal.ZERO
                : massaQueimadaKg.multiply(fatorEmissaoGKg).multiply(BiomassaQueimadaMath.GRAMAS_PARA_KG);
        return new Fonte(gas, massaQueimadaKg, fatorEmissaoGKg, emissaoKg);
    }

    private record Fonte(
            String gas,
            BigDecimal massaQueimadaKg,
            BigDecimal fatorEmissaoGKg,
            BigDecimal emissaoKg
    ) {
        BigDecimal emissaoKgEscalada() {
            return BiomassaQueimadaMath.escala(emissaoKg);
        }

        DetalheCalculoBiomassaQueimada toDetalhe() {
            return new DetalheCalculoBiomassaQueimada(
                    gas,
                    emissaoKgEscalada(),
                    Map.of(
                            "massaQueimadaKg", BiomassaQueimadaMath.escala(massaQueimadaKg),
                            "fatorEmissaoGKg", BiomassaQueimadaMath.escala(fatorEmissaoGKg),
                            "conversaoGParaKg", BiomassaQueimadaMath.escala(BiomassaQueimadaMath.GRAMAS_PARA_KG)
                    )
            );
        }
    }
}
