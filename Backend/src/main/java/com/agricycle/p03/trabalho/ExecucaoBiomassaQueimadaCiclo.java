package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.MensagemCalculo;

import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaEmissoes;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaFatoresEmissao;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaResultado;
import com.agricycle.p03.emissoes.biomassaqueimada.EntradaBiomassaQueimadaRequest;
import com.agricycle.p03.emissoes.biomassaqueimada.MotorBiomassaQueimada;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Executa a ocorrência canônica sem aceitar uma segunda entrada de queima. */
@Component
class ExecucaoBiomassaQueimadaCiclo {
    private final MotorBiomassaQueimada motor;
    private final ObjectMapper json;

    ExecucaoBiomassaQueimadaCiclo(MotorBiomassaQueimada motor, ObjectMapper json) {
        this.motor = motor;
        this.json = json;
    }

    record MotorExecucao(String motor, String versaoMotor, ObjectNode adaptacao,
                         ArrayNode dependencias, List<ObjectNode> subexecucoes,
                         BiomassaQueimadaResultado resultado, String erro, boolean invocacaoReal) { }

    MotorExecucao executar(AdaptadorBiomassaQueimadaCiclo.Plano plano) {
        if (plano == null || !plano.invocavel())
            return erro(plano == null ? "Ainda faltam dados para calcular a queima de biomassa. Confira a ocorrência, a área e a massa seca informadas." : plano.erro());
        if (plano.declaradaNaoOcorrencia())
            return new MotorExecucao("BIOMASSA_QUEIMADA", MotorBiomassaQueimada.VERSAO,
                    null, json.createArrayNode(), List.of(), null, null, false);
        List<Run> runs = new ArrayList<>();
        for (var escopo : plano.escopos()) runs.add(executar(plano, escopo));
        List<ObjectNode> subexecucoes = runs.stream().map(Run::subexecucao).toList();
        String erro = runs.stream().map(Run::erro).filter(e -> e != null && !e.isBlank()).findFirst().orElse(null);
        List<Run> informados = runs.stream().filter(r -> r.resultado() != null).toList();
        // Um recorte com erro não pode ser descartado para publicar subtotal
        // dos demais. NAO_OCORREU é o único resultado sem cálculo permitido.
        if (runs.stream().anyMatch(r -> r.erro() != null && !r.erro().isBlank()))
            return new MotorExecucao("BIOMASSA_QUEIMADA", MotorBiomassaQueimada.VERSAO,
                    runs.stream().map(Run::adaptacao).filter(a -> a != null).findFirst().orElse(null),
                    json.createArrayNode(), subexecucoes,
                    null, erro == null ? "Não foi possível calcular a queima em toda a área necessária. Confira o motivo indicado em cada Talhão ou no Ciclo." : erro,
                    runs.stream().anyMatch(Run::invocacaoReal));
        if (informados.isEmpty())
            return new MotorExecucao("BIOMASSA_QUEIMADA", MotorBiomassaQueimada.VERSAO,
                    adaptacaoAgregada(runs.stream().map(Run::adaptacao).toList()), json.createArrayNode(), subexecucoes,
                    null, null, false);
        BiomassaQueimadaResultado resultado = informados.size() == 1 ? informados.get(0).resultado() : agregar(informados);
        ObjectNode adaptacao = adaptacaoAgregada(runs.stream().map(Run::adaptacao).toList());
        if (runs.size() > 1) adaptacao.put("producaoTon", producaoTotalTon(plano));
        adaptacao.put("massaQueimadaKg", resultado.massaQueimadaKg());
        adaptacao.set("resultado", json.valueToTree(resultado));
        return new MotorExecucao("BIOMASSA_QUEIMADA", MotorBiomassaQueimada.VERSAO,
                adaptacao, json.createArrayNode(), subexecucoes, resultado, null, true);
    }

    private Run executar(AdaptadorBiomassaQueimadaCiclo.Plano plano, AdaptadorBiomassaQueimadaCiclo.Escopo escopo) {
        ObjectNode adaptacao = adaptacao(escopo);
        var o = escopo.ocorrencia();
        if (o != null && o.declaracao() == DocumentoAgricola.Declaracao.NAO_OCORREU) {
            ObjectNode sub = subexecucao(escopo, adaptacao, null, null);
            sub.put("situacao", "NAO_APLICAVEL");
            return new Run(escopo, adaptacao, null, null, false, sub);
        }
        boolean invocada = false;
        try {
            if (o == null) throw new IllegalArgumentException("Ocorrência de queima ausente no escopo.");
            if (o.declaracao() != DocumentoAgricola.Declaracao.INFORMADO)
                throw new IllegalArgumentException("Ocorrência de queima não está informada.");
            var entrada = new EntradaBiomassaQueimadaRequest(decimal(o.areaQueimadaHa()), decimal(o.massaCombustivelKgHa()),
                    o.tipoResiduo(), o.categoriaFatorEmissao());
            invocada = true;
            BiomassaQueimadaResultado resultado = motor.calcular(entrada, escopo.areaHa(), produtividade(plano, escopo));
            adaptacao.put("massaQueimadaKg", resultado.massaQueimadaKg());
            if (adaptacao.path("origensQueima").isArray())
                adaptacao.path("origensQueima").forEach(origem -> ((ObjectNode) origem).put("massaQueimadaKg", resultado.massaQueimadaKg()));
            adaptacao.set("resultado", json.valueToTree(resultado));
            return new Run(escopo, adaptacao, resultado, null, true, subexecucao(escopo, adaptacao, resultado, null));
        } catch (IllegalArgumentException | ArithmeticException ex) {
            return new Run(escopo, adaptacao, null, MensagemCalculo.de(ex), invocada, subexecucao(escopo, adaptacao, null, MensagemCalculo.de(ex)));
        }
    }

    private ObjectNode adaptacao(AdaptadorBiomassaQueimadaCiclo.Escopo escopo) {
        ObjectNode adaptacao = json.createObjectNode().put("versaoAdaptador", AdaptadorBiomassaQueimadaCiclo.VERSAO)
                .put("versaoMapeamento", AdaptadorBiomassaQueimadaCiclo.VERSAO_MAPEAMENTO)
                .put("motor", "BIOMASSA_QUEIMADA")
                .put("escopo", escopo.talhaoId() == null ? "CONSOLIDADO" : "TALHAO")
                .put("talhaoId", escopo.talhaoId() == null ? null : escopo.talhaoId().toString())
                .put("areaHa", escopo.areaHa()).put("producaoTon", escopo.producaoTon())
                .put("baseTemporal", "EVENTO");
        ArrayNode origens = adaptacao.putArray("origensQueima");
        if (escopo.ocorrencia() != null) origens.add(origem(escopo.ocorrencia(), escopo.talhaoId()));
        return adaptacao;
    }

    private BigDecimal produtividade(AdaptadorBiomassaQueimadaCiclo.Plano plano,
                                     AdaptadorBiomassaQueimadaCiclo.Escopo escopo) {
        if (escopo.producaoTon() != null && escopo.areaHa() != null && escopo.areaHa().signum() > 0)
            return escopo.producaoTon().divide(escopo.areaHa(), 36, RoundingMode.HALF_UP);
        BigDecimal total = producaoTotalTon(plano);
        BigDecimal area = decimal(plano.documento().area());
        if (total != null && area != null && area.signum() > 0)
            return total.divide(area, 36, RoundingMode.HALF_UP);
        return null;
    }

    private BigDecimal producaoTotalTon(AdaptadorBiomassaQueimadaCiclo.Plano plano) {
        var producao = plano.documento().producaoTotal();
        BigDecimal total = decimal(producao);
        return "kg".equals(producao.unidade()) ? total.movePointLeft(3) : total;
    }

    private ObjectNode origem(QueimaAgricola.Ocorrencia ocorrencia, UUID talhaoId) {
        ObjectNode origem = json.createObjectNode().put("tipo", "QUEIMA")
                .put("id", ocorrencia.id() == null ? null : ocorrencia.id().toString())
                .put("declaracao", ocorrencia.declaracao().name())
                .put("talhaoId", talhaoId == null ? null : talhaoId.toString())
                .put("fonte", ocorrencia.fonte());
        if (ocorrencia.areaQueimadaHa() != null) origem.set("areaQueimadaHa", json.valueToTree(ocorrencia.areaQueimadaHa()));
        if (ocorrencia.massaCombustivelKgHa() != null) origem.set("massaCombustivelKgHa", json.valueToTree(ocorrencia.massaCombustivelKgHa()));
        if (ocorrencia.tipoResiduo() != null) origem.put("tipoResiduo", ocorrencia.tipoResiduo().name()).put("nomeTipoResiduo", ocorrencia.tipoResiduo().rotulo());
        if (ocorrencia.categoriaFatorEmissao() != null) origem.put("categoriaFatorEmissao", ocorrencia.categoriaFatorEmissao().name()).put("nomeCategoriaFatorEmissao", ocorrencia.categoriaFatorEmissao().rotulo());
        return origem;
    }

    private ObjectNode adaptacaoAgregada(List<ObjectNode> adaptacoes) {
        if (adaptacoes.size() == 1) return adaptacoes.get(0);
        ObjectNode agregado = adaptacoes.get(0).deepCopy().put("escopo", "CICLO_AGREGADO").putNull("talhaoId");
        ArrayNode origens = agregado.putArray("origensQueima");
        for (ObjectNode adaptacao : adaptacoes) adaptacao.path("origensQueima").forEach(o -> origens.add(o.deepCopy()));
        BigDecimal area = adaptacoes.stream().map(a -> a.path("areaHa").decimalValue()).reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean producaoCompleta = adaptacoes.stream().allMatch(a -> a.hasNonNull("producaoTon"));
        agregado.put("areaHa", area);
        if (producaoCompleta)
            agregado.put("producaoTon", adaptacoes.stream().map(a -> a.path("producaoTon").decimalValue()).reduce(BigDecimal.ZERO, BigDecimal::add));
        else agregado.remove("producaoTon");
        return agregado;
    }

    private ObjectNode subexecucao(AdaptadorBiomassaQueimadaCiclo.Escopo escopo, ObjectNode adaptacao,
                                   BiomassaQueimadaResultado resultado, String erro) {
        ObjectNode sub = json.createObjectNode().put("talhaoId", escopo.talhaoId() == null ? null : escopo.talhaoId().toString())
                .put("situacao", resultado == null ? "COM_ERRO" : "ATUAL");
        if (resultado == null) sub.put("erro", erro);
        else sub.set("resultado", json.valueToTree(resultado));
        if (adaptacao != null) sub.set("adaptacao", adaptacao.deepCopy());
        return sub;
    }

    private BiomassaQueimadaResultado agregar(List<Run> runs) {
        var primeiro = runs.get(0).resultado();
        BigDecimal area = BigDecimal.ZERO, massaQueimada = BigDecimal.ZERO;
        BigDecimal co2 = BigDecimal.ZERO, co = BigDecimal.ZERO, ch4 = BigDecimal.ZERO, n2o = BigDecimal.ZERO, nox = BigDecimal.ZERO;
        for (Run run : runs) {
            var r = run.resultado();
            area = area.add(r.areaQueimadaHa());
            massaQueimada = massaQueimada.add(r.massaQueimadaKg());
            co2 = co2.add(r.emissoes().co2BiogenicoKg()); co = co.add(r.emissoes().coKg());
            ch4 = ch4.add(r.emissoes().ch4Kg()); n2o = n2o.add(r.emissoes().n2oKg()); nox = nox.add(r.emissoes().noxKg());
        }
        var emissoes = new BiomassaQueimadaEmissoes(scale(co2), scale(co), scale(ch4), scale(n2o), scale(nox));
        var detalhes = List.of(
                new com.agricycle.p03.emissoes.biomassaqueimada.DetalheCalculoBiomassaQueimada("CO2", scale(co2), java.util.Map.of()),
                new com.agricycle.p03.emissoes.biomassaqueimada.DetalheCalculoBiomassaQueimada("CO", scale(co), java.util.Map.of()),
                new com.agricycle.p03.emissoes.biomassaqueimada.DetalheCalculoBiomassaQueimada("CH4", scale(ch4), java.util.Map.of()),
                new com.agricycle.p03.emissoes.biomassaqueimada.DetalheCalculoBiomassaQueimada("N2O", scale(n2o), java.util.Map.of()),
                new com.agricycle.p03.emissoes.biomassaqueimada.DetalheCalculoBiomassaQueimada("NOx", scale(nox), java.util.Map.of()));
        boolean mesmoTipo = runs.stream().allMatch(r -> Objects.equals(primeiro.tipoResiduo(), r.resultado().tipoResiduo()));
        boolean mesmaCategoria = runs.stream().allMatch(r -> Objects.equals(primeiro.categoriaFatorEmissao(), r.resultado().categoriaFatorEmissao()));
        boolean mesmaMassa = runs.stream().allMatch(r -> Objects.equals(primeiro.massaCombustivelKgHa(), r.resultado().massaCombustivelKgHa()));
        boolean mesmoFator = runs.stream().allMatch(r -> Objects.equals(primeiro.fatorCombustao(), r.resultado().fatorCombustao()));
        boolean mesmosFatores = runs.stream().allMatch(r -> Objects.equals(primeiro.fatoresEmissao(), r.resultado().fatoresEmissao()));
        LinkedHashSet<String> alertas = new LinkedHashSet<>();
        runs.forEach(r -> alertas.addAll(r.resultado().alertas()));
        return new BiomassaQueimadaResultado(primeiro.versaoMotor(), scale(area), mesmaMassa ? primeiro.massaCombustivelKgHa() : null,
                mesmoTipo ? primeiro.tipoResiduo() : null, mesmoTipo ? primeiro.nomeTipoResiduo() : "VARIA_POR_TALHAO",
                mesmaCategoria ? primeiro.categoriaFatorEmissao() : null, mesmaCategoria ? primeiro.nomeCategoriaFatorEmissao() : "VARIA_POR_TALHAO",
                mesmoFator ? primeiro.fatorCombustao() : null, mesmosFatores ? primeiro.fatoresEmissao() : null,
                scale(massaQueimada), emissoes, detalhes, List.copyOf(alertas));
    }

    private MotorExecucao erro(String mensagem) {
        return new MotorExecucao("BIOMASSA_QUEIMADA", MotorBiomassaQueimada.VERSAO, null,
                json.createArrayNode(), List.of(), null, mensagem, false);
    }

    private BigDecimal decimal(DocumentoAgricola.Medida medida) { return new BigDecimal(medida.valor()); }
    private BigDecimal scale(BigDecimal valor) { return valor.setScale(6, RoundingMode.HALF_UP); }
    private record Run(AdaptadorBiomassaQueimadaCiclo.Escopo escopo, ObjectNode adaptacao,
                       BiomassaQueimadaResultado resultado, String erro, boolean invocacaoReal,
                       ObjectNode subexecucao) { }
}
