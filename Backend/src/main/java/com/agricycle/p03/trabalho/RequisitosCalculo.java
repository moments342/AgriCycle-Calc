package com.agricycle.p03.trabalho;

import java.util.List;
import java.util.UUID;

/** Contrato de leitura versionado, independente das versões numéricas dos motores. */
public record RequisitosCalculo(UUID cicloId, UUID revisaoId, long cicloVersao, long revisaoVersao,
        int schemaVersao, String avaliacaoVersao, boolean somenteLeitura, String aviso, List<Calculo> calculos, List<OrientacaoDeclaracao> declaracoes) {
    static final String VERSAO = "requisitos-calculo-v3";

    public record Calculo(String motor, String nome, String finalidade, String cobertura, String aplicabilidade,
            String situacaoDados, String situacaoResultado, String motivo, List<String> dependencias,
            List<String> consumidores, List<Requisito> requisitos) { }

    public record OrientacaoDeclaracao(String tipo, String nome, String cobertura, String situacaoDados,
            String formaProjecao, String motivo, List<Requisito> requisitos) { }

    public record Requisito(String id, String codigo, String rotulo, String finalidade, String unidade,
            String baseTerritorial, String baseTemporal, String condicao, String situacao, String motivo,
            Origem origem, List<String> consumidores, Destino destino) {
        boolean pendente() { return "AUSENTE".equals(situacao) || "INVALIDO".equals(situacao); }
    }

    public record Origem(String tipo, String valor, String fonte) { }
    public record Destino(String secao, String campo, UUID etapaId, UUID entradaId, UUID talhaoId) { }

    static List<String> consumidores(MotorCiclo fornecedor) {
        return java.util.Arrays.stream(MotorCiclo.values()).filter(m -> m.dependencias().contains(fornecedor.name()))
                .map(Enum::name).toList();
    }
}
