package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.RotulosCampos;

import com.agricycle.p03.emissoes.fosforoagua.EntradaFosforoAguaRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import static com.agricycle.p03.trabalho.AdaptadorCarbonoComum.bloquear;

/** Resolve as fontes congeladas; as fórmulas permanecem nos motores existentes. */
@Component
class AdaptadorErosaoCiclo {
    static final String VERSAO = "ciclo-erosao-v3";
    private final ObjectMapper json;
    AdaptadorErosaoCiclo(ObjectMapper json) { this.json = json; }
    record Recorte(UUID talhaoId, BigDecimal areaHa, EntradaFosforoAguaRequest entrada,
                   ErosaoAgricola.Dados dados, ObjectNode adaptacao) { }
    record Plano(BigDecimal areaHa, BigDecimal producaoTon, List<Recorte> recortes, ObjectNode adaptacao) { }

    Plano planejar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        BigDecimal area = AdaptadorCarbonoComum.positivo(documento.area(), "Área");
        BigDecimal producao = AdaptadorCarbonoComum.positivoToneladas(documento.producaoTotal());
        List<Recorte> recortes = new java.util.ArrayList<>();
        if (documento.erosao() == null || documento.erosao().modo() == DocumentoAgricola.ModoFonte.CONSOLIDADA) {
            recortes.add(resolver(null, area, documento.erosao() == null ? null : documento.erosao().consolidada(), revisao));
        } else {
            var ids = documento.erosao().recortes().stream().map(ErosaoAgricola.Recorte::talhaoId).toList();
            if (!"COM_TALHOES".equals(revisao.modoTerritorial()) || ids.isEmpty()
                    || !new java.util.HashSet<>(ids).equals(new java.util.HashSet<>(documento.talhaoIds())))
                throw bloquear("Informe a erosão de todos os Talhões participantes. Retire os registros de Talhões que não fazem parte deste Ciclo.");
            for (var recorte : documento.erosao().recortes()) {
                var parcela = documento.areasTalhoes().stream().filter(a -> a.talhaoId().equals(recorte.talhaoId())).findFirst()
                        .orElseThrow(() -> bloquear("Recorte de erosão sem área ocupada."));
                recortes.add(resolver(recorte.talhaoId(), decimal(parcela.area(), "Área do recorte"), recorte.dados(), revisao));
            }
        }
        return plano(area, producao, documento.erosao() == null ? "CONSOLIDADA" : documento.erosao().modo().name(), recortes);
    }

    Plano paraFosforo(Plano erosao) {
        List<Recorte> recortes = new java.util.ArrayList<>();
        for (var recorte : erosao.recortes()) {
            var dados = recorte.dados();
            var origens = ((ArrayNode) recorte.adaptacao().path("origensAmbientais")).deepCopy();
            BigDecimal teor = padrao(dados.teorFosforoTopsoilKgPKgSolo(), "teorFosforoTopsoilKgPKgSolo", "0.00055", "kg P/kg solo", "E174", dados, origens);
            BigDecimal enriquecimento = padrao(dados.fatorEnriquecimentoFosforo(), "fatorEnriquecimentoFosforo", "1.86", "fracao", "E175", dados, origens);
            BigDecimal rio = padrao(dados.fracaoSoloErodidoChegaRio(), "fracaoSoloErodidoChegaRio", "0.2", "fracao", "E176", dados, origens);
            if (rio.compareTo(BigDecimal.ONE) > 0 || teor.compareTo(BigDecimal.ONE) > 0)
                throw bloquear("A fração que chega ao rio e o teor de P devem estar entre zero e um.");
            var e = recorte.entrada();
            var entrada = new EntradaFosforoAguaRequest(e.soloErodidoMedidoKgHaAno(), teor, enriquecimento, rio,
                    e.kErodibilidade(), e.lsDeclividade(), e.c1FatorCultura(), e.c2FatorPreparoSolo(), e.fatorPraticaConservacionista(), e.rErosividade(), null);
            recortes.add(recorte(recorte.talhaoId(), recorte.areaHa(), entrada, dados, origens));
        }
        return plano(erosao.areaHa(), erosao.producaoTon(), erosao.adaptacao().path("modo").asText(), recortes);
    }

    private Plano plano(BigDecimal area, BigDecimal producao, String modo, List<Recorte> recortes) {
        ObjectNode adaptacao = json.createObjectNode().put("versaoAdaptador", VERSAO).put("areaHa", area)
                .put("producaoTon", producao).put("baseTemporal", "ANUAL").put("modo", modo);
        ArrayNode origens = adaptacao.putArray("origensAmbientais");
        recortes.forEach(recorte -> recorte.adaptacao().path("origensAmbientais").forEach(origem -> {
            ObjectNode copia = origem.deepCopy();
            if (recorte.talhaoId() != null) copia.put("talhaoId", recorte.talhaoId().toString());
            origens.add(copia);
        }));
        adaptacao.set("recortes", json.valueToTree(recortes));
        return new Plano(area, producao, List.copyOf(recortes), adaptacao);
    }

    private Recorte resolver(UUID id, BigDecimal area, ErosaoAgricola.Dados dados, InventariosService.Revisao revisao) {
        if (dados == null) dados = ErosaoAgricola.automaticos();
        ArrayNode origens = json.createArrayNode();
        BigDecimal medido = manual(dados.soloErodidoMedidoKgHaAno(), "soloErodidoMedidoKgHaAno", dados, origens);
        // Medição explícita, inclusive zero, dispensa fatores que não participam do cálculo.
        BigDecimal k = medido != null ? null : fator(dados.kErodibilidade(), "kErodibilidade", "erodibilityFactor", dados, revisao, origens);
        BigDecimal ls = medido != null ? null : fator(dados.lsDeclividade(), "lsDeclividade", "slopeFactor", dados, revisao, origens);
        BigDecimal c1 = medido != null ? null : fator(dados.c1FatorCultura(), "c1FatorCultura", "cropFactor", dados, revisao, origens);
        BigDecimal c2 = medido != null ? null : fator(dados.c2FatorPreparoSolo(), "c2FatorPreparoSolo", "tillageFactor", dados, revisao, origens);
        BigDecimal r = medido != null ? null : fator(dados.rErosividade(), "rErosividade", "erosivityFactor", dados, revisao, origens);
        BigDecimal p = medido != null ? null : padrao(dados.fatorPraticaConservacionista(), "fatorPraticaConservacionista", "0.5", "fracao", "E184", dados, origens);
        var entrada = new EntradaFosforoAguaRequest(medido, null, null, null, k, ls, c1, c2, p, r, null);
        return recorte(id, area, entrada, dados, origens);
    }

    private Recorte recorte(UUID id, BigDecimal area, EntradaFosforoAguaRequest entrada, ErosaoAgricola.Dados dados, ArrayNode origens) {
        ObjectNode adaptacao = json.createObjectNode().put("versaoAdaptador", VERSAO).put("areaHa", area).put("baseTemporal", "ANUAL");
        adaptacao.set("entrada", json.valueToTree(entrada)); adaptacao.set("origensAmbientais", origens);
        return new Recorte(id, area, entrada, dados, adaptacao);
    }

    BigDecimal fator(DocumentoAgricola.Medida medida, String campo, String chave, ErosaoAgricola.Dados dados,
                     InventariosService.Revisao revisao, ArrayNode origens) {
        return efetivo(dados, campo, revisao.contexto(), origens);
    }
    BigDecimal padrao(DocumentoAgricola.Medida medida, String campo, String padrao, String unidade, String celula,
                     ErosaoAgricola.Dados dados, ArrayNode origens) {
        return efetivo(dados, campo, json.createObjectNode(), origens);
    }
    BigDecimal manual(DocumentoAgricola.Medida medida, String campo, ErosaoAgricola.Dados dados, ArrayNode origens) {
        if (!FatoresErosao.ativo(dados, campo)) return null;
        return efetivo(dados, campo, json.createObjectNode(), origens);
    }
    private BigDecimal efetivo(ErosaoAgricola.Dados dados, String campo, com.fasterxml.jackson.databind.JsonNode contexto, ArrayNode origens) {
        var fator = FatoresErosao.resolver(dados, campo, contexto);
        BigDecimal numero = fator.numero();
        origem(origens, campo, numero, fator.unidade(), fator.fonte());
        ((ObjectNode) origens.get(origens.size() - 1)).put("origem", fator.tipo()).put("versao", fator.versao());
        return numero;
    }
    static BigDecimal decimal(DocumentoAgricola.Medida medida, String campo) {
        if (medida == null) throw bloquear("Informe " + RotulosCampos.nome(campo) + ".");
        BigDecimal valor = AdaptadorAmoniaCiclo.decimal(medida.valor(), campo);
        if (valor.scale() > medida.escala()) throw bloquear(RotulosCampos.nome(campo) + ": confira a quantidade de casas decimais indicada no formulário.");
        return valor;
    }
    private void origem(ArrayNode origens, String campo, BigDecimal valor, String unidade, String fonte) {
        origens.addObject().put("tipo", "AMBIENTAL").put("campo", campo).put("valor", valor).put("unidade", unidade).put("fonte", fonte);
    }
}
