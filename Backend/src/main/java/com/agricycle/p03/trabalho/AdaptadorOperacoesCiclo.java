package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.RotulosCampos;

import com.agricycle.p03.alocacao.CalculadoraAlocacaoCulturas;
import com.agricycle.p03.alocacao.LinhaAlocacaoCulturaRequest;
import com.agricycle.p03.alocacao.ResultadoAlocacaoCultura;
import com.agricycle.p03.alocacao.ResultadoAlocacaoCulturas;
import com.agricycle.p03.alocacao.SistemaAlocacaoCulturasRequest;
import com.agricycle.p03.alocacao.TratamentoCargaAlocacao;
import com.agricycle.p03.emissoes.operacoesagricolas.EntradaOperacoesAgricolasRequest;
import com.agricycle.p03.emissoes.operacoesagricolas.OperacaoAgricolaRequest;
import com.agricycle.p03.emissoes.operacoesagricolas.OperacoesAgricolasResultado;
import com.agricycle.p03.emissoes.operacoesagricolas.TierOperacaoAgricola;
import com.agricycle.p03.emissoes.operacoesagricolas.UnidadeConsumoCombustivel;
import com.agricycle.p03.emissoes.operacoesagricolas.UnidadeRendimentoOperacional;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Converte o bloco schema 8 para o motor existente e congela suas origens. */
@Component
class AdaptadorOperacoesCiclo {
    static final String VERSAO = "ciclo-operacoes-agricolas-v2";
    static final String MAPEAMENTO = "operacoes-agricolas-canonico-v2";

    private final RequisitosOperacoesCiclo requisitos;
    private final ObjectMapper json;
    private final CalculadoraAlocacaoCulturas calculadora;

    AdaptadorOperacoesCiclo(ObjectMapper json, CalculadoraAlocacaoCulturas calculadora, RequisitosOperacoesCiclo requisitos) {
        this.requisitos = requisitos;
        this.json = json;
        this.calculadora = calculadora;
    }

    record Plano(EntradaOperacoesAgricolasRequest entrada, BigDecimal produtividadeTonHa, ObjectNode adaptacao,
                 ResultadoAlocacaoCulturas resultadoAlocacao) { }

    Plano planejar(DocumentoAgricola documento) {
        DocumentoAgricola.OperacoesCiclo bloco = documento.operacoes();
        if (bloco == null) return null;
        requisitos.exigir(documento);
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
        adaptacao.putObject("mapeamentoDieselBx").put("projecaoLegada", "NAO_CALCULADA");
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

    /** ADR 0027: projeção de leitura, sem criar uma terceira contribuição de combustível. */
    void registrarMapeamentoDieselBx(Plano plano, OperacoesAgricolasResultado resultado) {
        ObjectNode adaptacao = plano.adaptacao();
        ObjectNode bx = adaptacao.putObject("mapeamentoDieselBx")
                .put("versao", "diesel-bx-massa-v1")
                .put("componentes", "VALIDADO")
                .put("fonteCombustivel", "' Input Data'!C926")
                .put("regra", "SOMA_MASSAS_COMPONENTES_JA_ALOCADAS")
                .put("geraContribuicao", false)
                .put("escopo", adaptacao.path("modo").asText().equals("RESUMIDO") ? "RESUMIDO" : "TIER_2");
        bx.putObject("referencias")
                .put("fracaoBiodieselResumo", "' Input Data'!D926")
                .put("dieselKgHa", "Vehicle_Fuel_emissions!B2")
                .put("biodieselKgHa", "Vehicle_Fuel_emissions!B4")
                .put("dieselKgPorKgProduto", "Vehicle_Fuel_emissions!B3")
                .put("biodieselKgPorKgProduto", "Vehicle_Fuel_emissions!B5")
                .put("orientacaoTiers", "Guidance!E134");
        ArrayNode origemIds = bx.putArray("origemIds");
        for (var origem : adaptacao.path("origensOperacoes")) {
            if ("RESUMO".equals(origem.path("tipo").asText()) || "TIER_2".equals(origem.path("tier").asText()))
                origemIds.add(origem.path("id").asText());
        }
        if (origemIds.isEmpty()) {
            bx.put("projecaoLegada", "NAO_APLICAVEL")
                    .put("mensagem", "Os consumos Tier 3 permanecem nas operações individuais; não compõem o subtotal de Diesel (BX).");
            return;
        }
        // Os totais do motor incluem somente resumo ou Tier 2, com alocação já aplicada.
        BigDecimal massa = resultado.dieselKgHa().add(resultado.biodieselKgHa());
        BigDecimal volume = "RESUMIDO".equals(bx.path("escopo").asText())
                ? plano.entrada().combustivelTotalLHa()
                : resultado.dieselKgHa().divide(new BigDecimal("0.85"), 12, RoundingMode.HALF_UP)
                    .add(resultado.biodieselKgHa().divide(new BigDecimal("0.88"), 12, RoundingMode.HALF_UP));
        bx.put("projecaoLegada", "VALIDADA_EM_MASSA")
                .put("dieselKgHa", resultado.dieselKgHa()).put("biodieselKgHa", resultado.biodieselKgHa())
                .put("massaKgHa", massa)
                .put("massaKgCiclo", massa.multiply(adaptacao.path("areaHa").decimalValue()))
                .put("massaKgPorKgProduto", massa.divide(resultado.produtividadeKgHa(), 12, RoundingMode.HALF_UP))
                .put("mensagem", "Diesel (BX) expresso em massa pela soma dos componentes. O volume legado permanece identificado em litros para auditoria.");
        bx.putObject("legado").put("celula", "BR - LCI!D787")
                .put("precedente", "' Input Data'!I926")
                .put("fonteUnidadeVolume", "' Input Data'!C923")
                .put("fonteUnidadeRotulo", "BR - LCI!C785")
                .put("origemValor", "RECONSTRUCAO_REGRA_PARA_DADOS_DO_CICLO")
                .put("volumeLHa", volume).put("unidadeEfetiva", "L/ha").put("unidadeRotulo", "kg/ha")
                .put("situacao", "DIVERGENCIA_UNIDADE")
                .put("regra", "RESUMIDO".equals(bx.path("escopo").asText())
                        ? "VOLUME_INFORMADO" : "MASSA_DIESEL_DIV_0_85_MAIS_MASSA_BIODIESEL_DIV_0_88");
    }

    private SistemaAlocacaoCulturasRequest mapearSistema(DocumentoAgricola.SistemaAlocacaoOperacoes sistema) {
        if (sistema == null) throw new IllegalArgumentException("Informe como o consumo será distribuído entre as culturas.");
        BigDecimal anos = decimalOpcional(sistema.anosSistema(), null);
        LocalDate inicio = dataOpcional(sistema.dataPlantioPrimeiraCultura());
        LocalDate fim = dataOpcional(sistema.dataColheitaUltimaCultura());
        List<LinhaAlocacaoCulturaRequest> culturas = sistema.culturas().stream().map(linha -> new LinhaAlocacaoCulturaRequest(
                linha.nomeCultura(), decimalOpcional(linha.fracaoArea(), null), decimalOpcional(linha.diasInformados(), null),
                decimalOpcional(linha.diasPadrao(), null), TratamentoCargaAlocacao.valueOf(linha.tratamento().name()))).toList();
        return new SistemaAlocacaoCulturasRequest(anos, inicio, fim, culturas);
    }

    private UnidadeConsumoCombustivel unidadeConsumo(String unidade) {
        return switch (unidade) { case "L/ha" -> UnidadeConsumoCombustivel.L_HA; case "kg/ha" -> UnidadeConsumoCombustivel.KG_HA; case "L/h" -> UnidadeConsumoCombustivel.L_H; default -> throw new IllegalArgumentException("Selecione uma unidade de consumo disponível: L/ha, kg/ha ou L/h."); };
    }

    private UnidadeRendimentoOperacional unidadeRendimento(String unidade) {
        return switch (unidade) { case "ha/h" -> UnidadeRendimentoOperacional.HA_H; case "t/h" -> UnidadeRendimentoOperacional.T_H; default -> throw new IllegalArgumentException("Selecione uma unidade de rendimento disponível: ha/h ou t/h."); };
    }

    private BigDecimal decimal(String valor, String campo) {
        BigDecimal numero = decimalOpcional(valor, null);
        if (numero == null) throw new IllegalArgumentException(RotulosCampos.nome(campo) + " deve ser um decimal.");
        return numero;
    }

    private BigDecimal decimalOpcional(String valor, BigDecimal padrao) {
        if (valor == null || valor.isBlank()) return padrao;
        try { return new BigDecimal(valor); } catch (NumberFormatException erro) { throw new IllegalArgumentException("Confira o número informado nas operações agrícolas e as casas decimais permitidas."); }
    }

    private LocalDate dataOpcional(String valor) {
        if (valor == null || valor.isBlank()) return null;
        try { return LocalDate.parse(valor); } catch (java.time.format.DateTimeParseException erro) { throw new IllegalArgumentException("Confira as datas da alocação entre culturas. Informe uma data válida no calendário."); }
    }
}
