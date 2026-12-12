package com.agricycle.p03.trabalho;

import com.agricycle.p03.emissoes.IcvCalc;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import static org.assertj.core.api.Assertions.assertThat;

class IcvCalcCoberturaTest {
    @Test
    void cadaMotorRegistradoTemCenarioInclusiveOperacoesForaDoCicloAtivo() {
        assertThat(IcvCalc.motores()).containsExactlyInAnyOrderElementsOf(
                Arrays.stream(MotorCiclo.values()).map(Enum::name).toList());
    }
}
