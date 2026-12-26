package com.agricycle.p03.trabalho;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Normaliza a ocorrência de queima uma vez para o motor de Biomassa. */
@Component
class AdaptadorBiomassaQueimadaCiclo {
    static final String VERSAO = "ciclo-queima-v1";
    static final String VERSAO_MAPEAMENTO = "ciclo-queima-fluxo-v1";
    private static final BigDecimal MIL = new BigDecimal("1000");

    record Escopo(UUID talhaoId, BigDecimal areaHa, BigDecimal producaoTon,
                  QueimaAgricola.Ocorrencia ocorrencia) { }

    record Plano(DocumentoAgricola documento, InventariosService.Revisao revisao,
                 List<Escopo> escopos, String erro) {
        boolean invocavel() { return erro == null && !escopos.isEmpty(); }
        boolean declaradaNaoOcorrencia() {
            return invocavel() && escopos.stream().allMatch(e -> e.ocorrencia() != null
                    && e.ocorrencia().declaracao() == DocumentoAgricola.Declaracao.NAO_OCORREU);
        }
    }

    Plano planejar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        if (documento == null || revisao == null) return new Plano(documento, revisao, List.of(), "Não foi possível localizar os dados do Ciclo e da Revisão para calcular a queima. Confira os dados do ciclo no inventário.");
        if (documento.queima() == null) return new Plano(documento, revisao, List.of(), null);
        if (documento.queima().modo() == DocumentoAgricola.ModoFonte.CONSOLIDADA) {
            BigDecimal area = decimal(documento.area());
            BigDecimal producao = toneladas(documento.producaoTotal());
            return new Plano(documento, revisao,
                    List.of(new Escopo(null, area, producao, documento.queima().consolidada())), null);
        }
        Map<UUID, BigDecimal> areas = new LinkedHashMap<>();
        if (documento.areasTalhoes() != null)
            documento.areasTalhoes().forEach(a -> areas.put(a.talhaoId(), decimal(a.area())));
        if (areas.isEmpty()) revisao.contexto().path("talhoes").forEach(t -> {
            try { areas.put(UUID.fromString(t.path("id").asText()), new BigDecimal(t.path("area").asText())); }
            catch (RuntimeException ignored) { }
        });
        Map<UUID, BigDecimal> producoes = producoesPorTalhao(documento);
        List<Escopo> escopos = new ArrayList<>();
        for (UUID talhaoId : documento.talhaoIds()) {
            QueimaAgricola.Ocorrencia ocorrencia = documento.queima().paraTalhao(talhaoId).orElse(null);
            escopos.add(new Escopo(talhaoId, areas.get(talhaoId), producoes.get(talhaoId), ocorrencia));
        }
        return new Plano(documento, revisao, List.copyOf(escopos), null);
    }

    private Map<UUID, BigDecimal> producoesPorTalhao(DocumentoAgricola documento) {
        Map<UUID, BigDecimal> result = new LinkedHashMap<>();
        if (documento.producaoTerritorialEfetiva() == null || documento.producaoTerritorialEfetiva().parcelas() == null) return result;
        documento.producaoTerritorialEfetiva().parcelas().stream()
                .filter(p -> p.declaracao() == DocumentoAgricola.Declaracao.INFORMADO)
                .forEach(p -> result.put(p.talhaoId(), toneladas(p.quantidade())));
        return result;
    }

    private BigDecimal decimal(DocumentoAgricola.Medida medida) {
        if (medida == null || medida.valor() == null || medida.valor().isBlank()) return null;
        try { return new BigDecimal(medida.valor()); } catch (NumberFormatException ignored) { return null; }
    }

    private BigDecimal toneladas(DocumentoAgricola.Medida medida) {
        BigDecimal valor = decimal(medida);
        if (valor == null) return null;
        return "kg".equals(medida.unidade()) ? valor.divide(MIL, 12, RoundingMode.HALF_UP) : valor;
    }
}
