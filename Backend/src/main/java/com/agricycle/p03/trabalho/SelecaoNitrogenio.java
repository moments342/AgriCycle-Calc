package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Decisões externas já materializadas: não consulta o banco nem reavalia atualidade. */
record SelecaoNitrogenio(Map<MotorCiclo, Decisao> motores) {
    static final List<MotorCiclo> MOTORES = List.of(MotorCiclo.AMONIA, MotorCiclo.NO2,
            MotorCiclo.NITRATE_LEACHING, MotorCiclo.N2O_AR);

    SelecaoNitrogenio {
        if (!motores.keySet().equals(Set.copyOf(MOTORES)))
            throw new IllegalArgumentException("A seleção deve resolver os quatro cálculos da família de nitrogênio.");
        motores = Map.copyOf(motores);
    }

    sealed interface Decisao permits Calcular, Preservar {
        UUID snapshotId();
    }
    record Calcular(UUID snapshotId) implements Decisao {
        Calcular { Objects.requireNonNull(snapshotId, "Identidade reservada pelo Lote"); }
    }
    record Preservar(UUID snapshotId, JsonNode snapshot) implements Decisao {
        Preservar {
            if ((snapshotId == null) != (snapshot == null))
                throw new IllegalArgumentException("A referência preservada deve acompanhar seu Snapshot.");
            snapshot = snapshot == null ? null : snapshot.deepCopy();
        }
        @Override public JsonNode snapshot() { return snapshot == null ? null : snapshot.deepCopy(); }
    }

    boolean calcular(MotorCiclo motor) { return motores.get(motor) instanceof Calcular; }
    UUID snapshotId(MotorCiclo motor) { return motores.get(motor).snapshotId(); }
    JsonNode preservado(MotorCiclo motor) {
        return motores.get(motor) instanceof Preservar anterior ? anterior.snapshot() : null;
    }
}
