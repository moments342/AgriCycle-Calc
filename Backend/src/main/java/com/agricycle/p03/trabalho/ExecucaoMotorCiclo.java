package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;

/** Resultado de uma tentativa, preservando diagnóstico sem publicar contribuição inválida. */
record ExecucaoMotorCiclo(String motor, String versaoMotor, ObjectNode adaptacao,
                          List<ObjectNode> subexecucoes, Object resultado, String erro, boolean invocacaoReal) {
    static ExecucaoMotorCiclo pendente(String motor, String versao, String motivo) {
        return new ExecucaoMotorCiclo(motor, versao, null, List.of(), null, motivo, false);
    }
}
