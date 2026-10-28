package com.agricycle.p03.trabalho;

import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.no2.No2Resultado;
import com.agricycle.p03.emissoes.n2oar.N2OArResultado;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.UUID;

/** Desfechos científicos completos; projeção, autoria e gravação pertencem ao Lote. */
record EntregaNitrogenio(List<Desfecho> desfechos, Parcela<No2Resultado> no2,
                         Parcela<N2OArResultado> n2o, String motivoSemTentativa) {
    EntregaNitrogenio { desfechos = List.copyOf(desfechos); }

    boolean temTentativa() { return desfechos.stream().anyMatch(d -> !(d instanceof SemTentativa)); }

    // Uma tentativa com erro conserva a referência, mesmo sem resultado para compor totais.
    record Parcela<T>(UUID snapshotId, T resultado) { }

    sealed interface Desfecho permits TentativaAmonia, TentativaCalculada, SemTentativa {
        MotorCiclo motor();
        String erro();
        ArrayNode dependencias();
    }

    record TentativaAmonia(UUID snapshotId, AdaptadorAmoniaCiclo.Adaptacao adaptacao,
                           AmoniaResultado resultado, String erro,
                           List<ExecucaoAmoniaCiclo.Subexecucao> subexecucoes,
                           ArrayNode dependencias) implements Desfecho {
        TentativaAmonia {
            subexecucoes = List.copyOf(subexecucoes);
            dependencias = dependencias.deepCopy();
        }
        @Override public MotorCiclo motor() { return MotorCiclo.AMONIA; }
        @Override public ArrayNode dependencias() { return dependencias.deepCopy(); }
    }

    record TentativaCalculada(MotorCiclo motor, UUID snapshotId, String versaoMotor,
                              ObjectNode adaptacao, Object resultado, String erro,
                              List<ObjectNode> subexecucoes, ArrayNode dependencias) implements Desfecho {
        TentativaCalculada {
            adaptacao = adaptacao == null ? null : adaptacao.deepCopy();
            subexecucoes = copiar(subexecucoes);
            dependencias = dependencias.deepCopy();
        }
        @Override public ObjectNode adaptacao() { return adaptacao == null ? null : adaptacao.deepCopy(); }
        @Override public List<ObjectNode> subexecucoes() { return copiar(subexecucoes); }
        @Override public ArrayNode dependencias() { return dependencias.deepCopy(); }
    }

    record SemTentativa(MotorCiclo motor, String erro, ArrayNode dependencias) implements Desfecho {
        SemTentativa { dependencias = dependencias.deepCopy(); }
        @Override public ArrayNode dependencias() { return dependencias.deepCopy(); }
    }

    private static List<ObjectNode> copiar(List<ObjectNode> valores) {
        return valores.stream().map(ObjectNode::deepCopy).toList();
    }
}
