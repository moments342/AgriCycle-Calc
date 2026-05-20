package com.agricycle.p03.emissoes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public record PerguntaEmissao(
        String chave,
        String rotulo,
        String unidade,
        boolean obrigatoria,
        BigDecimal valorPadrao,
        String ajuda
) {

    static List<PerguntaEmissao> canaEssencial() {
        return List.of(
                new PerguntaEmissao("fertilizanteNitrogenadoKgHa", "Fertilizante nitrogenado aplicado", "kg/ha", true, null, "Informe a quantidade aplicada por hectare no talhao."),
                new PerguntaEmissao("vinhacaM3Ha", "Vinhaca aplicada", "m3/ha", false, BigDecimal.ZERO, "Use zero quando nao houve aplicacao."),
                new PerguntaEmissao("dieselLitros", "Diesel usado nas operacoes", "L", false, BigDecimal.ZERO, "Informe o volume total usado no talhao."),
                new PerguntaEmissao("defensivoKgHa", "Defensivos aplicados", "kg/ha", false, BigDecimal.ZERO, "Informe a massa aplicada por hectare."),
                new PerguntaEmissao("residuoBiomassaKgHa", "Residuos ou biomassa manejada", "kg/ha", false, BigDecimal.ZERO, "Informe a biomassa deixada, removida ou manejada no periodo.")
        );
    }

    static Optional<PerguntaEmissao> porChave(String chave) {
        return canaEssencial().stream().filter(pergunta -> pergunta.chave().equals(chave)).findFirst();
    }
}
