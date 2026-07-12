package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CalculadoraAlocacaoCulturas {

    private static final BigDecimal DIAS_ANO = new BigDecimal("365");

    public ResultadoAlocacaoCulturas calcular(SistemaAlocacaoCulturasRequest sistema) {
        if (sistema == null) {
            throw new IllegalArgumentException("Sistema de alocacao nao foi informado.");
        }
        BigDecimal diasTotais = diasTotais(sistema);
        BigDecimal anosTotais = diasTotais.divide(DIAS_ANO, OperacoesAgricolasMath.SCALE, RoundingMode.HALF_UP);
        List<LinhaAlocacaoCulturaRequest> linhas = sistema.culturas() == null ? List.of() : sistema.culturas();
        if (linhas.isEmpty()) {
            throw new IllegalArgumentException("Informe pelo menos uma cultura no sistema de alocacao.");
        }

        List<CargaCultura> cargas = new ArrayList<>();
        Set<String> nomes = new HashSet<>();
        for (int indice = 0; indice < linhas.size(); indice++) {
            LinhaAlocacaoCulturaRequest linha = linhas.get(indice);
            String prefixo = "alocacao.culturas[" + indice + "]";
            if (linha == null || linha.nomeCultura() == null || linha.nomeCultura().isBlank()) {
                throw new IllegalArgumentException(prefixo + ".nomeCultura deve ser informado.");
            }
            String nome = linha.nomeCultura().trim();
            if (!nomes.add(nome.toLowerCase())) {
                throw new IllegalArgumentException("Cultura repetida no sistema de alocacao: " + nome);
            }
            BigDecimal area = OperacoesAgricolasMath.fracao(linha.fracaoArea(), prefixo + ".fracaoArea");
            BigDecimal dias = linha.diasInformados() != null ? linha.diasInformados() : linha.diasPadrao();
            dias = OperacoesAgricolasMath.exigirPositivo(dias, prefixo + ".dias");
            if (linha.tratamento() == null) {
                throw new IllegalArgumentException(prefixo + ".tratamento deve ser informado.");
            }
            BigDecimal carga = area.multiply(dias).divide(
                    diasTotais,
                    OperacoesAgricolasMath.SCALE,
                    RoundingMode.HALF_UP
            );
            cargas.add(new CargaCultura(nome, carga, linha.tratamento()));
        }

        BigDecimal somaCargas = cargas.stream().map(CargaCultura::carga).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (somaCargas.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("A soma das cargas das culturas nao pode ultrapassar um.");
        }
        BigDecimal intercrop = BigDecimal.ONE.subtract(somaCargas);
        BigDecimal cargasDoadas = somar(cargas, TratamentoCargaAlocacao.DONATE_LOADS);
        BigDecimal cargasReceptoras = somar(cargas, TratamentoCargaAlocacao.RECEIVE_LOADS);
        BigDecimal redistribuicao = intercrop.add(cargasDoadas);
        List<ResultadoAlocacaoCultura> resultados = cargas.stream().map(carga -> {
            BigDecimal fator = switch (carga.tratamento()) {
                case DONATE_LOADS -> BigDecimal.ZERO;
                case NEUTRAL -> carga.carga();
                case RECEIVE_LOADS -> carga.carga()
                        .divide(cargasReceptoras, OperacoesAgricolasMath.SCALE, RoundingMode.HALF_UP)
                        .multiply(redistribuicao)
                        .add(carga.carga());
            };
            return new ResultadoAlocacaoCultura(
                    carga.nome(),
                    OperacoesAgricolasMath.escala(carga.carga()),
                    OperacoesAgricolasMath.escala(fator)
            );
        }).toList();

        return new ResultadoAlocacaoCulturas(
                OperacoesAgricolasMath.escala(anosTotais),
                resultados
        );
    }

    private BigDecimal diasTotais(SistemaAlocacaoCulturasRequest sistema) {
        if (sistema.anosSistema() != null) {
            return OperacoesAgricolasMath.exigirPositivo(sistema.anosSistema(), "alocacao.anosSistema")
                    .multiply(DIAS_ANO);
        }
        if (sistema.dataPlantioPrimeiraCultura() == null || sistema.dataColheitaUltimaCultura() == null) {
            throw new IllegalArgumentException("Informe anosSistema ou as datas inicial e final do sistema de alocacao.");
        }
        long dias = ChronoUnit.DAYS.between(
                sistema.dataPlantioPrimeiraCultura(),
                sistema.dataColheitaUltimaCultura()
        );
        return OperacoesAgricolasMath.exigirPositivo(BigDecimal.valueOf(dias), "alocacao.diasTotais");
    }

    private BigDecimal somar(List<CargaCultura> cargas, TratamentoCargaAlocacao tratamento) {
        return cargas.stream()
                .filter(carga -> carga.tratamento() == tratamento)
                .map(CargaCultura::carga)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private record CargaCultura(String nome, BigDecimal carga, TratamentoCargaAlocacao tratamento) {
    }
}
