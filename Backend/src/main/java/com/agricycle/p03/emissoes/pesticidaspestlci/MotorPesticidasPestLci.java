package com.agricycle.p03.emissoes.pesticidaspestlci;

import com.agricycle.p03.emissoes.territorializacao.CatalogoFatoresRegionais;
import com.agricycle.p03.emissoes.territorializacao.FatorRegional;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class MotorPesticidasPestLci {

    public static final String VERSAO = "pesticidas-pestlci-br";
    private static final String ORIGEM_FATOR_REGIONAL = "BR_CALC_VLOOKUP_INDEX_14_AGRICULTURAL_SOIL_FACTOR";
    private static final String SEM_UNIDADE_TERRITORIAL = "SEM_UNIDADE_TERRITORIAL";
    private static final String DISTRIBUICAO_INICIAL = "DISTRIBUICAO_INICIAL";
    private static final String EMISSAO_SECUNDARIA = "EMISSAO_SECUNDARIA";
    private static final String DISTRIBUICAO_INICIAL_CAMPO_MAIS_OFF_FIELD = "DISTRIBUICAO_INICIAL_CAMPO_MAIS_OFF_FIELD";
    private static final String EMISSAO_SECUNDARIA_CAMPO_MAIS_OFF_FIELD = "EMISSAO_SECUNDARIA_CAMPO_MAIS_OFF_FIELD";
    private static final String NAO_INFORMADO = "NAO_INFORMADO";

    private final CatalogoFatoresRegionais catalogoFatoresRegionais;

    public MotorPesticidasPestLci() {
        this(CatalogoFatoresRegionais.padrao());
    }

    MotorPesticidasPestLci(CatalogoFatoresRegionais catalogoFatoresRegionais) {
        this.catalogoFatoresRegionais = catalogoFatoresRegionais;
    }

    public PesticidasPestLciResultado calcular(
            EntradaPesticidasPestLciRequest entrada,
            BigDecimal hectaresTalhao,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha os resultados externos do PestLCI antes de continuar.");
        }
        BigDecimal hectares = PesticidasPestLciMath.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BigDecimal produtividadeTon = PesticidasPestLciMath.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");
        BigDecimal produtividadeKgHa = produtividadeTon.multiply(PesticidasPestLciMath.MIL);
        List<PesticidaPestLciAplicacaoRequest> aplicacoesEntrada = entrada.aplicacoes() == null
                ? List.of()
                : entrada.aplicacoes();
        if (aplicacoesEntrada.isEmpty()) {
            throw new IllegalArgumentException("Adicione pelo menos uma aplicação de defensivo com resultados do PestLCI.");
        }
        validarNaoNegativos(aplicacoesEntrada);

        BigDecimal fatorRegional = fatorRegional(entrada.unidadeTerritorialRegional());
        List<String> alertas = new ArrayList<>();
        if (!temUnidadeRegional(entrada.unidadeTerritorialRegional())) {
            alertas.add("A região não foi informada e o fator regional do PestLCI ficou em zero pela regra desta referência. Esse zero não comprova ausência de emissões. Selecione a região e confira os resultados externos.");
        }

        List<PesticidaPestLciResultado> aplicacoes = new ArrayList<>();
        List<DetalheCalculoPesticidasPestLci> detalhes = new ArrayList<>();
        for (PesticidaPestLciAplicacaoRequest aplicacao : aplicacoesEntrada) {
            PesticidaPestLciResultado resultadoAplicacao = calcularAplicacao(
                    aplicacao,
                    fatorRegional,
                    hectares,
                    produtividadeKgHa,
                    detalhes
            );
            aplicacoes.add(resultadoAplicacao);
            if (resultadoAplicacao.totalKgHa().compareTo(PesticidasPestLciMath.ZERO) == 0) {
                alertas.add("Pesticida " + nomePesticida(aplicacao) + " resultou em zero. Confira a região, as unidades e os valores importados do PestLCI antes de interpretar esse resultado.");
            }
        }

        BigDecimal totalKgHa = aplicacoes.stream()
                .map(PesticidaPestLciResultado::totalKgHa)
                .reduce(PesticidasPestLciMath.ZERO, BigDecimal::add);
        BigDecimal totalKgTalhao = totalKgHa.multiply(hectares);
        BigDecimal totalKgPorKgProduto = totalKgHa.divide(produtividadeKgHa, PesticidasPestLciMath.SCALE, RoundingMode.HALF_UP);

        return new PesticidasPestLciResultado(
                VERSAO,
                textoOuNulo(entrada.unidadeTerritorialRegional()),
                PesticidasPestLciMath.escala(fatorRegional),
                temUnidadeRegional(entrada.unidadeTerritorialRegional()) ? ORIGEM_FATOR_REGIONAL : SEM_UNIDADE_TERRITORIAL,
                PesticidasPestLciMath.escala(totalKgHa),
                PesticidasPestLciMath.escala(totalKgTalhao),
                PesticidasPestLciMath.escala(totalKgPorKgProduto),
                PesticidasPestLciMath.escala(hectares),
                PesticidasPestLciMath.escala(produtividadeKgHa),
                aplicacoes,
                detalhes,
                alertas
        );
    }

    private PesticidaPestLciResultado calcularAplicacao(
            PesticidaPestLciAplicacaoRequest aplicacao,
            BigDecimal fatorRegional,
            BigDecimal hectares,
            BigDecimal produtividadeKgHa,
            List<DetalheCalculoPesticidasPestLci> detalhes
    ) {
        List<CompartimentoCalculado> calculados = List.of(
                compartimento(CompartimentoPestLci.AIR, inicial(aplicacao).airKgHa(), secundaria(aplicacao).airKgHa(), fatorRegional, hectares, produtividadeKgHa),
                compartimentoSoloCampoComOffField(
                        inicial(aplicacao).fieldSoilSurfaceKgHa(),
                        inicial(aplicacao).offFieldSurfaceKgHa(),
                        secundaria(aplicacao).fieldSoilKgHa(),
                        secundaria(aplicacao).offFieldSurfacesKgHa(),
                        fatorRegional,
                        hectares,
                        produtividadeKgHa
                ),
                compartimento(CompartimentoPestLci.LEAF_SURFACE, inicial(aplicacao).leafSurfaceKgHa(), secundaria(aplicacao).fieldCropLeafSurfacesKgHa(), fatorRegional, hectares, produtividadeKgHa),
                compartimento(CompartimentoPestLci.OFF_FIELD_SURFACE, inicial(aplicacao).offFieldSurfaceKgHa(), secundaria(aplicacao).offFieldSurfacesKgHa(), fatorRegional, hectares, produtividadeKgHa),
                compartimento(CompartimentoPestLci.GROUNDWATER, null, secundaria(aplicacao).groundwaterKgHa(), fatorRegional, hectares, produtividadeKgHa),
                compartimento(CompartimentoPestLci.LEAF_UPTAKE, null, secundaria(aplicacao).leafUptakeKgHa(), fatorRegional, hectares, produtividadeKgHa),
                compartimento(CompartimentoPestLci.FIELD_SOIL_AND_CROP_DEGRADATION, null, secundaria(aplicacao).fieldSoilAndCropDegradationKgHa(), fatorRegional, hectares, produtividadeKgHa)
        );
        List<PestLciCompartimentoResultado> compartimentos = calculados.stream()
                .map(CompartimentoCalculado::resultado)
                .toList();
        BigDecimal totalKgHa = compartimentos.stream()
                .map(PestLciCompartimentoResultado::emissaoKgHa)
                .reduce(PesticidasPestLciMath.ZERO, BigDecimal::add);
        BigDecimal totalKgTalhao = totalKgHa.multiply(hectares);
        BigDecimal totalKgPorKgProduto = totalKgHa.divide(produtividadeKgHa, PesticidasPestLciMath.SCALE, RoundingMode.HALF_UP);

        for (CompartimentoCalculado calculado : calculados) {
            PestLciCompartimentoResultado compartimento = calculado.resultado();
            if (compartimento.valorBaseKgHa().compareTo(PesticidasPestLciMath.ZERO) > 0) {
                Map<String, Object> valores = new LinkedHashMap<>();
                valores.put("valorBaseKgHa", compartimento.valorBaseKgHa());
                valores.put("fatorRegional", compartimento.fatorRegional());
                valores.put("emissaoKgTalhao", compartimento.emissaoKgTalhao());
                valores.put("emissaoKgPorKgProduto", compartimento.emissaoKgPorKgProduto());
                valores.putAll(calculado.valoresAdicionais());
                detalhes.add(new DetalheCalculoPesticidasPestLci(
                        nomePesticida(aplicacao) + ":" + compartimento.compartimento().name(),
                        compartimento.emissaoKgHa(),
                        valores
                ));
            }
        }

        return new PesticidaPestLciResultado(
                textoOuNulo(aplicacao.produto()),
                textoOuNulo(aplicacao.substancia()),
                aplicacao.tipoCatalogo(),
                PesticidasPestLciMath.escala(PesticidasPestLciMath.zeroSeNulo(aplicacao.quantidadeAplicada())),
                textoOuNulo(aplicacao.unidadeQuantidade()),
                textoOuNulo(aplicacao.fonteValoresPestLci()),
                compartimentos,
                PesticidasPestLciMath.escala(totalKgHa),
                PesticidasPestLciMath.escala(totalKgTalhao),
                PesticidasPestLciMath.escala(totalKgPorKgProduto)
        );
    }

    private CompartimentoCalculado compartimento(
            CompartimentoPestLci compartimento,
            BigDecimal inicial,
            BigDecimal secundaria,
            BigDecimal fatorRegional,
            BigDecimal hectares,
            BigDecimal produtividadeKgHa
    ) {
        ValorComOrigem valorBase = valorBase(inicial, secundaria);
        BigDecimal emissaoKgHa = valorBase.valor().multiply(fatorRegional);
        BigDecimal emissaoKgTalhao = emissaoKgHa.multiply(hectares);
        BigDecimal emissaoKgPorKgProduto = emissaoKgHa.divide(produtividadeKgHa, PesticidasPestLciMath.SCALE, RoundingMode.HALF_UP);
        return new CompartimentoCalculado(
                new PestLciCompartimentoResultado(
                        compartimento,
                        PesticidasPestLciMath.escala(valorBase.valor()),
                        valorBase.origem(),
                        PesticidasPestLciMath.escala(fatorRegional),
                        PesticidasPestLciMath.escala(emissaoKgHa),
                        PesticidasPestLciMath.escala(emissaoKgTalhao),
                        PesticidasPestLciMath.escala(emissaoKgPorKgProduto)
                ),
                Map.of()
        );
    }

    private CompartimentoCalculado compartimentoSoloCampoComOffField(
            BigDecimal campoInicial,
            BigDecimal offFieldInicial,
            BigDecimal campoSecundario,
            BigDecimal offFieldSecundario,
            BigDecimal fatorRegional,
            BigDecimal hectares,
            BigDecimal produtividadeKgHa
    ) {
        ValoresCampoOffField valores = valoresCampoOffField(campoInicial, offFieldInicial, campoSecundario, offFieldSecundario);
        BigDecimal campoDiretoKgHa = PesticidasPestLciMath.zeroSeNulo(valores.campoDiretoKgHa());
        BigDecimal offFieldKgHa = PesticidasPestLciMath.zeroSeNulo(valores.offFieldKgHa());
        BigDecimal offFieldRegionalizadoKgHa = offFieldKgHa.multiply(fatorRegional);
        BigDecimal emissaoKgHa = campoDiretoKgHa.add(offFieldRegionalizadoKgHa);
        BigDecimal emissaoKgTalhao = emissaoKgHa.multiply(hectares);
        BigDecimal emissaoKgPorKgProduto = emissaoKgHa.divide(produtividadeKgHa, PesticidasPestLciMath.SCALE, RoundingMode.HALF_UP);
        BigDecimal valorBaseKgHa = campoDiretoKgHa.add(offFieldKgHa);

        Map<String, Object> valoresAdicionais = new LinkedHashMap<>();
        valoresAdicionais.put("formula", "campoDiretoKgHa + offFieldKgHa * fatorRegional");
        valoresAdicionais.put("campoDiretoKgHa", PesticidasPestLciMath.escala(campoDiretoKgHa));
        valoresAdicionais.put("offFieldKgHa", PesticidasPestLciMath.escala(offFieldKgHa));
        valoresAdicionais.put("offFieldRegionalizadoKgHa", PesticidasPestLciMath.escala(offFieldRegionalizadoKgHa));

        return new CompartimentoCalculado(
                new PestLciCompartimentoResultado(
                        CompartimentoPestLci.FIELD_SOIL_SURFACE,
                        PesticidasPestLciMath.escala(valorBaseKgHa),
                        valores.origem(),
                        PesticidasPestLciMath.escala(fatorRegional),
                        PesticidasPestLciMath.escala(emissaoKgHa),
                        PesticidasPestLciMath.escala(emissaoKgTalhao),
                        PesticidasPestLciMath.escala(emissaoKgPorKgProduto)
                ),
                valoresAdicionais
        );
    }

    private ValorComOrigem valorBase(BigDecimal inicial, BigDecimal secundaria) {
        if (inicial != null) {
            return new ValorComOrigem(inicial, DISTRIBUICAO_INICIAL);
        }
        if (secundaria != null) {
            return new ValorComOrigem(secundaria, EMISSAO_SECUNDARIA);
        }
        return new ValorComOrigem(PesticidasPestLciMath.ZERO, NAO_INFORMADO);
    }

    private ValoresCampoOffField valoresCampoOffField(
            BigDecimal campoInicial,
            BigDecimal offFieldInicial,
            BigDecimal campoSecundario,
            BigDecimal offFieldSecundario
    ) {
        if (campoInicial != null || offFieldInicial != null) {
            return new ValoresCampoOffField(campoInicial, offFieldInicial, DISTRIBUICAO_INICIAL_CAMPO_MAIS_OFF_FIELD);
        }
        if (campoSecundario != null || offFieldSecundario != null) {
            return new ValoresCampoOffField(campoSecundario, offFieldSecundario, EMISSAO_SECUNDARIA_CAMPO_MAIS_OFF_FIELD);
        }
        return new ValoresCampoOffField(PesticidasPestLciMath.ZERO, PesticidasPestLciMath.ZERO, NAO_INFORMADO);
    }

    private BigDecimal fatorRegional(String unidadeTerritorialRegional) {
        if (!temUnidadeRegional(unidadeTerritorialRegional)) {
            return PesticidasPestLciMath.ZERO;
        }
        return catalogoFatoresRegionais.exigirFator(
                unidadeTerritorialRegional,
                FatorRegional.AGRICULTURAL_SOIL_FACTOR
        );
    }

    private void validarNaoNegativos(List<PesticidaPestLciAplicacaoRequest> aplicacoes) {
        for (int index = 0; index < aplicacoes.size(); index++) {
            PesticidaPestLciAplicacaoRequest aplicacao = aplicacoes.get(index);
            String prefixo = "aplicacoes[" + index + "].";
            PesticidasPestLciMath.exigirNaoNegativo(aplicacao.quantidadeAplicada(), prefixo + "quantidadeAplicada");
            PestLciDistribuicaoInicialRequest inicial = inicial(aplicacao);
            PestLciEmissoesSecundariasRequest secundaria = secundaria(aplicacao);
            PesticidasPestLciMath.exigirNaoNegativo(inicial.airKgHa(), prefixo + "distribuicaoInicial.airKgHa");
            PesticidasPestLciMath.exigirNaoNegativo(inicial.fieldSoilSurfaceKgHa(), prefixo + "distribuicaoInicial.fieldSoilSurfaceKgHa");
            PesticidasPestLciMath.exigirNaoNegativo(inicial.leafSurfaceKgHa(), prefixo + "distribuicaoInicial.leafSurfaceKgHa");
            PesticidasPestLciMath.exigirNaoNegativo(inicial.offFieldSurfaceKgHa(), prefixo + "distribuicaoInicial.offFieldSurfaceKgHa");
            PesticidasPestLciMath.exigirNaoNegativo(secundaria.airKgHa(), prefixo + "emissoesSecundarias.airKgHa");
            PesticidasPestLciMath.exigirNaoNegativo(secundaria.fieldSoilKgHa(), prefixo + "emissoesSecundarias.fieldSoilKgHa");
            PesticidasPestLciMath.exigirNaoNegativo(secundaria.fieldCropLeafSurfacesKgHa(), prefixo + "emissoesSecundarias.fieldCropLeafSurfacesKgHa");
            PesticidasPestLciMath.exigirNaoNegativo(secundaria.leafUptakeKgHa(), prefixo + "emissoesSecundarias.leafUptakeKgHa");
            PesticidasPestLciMath.exigirNaoNegativo(secundaria.groundwaterKgHa(), prefixo + "emissoesSecundarias.groundwaterKgHa");
            PesticidasPestLciMath.exigirNaoNegativo(secundaria.offFieldSurfacesKgHa(), prefixo + "emissoesSecundarias.offFieldSurfacesKgHa");
            PesticidasPestLciMath.exigirNaoNegativo(secundaria.fieldSoilAndCropDegradationKgHa(), prefixo + "emissoesSecundarias.fieldSoilAndCropDegradationKgHa");
        }
    }

    private PestLciDistribuicaoInicialRequest inicial(PesticidaPestLciAplicacaoRequest aplicacao) {
        if (aplicacao.distribuicaoInicial() == null) {
            return new PestLciDistribuicaoInicialRequest(null, null, null, null);
        }
        return aplicacao.distribuicaoInicial();
    }

    private PestLciEmissoesSecundariasRequest secundaria(PesticidaPestLciAplicacaoRequest aplicacao) {
        if (aplicacao.emissoesSecundarias() == null) {
            return new PestLciEmissoesSecundariasRequest(null, null, null, null, null, null, null);
        }
        return aplicacao.emissoesSecundarias();
    }

    private boolean temUnidadeRegional(String unidadeTerritorialRegional) {
        return unidadeTerritorialRegional != null
                && !unidadeTerritorialRegional.isBlank()
                && !"[Select]".equalsIgnoreCase(unidadeTerritorialRegional.trim());
    }

    private String nomePesticida(PesticidaPestLciAplicacaoRequest aplicacao) {
        if (aplicacao.substancia() != null && !aplicacao.substancia().isBlank()) {
            return aplicacao.substancia().trim();
        }
        if (aplicacao.produto() != null && !aplicacao.produto().isBlank()) {
            return aplicacao.produto().trim();
        }
        return "sem nome";
    }

    private String textoOuNulo(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    private record ValorComOrigem(BigDecimal valor, String origem) {
    }

    private record ValoresCampoOffField(BigDecimal campoDiretoKgHa, BigDecimal offFieldKgHa, String origem) {
    }

    private record CompartimentoCalculado(
            PestLciCompartimentoResultado resultado,
            Map<String, Object> valoresAdicionais
    ) {
    }
}
