package com.agricycle.p03.trabalho;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Registro único das versões e dependências usadas no Lote e na atualidade. */
enum MotorCiclo {
    AMONIA(com.agricycle.p03.emissoes.amonia.MotorAmoniaBr.VERSAO,
            AdaptadorAmoniaCiclo.VERSAO),
    NITRATE_LEACHING(com.agricycle.p03.emissoes.nitrateleaching.MotorNitrateLeaching.VERSAO,
            AdaptadorNitrogenioCiclo.VERSAO + "/" + AdaptadorNitrogenioCiclo.VERSAO_MAPEAMENTO),
    NO2(com.agricycle.p03.emissoes.no2.MotorNo2.VERSAO,
            AdaptadorNo2Ciclo.VERSAO + "/" + AdaptadorNitrogenioCiclo.VERSAO + "/" + AdaptadorNitrogenioCiclo.VERSAO_MAPEAMENTO, "AMONIA"),
    N2O_AR(com.agricycle.p03.emissoes.n2oar.MotorN2OAr.VERSAO,
            AdaptadorNitrogenioCiclo.VERSAO + "/" + AdaptadorNitrogenioCiclo.VERSAO_MAPEAMENTO, "AMONIA", "NITRATE_LEACHING"),
    BIOMASSA_QUEIMADA(com.agricycle.p03.emissoes.biomassaqueimada.MotorBiomassaQueimada.VERSAO,
            AdaptadorBiomassaQueimadaCiclo.VERSAO + "/" + AdaptadorBiomassaQueimadaCiclo.VERSAO_MAPEAMENTO),
    CARBON_UPTAKE(com.agricycle.p03.emissoes.carbonouptake.MotorCarbonUptake.VERSAO,
            AdaptadorCarbonUptakeCiclo.VERSAO),
    CO2_FOSSIL(com.agricycle.p03.emissoes.co2fossil.MotorCo2Fossil.VERSAO,
            AdaptadorCo2FossilCiclo.VERSAO),
    LUC_BRLUC(com.agricycle.p03.emissoes.lucbrluc.MotorLucBrluc.VERSAO,
            AdaptadorLucBrlucCiclo.VERSAO),
    FOSFORO_AGUA(com.agricycle.p03.emissoes.fosforoagua.MotorFosforoAgua.VERSAO,
            AdaptadorErosaoCiclo.VERSAO),
    METAIS_PESADOS(com.agricycle.p03.emissoes.metaispesados.MotorMetaisPesados.VERSAO,
            AdaptadorMetaisCiclo.VERSAO + "/" + AdaptadorErosaoCiclo.VERSAO),
    OPERACOES_AGRICOLAS(com.agricycle.p03.emissoes.operacoesagricolas.MotorOperacoesAgricolas.VERSAO,
            AdaptadorOperacoesCiclo.VERSAO + "/" + AdaptadorOperacoesCiclo.MAPEAMENTO),
    PESTICIDAS_PESTLCI(ExecucaoPestLciCiclo.VERSAO,
            ExecucaoPestLciCiclo.VERSAO + "/" + ExecucaoPestLciCiclo.MAPEAMENTO);

    static final String VERSAO_GRAFO = "consumidores-ciclo-v1";
    private final String versaoMotor;
    private final String versaoAdaptador;
    private final List<String> dependencias;

    MotorCiclo(String versaoMotor, String versaoAdaptador, String... dependencias) {
        this.versaoMotor = versaoMotor;
        this.versaoAdaptador = versaoAdaptador;
        this.dependencias = List.of(dependencias);
    }

    String nome() {
        return switch (this) {
            case AMONIA -> "Amônia"; case NITRATE_LEACHING -> "Lixiviação de nitrato"; case NO2 -> "NO₂"; case N2O_AR -> "N₂O no ar";
            case BIOMASSA_QUEIMADA -> "Queima de biomassa"; case CARBON_UPTAKE -> "Captura de carbono"; case CO2_FOSSIL -> "CO₂ fóssil";
            case LUC_BRLUC -> "Mudança de uso da terra"; case FOSFORO_AGUA -> "Fósforo na água"; case METAIS_PESADOS -> "Metais pesados";
            case OPERACOES_AGRICOLAS -> "Operações agrícolas"; case PESTICIDAS_PESTLCI -> "Pesticidas PestLCI";
        };
    }
    String versaoMotor() { return versaoMotor; }
    String versaoAdaptador() { return versaoAdaptador; }
    List<String> dependencias() { return dependencias; }
    static List<MotorCiclo> ativos() { return Arrays.stream(values()).filter(m -> m != OPERACOES_AGRICOLAS).toList(); }
    static List<String> codigos() { return ativos().stream().map(Enum::name).toList(); }

    static Map<String, List<String>> grafo() {
        Map<String, List<String>> grafo = new LinkedHashMap<>();
        for (var motor : ativos()) if (!motor.dependencias.isEmpty()) grafo.put(motor.name(), motor.dependencias);
        return Collections.unmodifiableMap(grafo);
    }
}
