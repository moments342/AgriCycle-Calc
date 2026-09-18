package com.agricycle.p03.trabalho;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;

/** Uma única fonte editável de erosão por Ciclo, compartilhada por fósforo e metais. */
@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
public record ErosaoAgricola(ModoFonte modo, Dados consolidada, List<Recorte> recortes) {
    public record Recorte(UUID talhaoId, Dados dados) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Dados(Medida soloErodidoMedidoKgHaAno, Medida kErodibilidade, Medida lsDeclividade,
                        Medida c1FatorCultura, Medida c2FatorPreparoSolo, Medida fatorPraticaConservacionista,
                        Medida rErosividade, Medida teorFosforoTopsoilKgPKgSolo, Medida fatorEnriquecimentoFosforo,
                        Medida fracaoSoloErodidoChegaRio, Medida fatorAcumulacaoMetais, Medida fatorErosaoMetais,
                        Map<String, String> origens) { }

    void validarEstrutura() {
        exigir(modo != null && recortes != null && recortes.size() <= 1000, "Contexto de erosão ilegível.");
        exigir(modo == ModoFonte.CONSOLIDADA ? recortes.isEmpty() : consolidada == null,
                "A erosão deve ter uma única fonte: consolidada ou por Talhão.");
        if (consolidada != null) validarDados(consolidada);
        Set<UUID> ids = new java.util.HashSet<>();
        for (var recorte : recortes) {
            exigir(recorte != null && recorte.talhaoId() != null && ids.add(recorte.talhaoId()), "Recorte de erosão sem Talhão distinto.");
            if (recorte.dados() != null) validarDados(recorte.dados());
        }
    }

    private static void validarDados(Dados dados) {
        medidaOpcional(dados.soloErodidoMedidoKgHaAno(), Set.of("kg solo/ha/ano"));
        medidaOpcional(dados.kErodibilidade(), Set.of("t h/MJ/mm"));
        medidaOpcional(dados.rErosividade(), Set.of("MJ mm/ha/h/ano"));
        medidaOpcional(dados.teorFosforoTopsoilKgPKgSolo(), Set.of("kg P/kg solo"));
        for (var medida : new Medida[]{dados.lsDeclividade(), dados.c1FatorCultura(), dados.c2FatorPreparoSolo(),
                dados.fatorPraticaConservacionista(), dados.fatorEnriquecimentoFosforo(), dados.fracaoSoloErodidoChegaRio(),
                dados.fatorAcumulacaoMetais(), dados.fatorErosaoMetais()}) medidaOpcional(medida, Set.of("fracao"));
        if (dados.origens() != null) {
            exigir(dados.origens().size() <= 12 && !dados.origens().containsValue(null), "Origens de erosão ilegíveis.");
            dados.origens().forEach((campo, fonte) -> { texto(campo, 80); texto(fonte, 400); });
        }
    }
}
