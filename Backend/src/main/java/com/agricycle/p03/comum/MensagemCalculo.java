package com.agricycle.p03.comum;

import com.fasterxml.jackson.core.JsonProcessingException;

/** Mantém orientações de domínio e traduz falhas técnicas na apresentação de cálculos. */
public final class MensagemCalculo {
    private MensagemCalculo() { }

    public static String de(Exception erro) {
        for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
            if (causa instanceof JsonProcessingException || causa instanceof NumberFormatException)
                return "Não conseguimos ler os dados deste cálculo. Confira os campos, os números e as opções selecionadas.";
        }
        if (erro instanceof ArithmeticException)
            return "Não foi possível calcular com estes valores. Confira as quantidades, as áreas e a produção antes de tentar novamente.";
        if ((erro instanceof ApiException || erro instanceof IllegalArgumentException)
                && erro.getMessage() != null && !erro.getMessage().isBlank()) return erro.getMessage();
        return "Não conseguimos concluir este cálculo agora. Tente novamente e, se o problema continuar, informe ao responsável pelo sistema qual cálculo você estava realizando.";
    }
}
