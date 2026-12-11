package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.util.*;

/**
 * Contrato territorial compartilhado pelos adaptadores e pela apresentação.
 * Requer área e cobertura da etapa válidas; produção ausente nunca é rateada ou convertida em zero.
 * Solo de Talhão acompanha somente recortes distribuídos. A precedência de cada campo é resolvida pelo consumidor.
 */
public final class RecortesCiclo {
    private RecortesCiclo() { }
    public record Recorte(UUID talhaoId, DocumentoAgricola.Declaracao declaracao, List<DocumentoAgricola.Entrada> entradas,
                          BigDecimal areaHa, BigDecimal producaoTon, JsonNode soloTalhao) { }

    public static List<Recorte> daEtapa(DocumentoAgricola documento, DocumentoAgricola.Etapa etapa, InventariosService.Revisao revisao) {
        if (etapa.fonte().modo() == DocumentoAgricola.ModoFonte.CONSOLIDADA)
            return List.of(new Recorte(null, etapa.declaracao(), List.copyOf(etapa.entradas()), area(documento.area()), toneladas(documento.producaoTotal()), null));
        if (etapa.recortes() == null || documento.areasTalhoes() == null) throw invalido();
        Map<UUID, BigDecimal> areas = new HashMap<>();
        documento.areasTalhoes().forEach(a -> areas.put(a.talhaoId(), area(a.area())));
        Map<UUID, JsonNode> solos = new HashMap<>();
        revisao.contexto().path("talhoes").forEach(t -> solos.put(UUID.fromString(t.path("id").asText()), t.path("solo")));
        Map<UUID, BigDecimal> producoes = new HashMap<>();
        if (documento.producaoTerritorialEfetiva() != null && documento.producaoTerritorialEfetiva().modo() == DocumentoAgricola.ModoFonte.DISTRIBUIDA)
            documento.producaoTerritorialEfetiva().parcelas().stream().filter(p -> p.declaracao() == DocumentoAgricola.Declaracao.INFORMADO)
                    .forEach(p -> producoes.put(p.talhaoId(), toneladas(p.quantidade())));
        return etapa.recortes().stream().map(r -> {
            BigDecimal area = areas.get(r.talhaoId());
            if (area == null) throw invalido();
            return new Recorte(r.talhaoId(), r.declaracao(), List.copyOf(r.entradas()), area, producoes.get(r.talhaoId()), solos.get(r.talhaoId()));
        }).toList();
    }
    private static BigDecimal toneladas(DocumentoAgricola.Medida medida) {
        if (medida == null || medida.valor().isBlank() || !medida.valor().matches("\\d+(\\.\\d+)?")) return null;
        var valor = new BigDecimal(medida.valor());
        // O Documento valida cada entrada; a soma derivada pode ultrapassar seu limite de dígitos.
        if (valor.signum() <= 0 || valor.scale() > medida.escala()) return null;
        return "kg".equals(medida.unidade()) ? valor.movePointLeft(3) : valor;
    }
    private static BigDecimal area(DocumentoAgricola.Medida medida) {
        try {
            var valor = new BigDecimal(medida.valor());
            if (valor.signum() <= 0) throw invalido();
            return valor;
        } catch (NumberFormatException e) { throw invalido(); }
    }
    private static ApiException invalido() { return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Confira as áreas e a cobertura territorial antes de resolver os recortes."); }
}
