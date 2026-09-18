package com.agricycle.p03.trabalho;

import com.agricycle.p03.alocacao.CalculadoraAlocacaoCulturas;
import com.agricycle.p03.alocacao.LinhaAlocacaoCulturaRequest;
import com.agricycle.p03.alocacao.ResultadoAlocacaoCultura;
import com.agricycle.p03.alocacao.ResultadoAlocacaoCulturas;
import com.agricycle.p03.alocacao.SistemaAlocacaoCulturasRequest;
import com.agricycle.p03.alocacao.TratamentoCargaAlocacao;
import com.agricycle.p03.emissoes.operacoesagricolas.EntradaOperacoesAgricolasRequest;
import com.agricycle.p03.emissoes.operacoesagricolas.OperacaoAgricolaRequest;
import com.agricycle.p03.emissoes.operacoesagricolas.TierOperacaoAgricola;
import com.agricycle.p03.emissoes.operacoesagricolas.UnidadeConsumoCombustivel;
import com.agricycle.p03.emissoes.operacoesagricolas.UnidadeRendimentoOperacional;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Converte o bloco schema 8 para o motor existente e congela suas origens. */
@Component
class AdaptadorOperacoesCiclo {
    static final String VERSAO = "ciclo-operacoes-agricolas-v1";
    static final String MAPEAMENTO = "operacoes-agricolas-canonico-v1";

    private final ObjectMapper json;
    private final CalculadoraAlocacaoCulturas calculadora;

    AdaptadorOperacoesCiclo(ObjectMapper json, CalculadoraAlocacaoCulturas calculadora) {
        this.json = json;
        this.calculadora = calculadora;
    }

    record Plano(EntradaOperacoesAgricolasRequest entrada, BigDecimal produtividadeTonHa, ObjectNode adaptacao,
                 ResultadoAlocacaoCulturas resultadoAlocacao) { }

    Plano planejar(DocumentoAgricola documento) {
        DocumentoAgricola.OperacoesCiclo bloco = documento.operacoes();
        if (bloco == null) return null;
        BigDecimal area = decimal(documento.area().valor(), "Área do Ciclo");
        BigDecimal producaoTon = decimal(documento.producaoTotal().valor(), "Produção do Ciclo");
        if ("kg".equals(documento.producaoTotal().unidade())) producaoTon = producaoTon.movePointLeft(3);
        BigDecimal produtividadeTonHa = producaoTon.divide(area, 12, java.math.RoundingMode.HALF_UP);
        ResultadoAlocacaoCulturas alocacaoCalculada = null;
        SistemaAlocacaoCulturasRequest alocacao = null;
        if (bloco.modo() == DocumentoAgricola.ModoOperacoes.DETALHADO
                && bloco.modoAlocacao() == DocumentoAgricola.ModoAlocacaoOperacoes.AVANCADA) {
            alocacao = mapearSistema(bloco.alocacao());
            alocacaoCalculada = calculadora.calcular(alocacao);
        }

        ObjectNode adaptacao = json.createObjectNode()
                .put("versaoAdaptador", VERSAO)
                .put("modo", bloco.modo().name())
                .put("modoAlocacao", bloco.modoAlocacao().name())
                .put("areaHa", area)
                .put("producaoTon", producaoTon)
                .put("produtividadeTonHa", produtividadeTonHa)
                .put("baseTemporal", "CICLO")
                .put("versaoMapeamento", MAPEAMENTO);
        ObjectNode dieselBx = adaptacao.putObject("mapeamentoDieselBx")
                .put("fonteCombustivel", "Input Data!C926; Vehicle_Fuel_emissions!C8:C13")
                .put("componentes", "VALIDADO")
                .put("projecaoLegada", "BLOQUEADO_UNIDADE")
                .put("codigoBloqueio", "MAPEAMENTO_DIESEL_BX_PENDENTE")
                .put("mensagem", "Input Data!C926/I926 está em litros, enquanto BR - LCI!C785/D787 rotula kg; a projeção legada não é convertida nem validada.");
        ArrayNode origens = adaptacao.putArray("origensOperacoes");
        ArrayNode origensAplicacoes = adaptacao.putArray("origensAplicacoes");

        EntradaOperacoesAgricolasRequest entrada;
        if (bloco.modo() == DocumentoAgricola.ModoOperacoes.RESUMIDO) {
            DocumentoAgricola.ResumoOperacoes resumo = bloco.resumo();
            BigDecimal fracao = decimal(resumo.fracaoBiodiesel(), "operacoes.resumo.fracaoBiodiesel");
            entrada = new EntradaOperacoesAgricolasRequest(decimal(resumo.consumo().valor(), "operacoes.resumo.consumo"), fracao, List.of(), null);
            ObjectNode origem = json.createObjectNode().put("id", resumo.id().toString())
                    .put("tipo", "RESUMO").put("fonte", resumo.fonte()).put("fracaoBiodiesel", fracao)
                    .set("consumo", json.valueToTree(resumo.consumo()));
            origens.add(origem);
            origensAplicacoes.add(origem.deepCopy());
            adaptacao.set("resumo", origem.deepCopy());
        } else {
            List<OperacaoAgricolaRequest> operacoes = new ArrayList<>();
            for (int indice = 0; indice < bloco.operacoes().size(); indice++) {
                DocumentoAgricola.Operacao operacao = bloco.operacoes().get(indice);
                BigDecimal fracao = decimal(operacao.fracaoBiodiesel(), "operacoes.fracaoBiodiesel");
                BigDecimal fator = bloco.modoAlocacao() == DocumentoAgricola.ModoAlocacaoOperacoes.MANUAL
                        ? decimal(operacao.fatorAlocacao(), "operacoes.fatorAlocacao")
                        : bloco.modoAlocacao() == DocumentoAgricola.ModoAlocacaoOperacoes.SIMPLES ? BigDecimal.ONE : null;
                operacoes.add(new OperacaoAgricolaRequest(
                        operacao.nomeOperacao(), TierOperacaoAgricola.valueOf(operacao.tier().name()),
                        decimal(operacao.consumo().valor(), "operacoes.consumo"), unidadeConsumo(operacao.consumo().unidade()),
                        operacao.rendimento() == null ? null : decimal(operacao.rendimento().valor(), "operacoes.rendimento"),
                        operacao.rendimento() == null ? null : unidadeRendimento(operacao.rendimento().unidade()), fracao,
                        fator, operacao.alvoAlocacao(), decimalOpcional(operacao.anosOperacao(), null), operacao.equipamento()));
                ObjectNode origem = json.createObjectNode().put("id", operacao.id().toString()).put("ordemOperacao", indice)
                        .put("nomeOperacao", operacao.nomeOperacao()).put("tier", operacao.tier().name())
                        .put("fonte", operacao.fonte()).put("fracaoBiodiesel", fracao)
                        .set("consumo", json.valueToTree(operacao.consumo()));
                if (operacao.rendimento() != null) origem.set("rendimento", json.valueToTree(operacao.rendimento()));
                if (operacao.equipamento() != null) origem.put("equipamento", operacao.equipamento());
                if (operacao.alvoAlocacao() != null) origem.put("alvoAlocacao", operacao.alvoAlocacao());
                if (operacao.anosOperacao() != null) origem.put("anosOperacao", operacao.anosOperacao());
                if (fator != null) origem.put("fatorAlocacaoInformado", fator);
                if (alocacaoCalculada != null) {
                    ResultadoAlocacaoCultura linha = alocacaoCalculada.exigir(operacao.alvoAlocacao());
                    BigDecimal anosOperacao = decimal(operacao.anosOperacao(), "operacoes.anosOperacao");
                    BigDecimal ajusteTemporal = alocacaoCalculada.anosTotais().divide(anosOperacao, 12, java.math.RoundingMode.HALF_UP);
                    origem.put("anosSistemaCalculados", alocacaoCalculada.anosTotais())
                            .put("cargaAlocacao", linha.cargaCultura())
                            .put("fatorAlocacaoCalculado", linha.fatorAlocacao())
                            .put("ajusteTemporal", ajusteTemporal)
                            .put("fatorAlocacaoEfetivo", linha.fatorAlocacao().multiply(ajusteTemporal));
                } else origem.put("fatorAlocacaoCalculado", fator == null ? BigDecimal.ONE : fator);
                origens.add(origem);
                origensAplicacoes.add(origem.deepCopy());
            }
            entrada = new EntradaOperacoesAgricolasRequest(null, null, List.copyOf(operacoes), alocacao);
            adaptacao.set("alocacaoEntrada", json.valueToTree(alocacao));
        }
        if (alocacaoCalculada != null) {
            ObjectNode resultado = json.createObjectNode().put("anosTotais", alocacaoCalculada.anosTotais());
            ArrayNode culturas = resultado.putArray("culturas");
            for (ResultadoAlocacaoCultura linha : alocacaoCalculada.culturas()) {
                culturas.addObject().put("nomeCultura", linha.nomeCultura()).put("cargaCultura", linha.cargaCultura()).put("fatorAlocacao", linha.fatorAlocacao());
            }
            adaptacao.set("alocacaoCalculada", resultado);
        }
        adaptacao.set("origens", origens.deepCopy());
        return new Plano(entrada, produtividadeTonHa, adaptacao, alocacaoCalculada);
    }

    private SistemaAlocacaoCulturasRequest mapearSistema(DocumentoAgricola.SistemaAlocacaoOperacoes sistema) {
        if (sistema == null) throw new IllegalArgumentException("Sistema de alocação não foi informado.");
        BigDecimal anos = decimalOpcional(sistema.anosSistema(), null);
        LocalDate inicio = dataOpcional(sistema.dataPlantioPrimeiraCultura());
        LocalDate fim = dataOpcional(sistema.dataColheitaUltimaCultura());
        List<LinhaAlocacaoCulturaRequest> culturas = sistema.culturas().stream().map(linha -> new LinhaAlocacaoCulturaRequest(
                linha.nomeCultura(), decimalOpcional(linha.fracaoArea(), null), decimalOpcional(linha.diasInformados(), null),
                decimalOpcional(linha.diasPadrao(), null), TratamentoCargaAlocacao.valueOf(linha.tratamento().name()))).toList();
        return new SistemaAlocacaoCulturasRequest(anos, inicio, fim, culturas);
    }

    private UnidadeConsumoCombustivel unidadeConsumo(String unidade) {
        return switch (unidade) { case "L/ha" -> UnidadeConsumoCombustivel.L_HA; case "kg/ha" -> UnidadeConsumoCombustivel.KG_HA; case "L/h" -> UnidadeConsumoCombustivel.L_H; default -> throw new IllegalArgumentException("Unidade de consumo não permitida: " + unidade); };
    }

    private UnidadeRendimentoOperacional unidadeRendimento(String unidade) {
        return switch (unidade) { case "ha/h" -> UnidadeRendimentoOperacional.HA_H; case "t/h" -> UnidadeRendimentoOperacional.T_H; default -> throw new IllegalArgumentException("Unidade de rendimento não permitida: " + unidade); };
    }

    private BigDecimal decimal(String valor, String campo) {
        BigDecimal numero = decimalOpcional(valor, null);
        if (numero == null) throw new IllegalArgumentException(campo + " deve ser um decimal.");
        return numero;
    }

    private BigDecimal decimalOpcional(String valor, BigDecimal padrao) {
        if (valor == null || valor.isBlank()) return padrao;
        try { return new BigDecimal(valor); } catch (NumberFormatException erro) { throw new IllegalArgumentException("Valor decimal inválido: " + valor); }
    }

    private LocalDate dataOpcional(String valor) {
        if (valor == null || valor.isBlank()) return null;
        try { return LocalDate.parse(valor); } catch (java.time.format.DateTimeParseException erro) { throw new IllegalArgumentException("Data de alocação inválida: " + valor); }
    }
}
