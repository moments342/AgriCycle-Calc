package com.agricycle.p03.fertilizantes;

import com.agricycle.p03.comum.RotulosCampos;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class NormalizadorNutrientesFertilizante {

    private final CatalogoComposicaoFertilizantes catalogo;

    public NormalizadorNutrientesFertilizante(CatalogoComposicaoFertilizantes catalogo) {
        this.catalogo = catalogo;
    }

    public NutrientesFertilizanteResultado normalizar(AplicacaoFertilizante aplicacao) {
        if (aplicacao == null) {
            throw new IllegalArgumentException("Preencha os dados da aplicação de fertilizante antes de continuar.");
        }
        validarQuantidade(aplicacao.quantidadeKgHa());

        var composicaoCatalogada = catalogo.buscar(aplicacao.fertilizante());
        ComposicaoFertilizante composicao = composicaoCatalogada
                .orElseGet(() -> composicaoManual(aplicacao));
        OrigemComposicaoFertilizante origem = composicaoCatalogada.isPresent()
                ? OrigemComposicaoFertilizante.CATALOGO
                : OrigemComposicaoFertilizante.COMPOSICAO_MANUAL;

        return new NutrientesFertilizanteResultado(
                aplicacao.fertilizante(),
                composicao.nome(),
                aplicacao.quantidadeKgHa(),
                composicao.fracaoNitrogenio(),
                composicao.fracaoP2o5(),
                composicao.fracaoK2o(),
                aplicacao.quantidadeKgHa().multiply(composicao.fracaoNitrogenio()),
                aplicacao.quantidadeKgHa().multiply(composicao.fracaoP2o5()),
                aplicacao.quantidadeKgHa().multiply(composicao.fracaoK2o()),
                composicao.fonte(),
                origem
        );
    }

    private ComposicaoFertilizante composicaoManual(AplicacaoFertilizante aplicacao) {
        if (aplicacao.fracaoNitrogenioCustomizada() == null
                || aplicacao.fracaoP2o5Customizada() == null
                || aplicacao.fracaoK2oCustomizada() == null) {
            throw new IllegalArgumentException("Este fertilizante não está no catálogo. Informe sua composição de N, P2O5 e K2O manualmente.");
        }
        validarFracao(aplicacao.fracaoNitrogenioCustomizada(), "fracaoNitrogenioCustomizada");
        validarFracao(aplicacao.fracaoP2o5Customizada(), "fracaoP2o5Customizada");
        validarFracao(aplicacao.fracaoK2oCustomizada(), "fracaoK2oCustomizada");
        return new ComposicaoFertilizante(
                aplicacao.fertilizante(),
                aplicacao.fracaoNitrogenioCustomizada(),
                aplicacao.fracaoP2o5Customizada(),
                aplicacao.fracaoK2oCustomizada(),
                "Composicao manual"
        );
    }

    private void validarQuantidade(BigDecimal quantidade) {
        if (quantidade == null || quantidade.signum() < 0) {
            throw new IllegalArgumentException("Quantidade (kg/ha): informe zero ou um valor positivo.");
        }
    }

    private void validarFracao(BigDecimal fracao, String campo) {
        if (fracao.signum() < 0 || fracao.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + " deve estar entre 0 e 1.");
        }
    }
}
