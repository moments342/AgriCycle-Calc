package com.agricycle.p03.dashboards;

import com.agricycle.p03.emissoes.ResultadoEmissao;
import com.agricycle.p03.emissoes.ResultadoEmissaoRepository;
import com.agricycle.p03.emissoes.TipoCalculoEmissao;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DashboardService {

    private static final int SCALE = 6;
    private final ResultadoEmissaoRepository resultadoRepository;

    public DashboardService(ResultadoEmissaoRepository resultadoRepository) {
        this.resultadoRepository = resultadoRepository;
    }

    public List<IndicadorPeriodo> semestral(UUID usuarioId, Filtros filtros) {
        Map<String, Acumulador> grupos = new LinkedHashMap<>();
        resultados(usuarioId, filtros).forEach(resultado -> {
            int semestre = resultado.getDataReferencia().getMonthValue() <= 6 ? 1 : 2;
            String chave = resultado.getDataReferencia().getYear() + "-S" + semestre;
            grupos.computeIfAbsent(chave, ignored -> new Acumulador(resultado.getDataReferencia().getYear(), semestre))
                    .adicionar(resultado);
        });
        return grupos.values().stream().map(Acumulador::toIndicador).sorted(Comparator.comparing(IndicadorPeriodo::rotulo)).toList();
    }

    public List<IndicadorPeriodo> anual(UUID usuarioId, Filtros filtros) {
        Map<String, Acumulador> grupos = new LinkedHashMap<>();
        resultados(usuarioId, filtros).forEach(resultado -> {
            String chave = String.valueOf(resultado.getDataReferencia().getYear());
            grupos.computeIfAbsent(chave, ignored -> new Acumulador(resultado.getDataReferencia().getYear(), null))
                    .adicionar(resultado);
        });
        return grupos.values().stream().map(Acumulador::toIndicador).sorted(Comparator.comparing(IndicadorPeriodo::rotulo)).toList();
    }

    private List<ResultadoEmissao> resultados(UUID usuarioId, Filtros filtros) {
        return resultadoRepository.findAllByCadastro_Usuario_IdAndAtivoTrue(usuarioId).stream()
                .filter(resultado -> resultado.getTipoCalculo() == TipoCalculoEmissao.AMONIA_BR)
                .filter(resultado -> filtros.fazendaId() == null || resultado.getFazendaIdSnapshot().equals(filtros.fazendaId()))
                .filter(resultado -> filtros.talhaoId() == null || resultado.getTalhaoIdSnapshot().equals(filtros.talhaoId()))
                .filter(resultado -> filtros.culturaId() == null || resultado.getCulturaIdSnapshot().equals(filtros.culturaId()))
                .toList();
    }

    private record Acumulador(int ano, Integer semestre, List<ResultadoEmissao> resultados) {
        Acumulador(int ano, Integer semestre) {
            this(ano, semestre, new java.util.ArrayList<>());
        }

        void adicionar(ResultadoEmissao resultado) {
            resultados.add(resultado);
        }

        IndicadorPeriodo toIndicador() {
            BigDecimal total = resultados.stream().map(ResultadoEmissao::getTotalKgNh3Talhao).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal hectares = resultados.stream().map(ResultadoEmissao::getHectaresTalhaoSnapshot).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal toneladas = resultados.stream()
                    .map(resultado -> resultado.getHectaresTalhaoSnapshot().multiply(resultado.getProdutividadeTonHaSnapshot()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal porHectare = hectares.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : total.divide(hectares, SCALE, RoundingMode.HALF_UP);
            BigDecimal porTonelada = toneladas.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : total.divide(toneladas, SCALE, RoundingMode.HALF_UP);
            String rotulo = semestre == null ? String.valueOf(ano) : ano + " - " + semestre + " semestre";
            return new IndicadorPeriodo(rotulo, ano, semestre, total.setScale(SCALE, RoundingMode.HALF_UP), porHectare, porTonelada, resultados.size());
        }
    }

    public record Filtros(UUID fazendaId, UUID talhaoId, UUID culturaId) {
    }

    public record IndicadorPeriodo(
            String rotulo,
            int ano,
            Integer semestre,
            BigDecimal totalKgNh3Talhao,
            BigDecimal totalKgNh3Ha,
            BigDecimal porToneladaKgNh3,
            int cadastros
    ) {
    }
}
