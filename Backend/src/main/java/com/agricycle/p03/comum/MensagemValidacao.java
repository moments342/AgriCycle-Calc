package com.agricycle.p03.comum;

import jakarta.validation.ConstraintViolation;
import org.springframework.validation.FieldError;
import java.util.Map;

/** Rótulos de formulário e limites da própria regra de validação. */
final class MensagemValidacao {
    static String descrever(FieldError erro) {
        if (erro.getField().matches(".*([vV]ers(?:ao|oes)|chaveIdempotente|sessaoEdicao|comparacao).*"))
            return "Não foi possível confirmar os dados desta tentativa. Confira a versão salva antes de tentar novamente.";
        Map<String, Object> limites = erro.contains(ConstraintViolation.class)
                ? erro.unwrap(ConstraintViolation.class).getConstraintDescriptor().getAttributes() : Map.of();
        String orientacao = switch (erro.getCode() == null ? "" : erro.getCode()) {
            case "NotNull", "NotBlank", "NotEmpty" -> "preencha este campo para continuar.";
            case "Email" -> "informe um endereço válido, como nome@exemplo.com.";
            case "Size" -> tamanho(erro, limites);
            case "Positive" -> "informe um valor maior que zero.";
            case "PositiveOrZero" -> "informe zero ou um valor positivo.";
            case "Min", "DecimalMin" -> "informe um valor " + (Boolean.FALSE.equals(limites.get("inclusive")) ? "maior que " : "maior ou igual a ") + limites.getOrDefault("value", 0) + ".";
            case "Max", "DecimalMax" -> "informe um valor " + (Boolean.FALSE.equals(limites.get("inclusive")) ? "menor que " : "menor ou igual a ") + limites.getOrDefault("value", "o limite indicado") + ".";
            case "Digits" -> "use até " + limites.getOrDefault("integer", "os") + " dígitos antes da vírgula e " + limites.getOrDefault("fraction", "as") + " casas decimais.";
            case "Pattern" -> "confira o formato e a quantidade de casas decimais permitida no formulário.";
            default -> "confira o valor informado antes de continuar.";
        };
        return RotulosCampos.nome(erro.getField()) + ": " + orientacao;
    }

    private static String tamanho(FieldError erro, Map<String, Object> limites) {
        boolean lista = erro.getRejectedValue() instanceof java.util.Collection<?> || erro.getRejectedValue() instanceof Map<?, ?>;
        String unidade = lista ? " itens" : " caracteres";
        int minimo = ((Number) limites.getOrDefault("min", 0)).intValue();
        int maximo = ((Number) limites.getOrDefault("max", Integer.MAX_VALUE)).intValue();
        if (minimo > 0 && maximo < Integer.MAX_VALUE) return "use de " + minimo + " a " + maximo + unidade + ".";
        if (minimo > 0) return "use pelo menos " + minimo + unidade + ".";
        return "use no máximo " + maximo + unidade + ".";
    }
}
