package com.agricycle.p03.emissoes.residuossolidos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record EntradaResiduosSolidosRequest(
        @NotBlank @Size(max = 200) String tipoResiduo,
        @NotNull @Positive BigDecimal quantidadeKgHa,
        @NotBlank @Size(max = 200) String tratamentoOuDestino,
        @Size(max = 2000) String observacoes
) {
}
