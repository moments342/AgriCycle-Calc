package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;

/** O perfil e o manejo são editáveis. A área e os vínculos territoriais pertencem ao novo Talhão. */
final class CopiaSafra {
    static DocumentoAgricola copiar(ObjectMapper json, DocumentoAgricola origem, DocumentoAgricola novo) {
        UUID anterior = origem.talhaoIds().getFirst(), destino = novo.talhaoIds().getFirst();
        var etapas = origem.etapas().stream().filter(e -> !e.tipoRetirado())
                .map(e -> copiarEtapa(e, anterior, destino)).toList();
        var erosao = origem.erosao();
        if (erosao != null && erosao.recortes() != null)
            erosao = new ErosaoAgricola(erosao.modo(), erosao.consolidada(), erosao.recortes().stream()
                    .filter(r -> anterior.equals(r.talhaoId())).map(r -> new ErosaoAgricola.Recorte(destino, r.dados())).toList());
        // Relações de ocupação e blocos legados de operações e resíduos não fazem parte da nova safra.
        var copia = new DocumentoAgricola(novo.schemaVersao(), novo.nome(), origem.culturaCodigo(), origem.dataInicial(),
                origem.dataFinal(), novo.area(), novo.producao(), novo.talhaoIds(), etapas, novo.areasTalhoes(), null, null,
                origem.contextoAmbiental(), origem.contextoCarbono(), copiarQueima(origem.queima(), anterior, destino),
                erosao, origem.metais(), null, null, origem.safra());
        return DocumentoAgricola.ler(json, json.valueToTree(copia));
    }

    private static Etapa copiarEtapa(Etapa etapa, UUID anterior, UUID destino) {
        var fonte = etapa.fonte().modo() == ModoFonte.DISTRIBUIDA
                ? new Fonte(ModoFonte.DISTRIBUIDA, List.of(destino)) : new Fonte(ModoFonte.CONSOLIDADA, List.of());
        var recortes = etapa.recortes() == null ? null : etapa.recortes().stream()
                .filter(r -> anterior.equals(r.talhaoId()))
                .map(r -> new RecorteEtapa(destino, r.declaracao(), Entrada.copiarInsumos(r.entradas()))).toList();
        return new Etapa(UUID.randomUUID(), etapa.tipo(), etapa.nome(), etapa.declaracao(), fonte,
                Entrada.copiarInsumos(etapa.entradas()), recortes, etapa.solo());
    }

    private static QueimaAgricola copiarQueima(QueimaAgricola queima, UUID anterior, UUID destino) {
        if (queima == null) return null;
        var c = queima.consolidada();
        var consolidada = c == null ? null : new QueimaAgricola.Ocorrencia(UUID.randomUUID(), c.declaracao(),
                c.areaQueimadaHa(), c.massaCombustivelKgHa(), c.tipoResiduo(), c.categoriaFatorEmissao(), c.fonte());
        var recortes = queima.recortesSeguros().stream().filter(r -> anterior.equals(r.talhaoId()))
                .map(r -> new QueimaAgricola.Recorte(destino, UUID.randomUUID(), r.declaracao(), r.areaQueimadaHa(),
                        r.massaCombustivelKgHa(), r.tipoResiduo(), r.categoriaFatorEmissao(), r.fonte())).toList();
        return new QueimaAgricola(queima.modo(), consolidada, recortes);
    }
}
