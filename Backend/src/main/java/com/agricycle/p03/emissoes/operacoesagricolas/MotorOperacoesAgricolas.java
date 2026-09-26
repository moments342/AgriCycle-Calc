package com.agricycle.p03.emissoes.operacoesagricolas;

import com.agricycle.p03.comum.RotulosCampos;

import com.agricycle.p03.alocacao.CalculadoraAlocacaoCulturas;
import com.agricycle.p03.alocacao.ResultadoAlocacaoCultura;
import com.agricycle.p03.alocacao.ResultadoAlocacaoCulturas;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class MotorOperacoesAgricolas {

    public static final String VERSAO = "operacoes-agricolas-br-v1";
    private final CalculadoraAlocacaoCulturas calculadoraAlocacao;

    public MotorOperacoesAgricolas(CalculadoraAlocacaoCulturas calculadoraAlocacao) {
        this.calculadoraAlocacao = calculadoraAlocacao;
    }
    public OperacoesAgricolasResultado calcular(
            EntradaOperacoesAgricolasRequest entrada,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha as operações agrícolas e seus consumos de combustível antes de calcular.");
        }
        BigDecimal produtividadeKgHa = OperacoesAgricolasMath.exigirPositivo(
                produtividadeTonHa,
                "produtividadeTonHa"
        ).multiply(OperacoesAgricolasMath.MIL);
        boolean detalhado = entrada.operacoes() != null && !entrada.operacoes().isEmpty();
        ResultadoAlocacaoCulturas alocacao = entrada.alocacao() == null
                ? null
                : calculadoraAlocacao.calcular(entrada.alocacao());
        List<ConsumoCombustivelOperacao> consumos = detalhado
                ? normalizarOperacoes(entrada.operacoes(), produtividadeTonHa, alocacao)
                : List.of(normalizarResumo(entrada));
        List<ConsumoCombustivelOperacao> consumosConsolidados = detalhado
                ? consumos.stream().filter(consumo -> consumo.tierOrigem() == OrigemOperacaoAgricola.TIER_2).toList()
                : consumos;
        BigDecimal dieselKgHa = somar(consumosConsolidados, TipoCombustivelOperacao.DIESEL);
        BigDecimal biodieselKgHa = somar(consumosConsolidados, TipoCombustivelOperacao.BIODIESEL);
        List<ConsumoCombustivelOperacao> fontesEmissao = detalhado
                ? consolidarTier2EManterTier3(consumos)
                : consumos;
        List<EmissaoOperacaoAgricola> emissoesCalculadas = new ArrayList<>();
        List<DetalheCalculoOperacoesAgricolas> detalhesCalculados = new ArrayList<>();
        for (ConsumoCombustivelOperacao consumo : fontesEmissao) {
            List<EmissaoOperacaoAgricola> emissoesDoConsumo = calcularEmissoes(consumo, produtividadeKgHa);
            emissoesCalculadas.addAll(emissoesDoConsumo);
            detalhesCalculados.addAll(detalhes(consumo, emissoesDoConsumo));
        }
        List<EmissaoOperacaoAgricola> emissoes = List.copyOf(emissoesCalculadas);
        List<DetalheCalculoOperacoesAgricolas> detalhes = List.copyOf(detalhesCalculados);
        List<String> alertas = detalhado && entrada.combustivelTotalLHa() != null
                ? List.of("O consumo total resumido foi ignorado porque ha operacoes detalhadas informadas.")
                : List.of();

        return new OperacoesAgricolasResultado(
                VERSAO,
                detalhado ? ModoEntradaOperacoesAgricolas.DETALHADO : ModoEntradaOperacoesAgricolas.RESUMIDO,
                OperacoesAgricolasMath.escala(dieselKgHa),
                OperacoesAgricolasMath.escala(biodieselKgHa),
                dividir(dieselKgHa, produtividadeKgHa),
                dividir(biodieselKgHa, produtividadeKgHa),
                OperacoesAgricolasMath.escala(produtividadeKgHa),
                consumos,
                emissoes,
                detalhes,
                alertas
        );
    }

    private ConsumoCombustivelOperacao normalizarResumo(EntradaOperacoesAgricolasRequest entrada) {
        BigDecimal volumeLHa = OperacoesAgricolasMath.exigirPositivo(
                entrada.combustivelTotalLHa(),
                "combustivelTotalLHa"
        );
        BigDecimal fracaoBiodiesel = OperacoesAgricolasMath.fracao(
                entrada.fracaoBiodiesel(),
                "fracaoBiodiesel"
        );
        return consumo(
                "Combustivel total informado",
                null,
                OrigemOperacaoAgricola.RESUMIDO,
                new ConsumoNormalizado(volumeLHa, false),
                fracaoBiodiesel,
                OperacoesAgricolasMath.UM
        );
    }

    private List<ConsumoCombustivelOperacao> normalizarOperacoes(
            List<OperacaoAgricolaRequest> operacoes,
            BigDecimal produtividadeTonHa,
            ResultadoAlocacaoCulturas alocacao
    ) {
        List<ConsumoCombustivelOperacao> consumos = new ArrayList<>();
        for (int indice = 0; indice < operacoes.size(); indice++) {
            OperacaoAgricolaRequest operacao = operacoes.get(indice);
            String campo = "operacoes[" + indice + "]";
            if (operacao == null) {
                throw new IllegalArgumentException(RotulosCampos.nome(campo) + " deve ser informada.");
            }
            if (operacao.nomeOperacao() == null || operacao.nomeOperacao().isBlank()) {
                throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe o nome da operação.");
            }
            if (operacao.tier() == null) {
                throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": selecione o método de cálculo, Tier 2 ou Tier 3.");
            }
            ConsumoNormalizado consumoNormalizado = consumoNormalizado(operacao, produtividadeTonHa, campo);
            BigDecimal fracaoBiodiesel = OperacoesAgricolasMath.fracao(
                    operacao.fracaoBiodiesel(),
                    campo + ".fracaoBiodiesel"
            );
            BigDecimal fatorAlocacao = fatorAlocacao(operacao, alocacao, campo);
            consumos.add(consumo(
                    operacao.nomeOperacao().trim(),
                    textoOuNulo(operacao.equipamento()),
                    OrigemOperacaoAgricola.valueOf(operacao.tier().name()),
                    consumoNormalizado,
                    fracaoBiodiesel,
                    fatorAlocacao
            ));
        }
        return List.copyOf(consumos);
    }

    private ConsumoNormalizado consumoNormalizado(
            OperacaoAgricolaRequest operacao,
            BigDecimal produtividadeTonHa,
            String campo
    ) {
        BigDecimal consumo = OperacoesAgricolasMath.exigirPositivo(
                operacao.consumoCombustivel(),
                campo + ".consumoCombustivel"
        );
        if (operacao.unidadeConsumo() == null) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": selecione a unidade do consumo de combustível.");
        }
        if (operacao.unidadeConsumo() == UnidadeConsumoCombustivel.L_HA) {
            return new ConsumoNormalizado(consumo, false);
        }
        if (operacao.unidadeConsumo() == UnidadeConsumoCombustivel.KG_HA) {
            return new ConsumoNormalizado(consumo, true);
        }
        BigDecimal rendimento = OperacoesAgricolasMath.exigirPositivo(
                operacao.rendimentoOperacional(),
                campo + ".rendimentoOperacional"
        );
        if (operacao.unidadeRendimento() == null) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": selecione a unidade do rendimento operacional para converter o consumo em L/h.");
        }
        BigDecimal litrosPorUnidade = consumo.divide(
                rendimento,
                OperacoesAgricolasMath.SCALE,
                RoundingMode.HALF_UP
        );
        BigDecimal volumeLHa = operacao.unidadeRendimento() == UnidadeRendimentoOperacional.HA_H
                ? litrosPorUnidade
                : litrosPorUnidade.multiply(produtividadeTonHa);
        return new ConsumoNormalizado(volumeLHa, false);
    }

    private ConsumoCombustivelOperacao consumo(
            String operacao,
            String equipamento,
            OrigemOperacaoAgricola tier,
            ConsumoNormalizado consumoNormalizado,
            BigDecimal fracaoBiodiesel,
            BigDecimal fatorAlocacao
    ) {
        BigDecimal dieselKgHa = consumoNormalizado.valorPorHa()
                .multiply(OperacoesAgricolasMath.UM.subtract(fracaoBiodiesel));
        BigDecimal biodieselKgHa = consumoNormalizado.valorPorHa().multiply(fracaoBiodiesel);
        if (!consumoNormalizado.massaKg()) {
            dieselKgHa = dieselKgHa.multiply(OperacoesAgricolasMath.DENSIDADE_DIESEL);
            biodieselKgHa = biodieselKgHa.multiply(OperacoesAgricolasMath.DENSIDADE_BIODIESEL);
        }
        dieselKgHa = dieselKgHa.multiply(fatorAlocacao);
        biodieselKgHa = biodieselKgHa.multiply(fatorAlocacao);
        return new ConsumoCombustivelOperacao(
                operacao,
                equipamento,
                tier,
                consumoNormalizado.massaKg() ? null : OperacoesAgricolasMath.escala(consumoNormalizado.valorPorHa()),
                consumoNormalizado.massaKg() ? OperacoesAgricolasMath.escala(consumoNormalizado.valorPorHa()) : null,
                OperacoesAgricolasMath.escala(dieselKgHa),
                OperacoesAgricolasMath.escala(biodieselKgHa),
                OperacoesAgricolasMath.escala(fracaoBiodiesel),
                OperacoesAgricolasMath.escala(fatorAlocacao)
        );
    }

    private BigDecimal fatorAlocacao(
            OperacaoAgricolaRequest operacao,
            ResultadoAlocacaoCulturas alocacao,
            String campo
    ) {
        if (alocacao == null) {
            return OperacoesAgricolasMath.naoNegativoOuUm(
                    operacao.fatorAlocacao(),
                    campo + ".fatorAlocacao"
            );
        }
        ResultadoAlocacaoCultura cultura = alocacao.exigir(operacao.alvoAlocacao());
        BigDecimal anosOperacao = OperacoesAgricolasMath.exigirPositivo(
                operacao.anosOperacao(),
                campo + ".anosOperacao"
        );
        BigDecimal ajusteTemporal = alocacao.anosTotais().divide(
                anosOperacao,
                OperacoesAgricolasMath.SCALE,
                RoundingMode.HALF_UP
        );
        return cultura.fatorAlocacao().multiply(ajusteTemporal);
    }

    private List<ConsumoCombustivelOperacao> consolidarTier2EManterTier3(
            List<ConsumoCombustivelOperacao> consumos
    ) {
        List<ConsumoCombustivelOperacao> fontes = new ArrayList<>();
        List<ConsumoCombustivelOperacao> tier2 = consumos.stream()
                .filter(consumo -> consumo.tierOrigem() == OrigemOperacaoAgricola.TIER_2)
                .toList();
        if (!tier2.isEmpty()) {
            fontes.add(new ConsumoCombustivelOperacao(
                    "Combustiveis Tier 2",
                    null,
                    OrigemOperacaoAgricola.TIER_2,
                    somarCampo(tier2, ConsumoCombustivelOperacao::volumeNormalizadoLHa),
                    somarCampo(tier2, ConsumoCombustivelOperacao::massaTotalNormalizadaKgHa),
                    OperacoesAgricolasMath.escala(somar(tier2, TipoCombustivelOperacao.DIESEL)),
                    OperacoesAgricolasMath.escala(somar(tier2, TipoCombustivelOperacao.BIODIESEL)),
                    null,
                    null
            ));
        }
        consumos.stream()
                .filter(consumo -> consumo.tierOrigem() == OrigemOperacaoAgricola.TIER_3)
                .forEach(fontes::add);
        return List.copyOf(fontes);
    }

    private BigDecimal somarCampo(
            List<ConsumoCombustivelOperacao> consumos,
            java.util.function.Function<ConsumoCombustivelOperacao, BigDecimal> campo
    ) {
        List<BigDecimal> valores = consumos.stream().map(campo).filter(java.util.Objects::nonNull).toList();
        return valores.isEmpty()
                ? null
                : OperacoesAgricolasMath.escala(valores.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private BigDecimal somar(
            List<ConsumoCombustivelOperacao> consumos,
            TipoCombustivelOperacao tipoCombustivel
    ) {
        return consumos.stream()
                .map(consumo -> tipoCombustivel == TipoCombustivelOperacao.DIESEL
                        ? consumo.dieselKgHa()
                        : consumo.biodieselKgHa())
                .reduce(OperacoesAgricolasMath.ZERO, BigDecimal::add);
    }

    private List<EmissaoOperacaoAgricola> calcularEmissoes(
            ConsumoCombustivelOperacao consumo,
            BigDecimal produtividadeKgHa
    ) {
        List<EmissaoOperacaoAgricola> emissoes = new ArrayList<>();
        for (FatorEmissaoOperacao fator : CatalogoFatoresEmissaoOperacao.todos()) {
            BigDecimal massaCombustivel = fator.tipoCombustivel() == TipoCombustivelOperacao.DIESEL
                    ? consumo.dieselKgHa()
                    : consumo.biodieselKgHa();
            BigDecimal emissaoKgHa = massaCombustivel
                    .multiply(fator.gramasPorKgCombustivel())
                    .divide(OperacoesAgricolasMath.MIL, OperacoesAgricolasMath.SCALE, RoundingMode.HALF_UP);
            emissoes.add(new EmissaoOperacaoAgricola(
                    consumo.operacao(),
                    fator.poluente(),
                    OperacoesAgricolasMath.escala(emissaoKgHa),
                    dividir(emissaoKgHa, produtividadeKgHa),
                    consumo.tierOrigem(),
                    fator.tipoCombustivel()
            ));
        }
        return List.copyOf(emissoes);
    }

    private List<DetalheCalculoOperacoesAgricolas> detalhes(
            ConsumoCombustivelOperacao consumo,
            List<EmissaoOperacaoAgricola> emissoes
    ) {
        return emissoes.stream().map(emissao -> {
            Map<String, Object> valores = new LinkedHashMap<>();
            valores.put("tipoCombustivel", emissao.tipoCombustivel());
            valores.put("tierOrigem", emissao.tierOrigem());
            valores.put("volumeNormalizadoLHa", consumo.volumeNormalizadoLHa());
            valores.put("massaTotalNormalizadaKgHa", consumo.massaTotalNormalizadaKgHa());
            valores.put("massaCombustivelKgHa", emissao.tipoCombustivel() == TipoCombustivelOperacao.DIESEL
                    ? consumo.dieselKgHa()
                    : consumo.biodieselKgHa());
            valores.put("emissaoKgPorKgProduto", emissao.emissaoKgPorKgProduto());
            return new DetalheCalculoOperacoesAgricolas(
                    emissao.operacaoOuCombustivel() + ":" + emissao.poluente().name(),
                    emissao.emissaoKgHa(),
                    valores
            );
        }).toList();
    }

    private BigDecimal dividir(BigDecimal numerador, BigDecimal denominador) {
        return numerador.divide(denominador, OperacoesAgricolasMath.SCALE, RoundingMode.HALF_UP);
    }

    private String textoOuNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private record ConsumoNormalizado(BigDecimal valorPorHa, boolean massaKg) {
    }
}
