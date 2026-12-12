package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ArrayNode;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;

/** Referências da produção real, separadas por Ciclo e obtidas dos documentos congelados. */
final class ReferenciasProducao {
    static ArrayNode gerar(List<JsonNode> ciclos, JsonNode contexto, ObjectMapper json) {
        var referencias = json.createArrayNode();
        for (var ciclo : ciclos) {
            var documento = ciclo.path("documento");
            String codigo = documento.path("culturaCodigo").asText();
            if (codigo.isBlank()) throw invalido();
            String produto = nomeProduto(contexto, codigo);
            referencias.addObject().put("cicloId", ciclo.path("id").asText()).put("codigo", codigo)
                    .put("nome", documento.path("nome").asText(produto)).put("produto", produto)
                    .put("quantidade", producaoKg(documento).toPlainString()).put("unidadeSi", "kg")
                    .put("origem", "DOCUMENTO_AGRICOLA")
                    .put("regraAlocacao", "Contribuições do próprio Ciclo; normalização pela produção real.");
        }
        return referencias;
    }

    static String nomeProduto(JsonNode contexto, String codigo) {
        for (var cultura : contexto.at("/catalogos/culturas/dados")) {
            if (!codigo.equals(cultura.path("codigo").asText())) continue;
            String nome = cultura.path("nome").asText(codigo);
            if ("Maize".equalsIgnoreCase(nome)) return "Milho";
            if ("Soybean".equalsIgnoreCase(nome) || "Soybeans".equalsIgnoreCase(nome)) return "Soja";
            return nome;
        }
        return codigo;
    }

    static BigDecimal producaoKg(JsonNode documento) {
        BigDecimal total;
        if (documento.hasNonNull("safra")) {
            var produtividade = documento.at("/safra/produtividade");
            try {
                total = DocumentoAgricola.massaSafraTon(documento.at("/area/valor").asText(),
                        produtividade.path("valor").asText(), produtividade.path("unidade").asText()).movePointRight(3);
            } catch (IllegalArgumentException e) { throw invalido(); }
        } else if ("DISTRIBUIDA".equals(documento.at("/producaoTerritorial/modo").asText())) {
            total = BigDecimal.ZERO;
            for (var parcela : documento.at("/producaoTerritorial/parcelas"))
                if ("INFORMADO".equals(parcela.path("declaracao").asText())) total = total.add(massaKg(parcela.path("quantidade")));
        } else total = massaKg(documento.path("producao"));
        if (total.signum() <= 0) throw invalido();
        return total;
    }

    private static BigDecimal massaKg(JsonNode medida) {
        try {
            var valor = new BigDecimal(medida.path("valor").asText());
            if (valor.signum() < 0) throw invalido();
            return switch (medida.path("unidade").asText()) {
                case "t" -> valor.movePointRight(3);
                case "kg" -> valor;
                default -> throw invalido();
            };
        } catch (NumberFormatException e) { throw invalido(); }
    }

    private static ApiException invalido() {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Confira a cultura e a produção em massa dos Ciclos antes de exportar.");
    }
}
