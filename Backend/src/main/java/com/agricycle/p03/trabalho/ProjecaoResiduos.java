package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import java.util.List;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/** Retrato declarativo da conclusão: não representa execução de motor. */
final class ProjecaoResiduos {
    private ProjecaoResiduos() { }
    static ArrayNode registrar(ObjectMapper json, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao) {
        var declaracoes = json.createArrayNode();
        for (var residuo : ciclo.documento().residuosSolidos() == null ? List.<ResiduoSolido>of() : ciclo.documento().residuosSolidos()) {
            var declaracao = declaracoes.addObject();
            declaracao.put("id", residuo.id().toString()).put("cicloId", ciclo.id().toString())
                    .put("cicloNome", ciclo.documento().nome()).put("revisaoId", revisao.id().toString())
                    .put("cicloVersao", ciclo.versao() + 1).put("proveniencia", "DECLARADA")
                    .put("situacao", "SEM_PROJECAO_AMBIENTAL").put("bloqueiaPublicacao", false);
            declaracao.set("declaracao", json.valueToTree(residuo));
            if (residuo.natureza() == ResiduoSolido.Natureza.APLICADO_AO_SOLO) {
                declaracao.put("situacao", "VALIDADO");
                var area = new BigDecimal(ciclo.documento().area().valor());
                var producao = ciclo.documento().producaoTotal();
                var producaoKg = new BigDecimal(producao.valor()).multiply("t".equals(producao.unidade()) ? new BigDecimal("1000") : BigDecimal.ONE);
                var porHa = new BigDecimal(residuo.quantidade().valor());
                var total = porHa.multiply(area);
                declaracao.putObject("contribuicao").put("id", UUID.randomUUID().toString())
                        .put("declaracaoId", residuo.id().toString()).put("cicloId", ciclo.id().toString())
                        .put("documentoVersao", ciclo.versao()).put("revisaoId", revisao.id().toString())
                        .put("codigoFluxo", "RESIDUO_DECLARADO:" + ciclo.id() + ":" + residuo.id())
                        .put("substancia", residuo.tipoResiduo()).put("versaoMapeamento", residuo.versaoReferencia())
                        .put("natureza", "DECLARADA").put("proveniencia", "DECLARADA").put("papel", "CANONICA")
                        .put("mapeamento", "VALIDADO").put("compartimento", "SOLO").put("subcompartimento", "AGRICOLA")
                        .put("tipo", "RESIDUO_SOLIDO").put("direcao", "SAIDA").put("unidade", "kg")
                        .put("quantidadeAbsoluta", total).put("quantidadePorHa", porHa)
                        .put("quantidadePorKgProduto", total.divide(producaoKg, 12, RoundingMode.HALF_UP))
                        .put("areaAtividadeHa", area).put("producaoRealTon", producaoKg.divide(new BigDecimal("1000")))
                        .put("baseTemporal", "CICLO").put("dataInicial", ciclo.documento().dataInicial()).put("dataFinal", ciclo.documento().dataFinal())
                        .put("produtoReferencia", ciclo.documento().culturaCodigo()).put("alocacao", "INTEGRAL")
                        .put("regiao", revisao.contexto().path("fazenda").path("regiao").path("id").asText());
            }
        }
        return declaracoes;
    }
}
