package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;

/** Uma aplicação do documento congelado, na mesma ordem e base para o PDF e o ICV. */
record InsumoDeclarado(String etapa, String talhaoId, JsonNode entrada) {
    static List<InsumoDeclarado> doCiclo(JsonNode ciclo) {
        var insumos = new ArrayList<InsumoDeclarado>();
        for (var etapa : ciclo.at("/documento/etapas")) {
            String nome = etapa.path("nome").asText();
            if ("DISTRIBUIDA".equals(etapa.at("/fonte/modo").asText())) {
                for (var recorte : etapa.path("recortes")) {
                    if ("INFORMADO".equals(recorte.path("declaracao").asText()))
                        adicionar(insumos, nome, recorte.path("talhaoId").asText(), recorte.path("entradas"));
                }
            } else {
                adicionar(insumos, nome, null, etapa.path("entradas"));
            }
        }
        return insumos;
    }

    private static void adicionar(List<InsumoDeclarado> insumos, String etapa, String talhaoId, JsonNode entradas) {
        for (var entrada : entradas) {
            if ("INFORMADO".equals(entrada.path("declaracao").asText()))
                insumos.add(new InsumoDeclarado(etapa, talhaoId, entrada));
        }
    }
}
