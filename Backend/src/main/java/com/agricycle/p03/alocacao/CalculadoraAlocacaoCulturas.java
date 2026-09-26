package com.agricycle.p03.alocacao;

import com.agricycle.p03.comum.RotulosCampos;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
public class CalculadoraAlocacaoCulturas {

    private static final int ESCALA = 12;
    private static final BigDecimal DIAS_ANO = new BigDecimal("365");

    public ResultadoAlocacaoCulturas calcular(SistemaAlocacaoCulturasRequest sistema) {
        if (sistema == null) {
            throw new IllegalArgumentException("Informe como o consumo será distribuído entre as culturas.");
        }
        BigDecimal diasTotais = diasTotais(sistema);
        BigDecimal anosTotais = diasTotais.divide(DIAS_ANO, ESCALA, RoundingMode.HALF_UP);
        List<LinhaAlocacaoCulturaRequest> linhas = sistema.culturas() == null ? List.of() : sistema.culturas();
        if (linhas.isEmpty()) {
            throw new IllegalArgumentException("Adicione pelo menos uma cultura ao sistema de alocação.");
        }

        List<CargaCultura> cargas = new ArrayList<>();
        Set<String> nomes = new HashSet<>();
        for (int indice = 0; indice < linhas.size(); indice++) {
            LinhaAlocacaoCulturaRequest linha = linhas.get(indice);
            String prefixo = "alocacao.culturas[" + indice + "]";
            if (linha == null || linha.nomeCultura() == null || linha.nomeCultura().isBlank()) {
                throw new IllegalArgumentException(RotulosCampos.nome(prefixo) + ": informe o nome da cultura.");
            }
            String nome = linha.nomeCultura().trim();
            if (!nomes.add(nome.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Cultura repetida no sistema de alocacao: " + nome);
            }
            BigDecimal area = fracao(linha.fracaoArea(), prefixo + ".fracaoArea");
            BigDecimal dias = linha.diasInformados() != null ? linha.diasInformados() : linha.diasPadrao();
            if (dias == null) {
                dias = diasPadrao(nome, anosTotais);
            }
            dias = naoNegativo(dias, prefixo + ".dias");
            if (linha.tratamento() == null) {
                throw new IllegalArgumentException(RotulosCampos.nome(prefixo) + ": escolha como a cultura participa da distribuição da carga.");
            }
            BigDecimal carga = diasTotais.signum() == 0
                    ? BigDecimal.ZERO
                    : area.multiply(dias).divide(diasTotais, ESCALA, RoundingMode.HALF_UP);
            cargas.add(new CargaCultura(nome, carga, linha.tratamento()));
        }

        BigDecimal somaCargas = cargas.stream().map(CargaCultura::carga).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal intercrop = BigDecimal.ONE.subtract(somaCargas);
        BigDecimal cargasDoadas = somar(cargas, TratamentoCargaAlocacao.DONATE_LOADS);
        BigDecimal cargasReceptoras = somar(cargas, TratamentoCargaAlocacao.RECEIVE_LOADS);
        BigDecimal redistribuicao = intercrop.add(cargasDoadas);
        List<ResultadoAlocacaoCultura> resultados = cargas.stream().map(carga -> {
            BigDecimal fator = diasTotais.signum() == 0
                    ? BigDecimal.ZERO
                    : switch (carga.tratamento()) {
                case DONATE_LOADS -> BigDecimal.ZERO;
                case NEUTRAL -> carga.carga();
                case RECEIVE_LOADS -> carga.carga()
                        .divide(cargasReceptoras, ESCALA, RoundingMode.HALF_UP)
                        .multiply(redistribuicao)
                        .add(carga.carga());
                    };
            return new ResultadoAlocacaoCultura(carga.nome(), escala(carga.carga()), escala(fator));
        }).toList();

        return new ResultadoAlocacaoCulturas(escala(anosTotais), resultados);
    }

    private BigDecimal diasTotais(SistemaAlocacaoCulturasRequest sistema) {
        BigDecimal anosSistema = sistema.anosSistema();
        if (anosSistema != null) {
            naoNegativo(anosSistema, "alocacao.anosSistema");
            if (anosSistema.signum() != 0) {
                return anosSistema.multiply(DIAS_ANO);
            }
        }
        if (sistema.dataPlantioPrimeiraCultura() != null && sistema.dataColheitaUltimaCultura() != null) {
            long dias = ChronoUnit.DAYS.between(sistema.dataPlantioPrimeiraCultura(), sistema.dataColheitaUltimaCultura());
            return naoNegativo(BigDecimal.valueOf(dias), "alocacao.diasTotais");
        }
        if (anosSistema == null) {
            throw new IllegalArgumentException("Informe a duração do sistema em anos ou suas datas inicial e final.");
        }
        return BigDecimal.ZERO;
    }

    private BigDecimal diasPadrao(String nomeCultura, BigDecimal anosTotais) {
        String nome = Normalizer.normalize(nomeCultura, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
        if (nome.equals("PASTURE") || nome.equals("PASTAGEM") || nome.equals("FALLOW") || nome.equals("POUSIO")) {
            return anosTotais.multiply(new BigDecimal("240"));
        }
        return new BigDecimal("125");
    }

    private BigDecimal somar(List<CargaCultura> cargas, TratamentoCargaAlocacao tratamento) {
        return cargas.stream()
                .filter(carga -> carga.tratamento() == tratamento)
                .map(CargaCultura::carga)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal naoNegativo(BigDecimal valor, String campo) {
        if (valor == null || valor.signum() < 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + " deve ser maior ou igual a zero.");
        }
        return valor;
    }

    private BigDecimal fracao(BigDecimal valor, String campo) {
        if (valor == null || valor.signum() < 0 || valor.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + " deve estar entre zero e um.");
        }
        return valor;
    }

    private BigDecimal escala(BigDecimal valor) {
        return valor.setScale(ESCALA, RoundingMode.HALF_UP);
    }

    private record CargaCultura(String nome, BigDecimal carga, TratamentoCargaAlocacao tratamento) {
    }
}
