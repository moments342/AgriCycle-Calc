package com.agricycle.p03.trabalho;

import com.agricycle.p03.trabalho.DocumentoAgricola.*;
import com.agricycle.p03.trabalho.FatoresSoloNitrogenio.Decisao;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** Lâmina aplicada no Ciclo, sem extrapolar pelo número de dias nem incluir precipitação. */
record IrrigacaoInsumos(Decisao ciclo, Map<UUID, Decisao> porTalhao) {
    private static final String FONTE = "Insumos agrícolas · Irrigação";
    private static final String AREA = "Confira a área cultivada do Ciclo e de cada Talhão para converter a água em mm/ano.";
    private static final String COBERTURA = "Informe a água ou declare que não houve irrigação em cada Talhão.";

    Decisao noEscopo(UUID talhao) {
        return talhao == null ? ciclo : porTalhao.getOrDefault(talhao, ciclo);
    }

    // Sem lançamento de água ou declaração de não ocorrência, vale o preenchimento manual.
    static IrrigacaoInsumos resolver(DocumentoAgricola doc) {
        var consolidada = new Soma();
        var parcelas = new LinkedHashMap<UUID, Soma>();
        for (var etapa : doc.etapas()) {
            if (etapa.tipo() != TipoEtapa.IRRIGACAO || etapa.declaracao() == Declaracao.AUSENTE) continue;
            if (etapa.declaracao() == Declaracao.NAO_OCORREU) {
                consolidada.declarada = true;
                continue;
            }
            if (etapa.fonte().modo() == ModoFonte.CONSOLIDADA) {
                consolidada.adicionar(etapa.entradas());
            } else if (etapa.recortes() != null) {
                for (var r : etapa.recortes()) {
                    var parcela = parcelas.computeIfAbsent(r.talhaoId(), id -> new Soma());
                    if (r.declaracao() == Declaracao.INFORMADO) parcela.adicionar(r.entradas());
                    if (r.declaracao() == Declaracao.NAO_OCORREU) parcela.declarada = true;
                }
            }
        }
        if (consolidada.erro != null) return invalida(consolidada.erro);
        boolean distribuida = parcelas.values().stream().anyMatch(p -> p.declarada);
        if (!distribuida && !consolidada.declarada) return new IrrigacaoInsumos(null, Map.of());
        var areaCiclo = numero(doc.area());
        if (consolidada.m3.signum() > 0 && (areaCiclo == null || areaCiclo.signum() <= 0)) return invalida(AREA);
        BigDecimal comum = consolidada.milimetros(areaCiclo);
        if (!distribuida) return new IrrigacaoInsumos(disponivel(comum), Map.of());

        var areas = new HashMap<UUID, BigDecimal>();
        if (doc.areasTalhoes() != null) doc.areasTalhoes().forEach(a -> areas.put(a.talhaoId(), numero(a.area())));
        BigDecimal hectares = BigDecimal.ZERO, volume = BigDecimal.ZERO;
        var valores = new LinkedHashMap<UUID, Decisao>();
        if (!parcelas.keySet().equals(new HashSet<>(doc.talhaoIds()))) return invalida(COBERTURA);
        for (var id : doc.talhaoIds()) {
            var ha = areas.get(id);
            if (ha == null || ha.signum() <= 0) return invalida(AREA);
            var parcela = parcelas.get(id);
            if (!parcela.declarada) return invalida(COBERTURA);
            if (parcela.erro != null) return invalida(parcela.erro);
            // O total do Ciclo usa o volume de cada parcela, sem somar lâminas de áreas distintas.
            hectares = hectares.add(ha);
            volume = volume.add(parcela.m3).add(parcela.mm.multiply(ha).movePointRight(1));
            valores.put(id, disponivel(comum.add(parcela.milimetros(ha))));
        }
        if (areaCiclo == null || areaCiclo.signum() <= 0 || hectares.compareTo(areaCiclo) != 0) return invalida(AREA);
        return new IrrigacaoInsumos(disponivel(comum.add(converter(volume, areaCiclo))), valores);
    }

    private static BigDecimal converter(BigDecimal m3, BigDecimal ha) {
        return m3.movePointLeft(1).divide(ha, 12, RoundingMode.HALF_UP);
    }

    private static final class Soma {
        BigDecimal mm = BigDecimal.ZERO, m3 = BigDecimal.ZERO;
        boolean declarada;
        String erro;

        void adicionar(List<Entrada> entradas) {
            for (var entrada : entradas) {
                if (entrada.tipo() != TipoEntrada.AGUA || entrada.declaracao() != Declaracao.INFORMADO) continue;
                declarada = true;
                var q = entrada.quantidade();
                var valor = numero(q);
                if (valor == null) {
                    erro = "Complete a quantidade de água em Insumos agrícolas → Irrigação.";
                    continue;
                }
                // Para as referências de água em massa, 1 kg equivale a 1 L.
                switch (q.unidade()) {
                    case "mm" -> mm = mm.add(valor);
                    case "m3/ha", "t/ha" -> mm = mm.add(valor.movePointLeft(1));
                    case "L/ha", "kg/ha" -> mm = mm.add(valor.movePointLeft(4));
                    case "m3", "t" -> m3 = m3.add(valor);
                    case "L", "kg" -> m3 = m3.add(valor.movePointLeft(3));
                    default -> erro = "Confira a unidade da água em Insumos agrícolas → Irrigação.";
                }
            }
        }

        BigDecimal milimetros(BigDecimal ha) {
            return m3.signum() == 0 ? mm : mm.add(converter(m3, ha));
        }
    }

    private static Decisao disponivel(BigDecimal mm) {
        return new Decisao(mm.stripTrailingZeros().toPlainString(), "mm/ano", "DERIVADA", FONTE, "DISPONIVEL",
                "Água das etapas de irrigação, considerando a área de cada aplicação.");
    }

    private static IrrigacaoInsumos invalida(String motivo) {
        return new IrrigacaoInsumos(new Decisao("", "mm/ano", "DERIVADA", FONTE, "INVALIDO", motivo), Map.of());
    }

    private static BigDecimal numero(Medida medida) {
        if (medida == null || !medida.valor().matches("\\d+(\\.\\d+)?")) return null;
        var valor = new BigDecimal(medida.valor());
        return valor.scale() <= medida.escala() && valor.precision() - valor.scale() <= 18 ? valor : null;
    }
}
