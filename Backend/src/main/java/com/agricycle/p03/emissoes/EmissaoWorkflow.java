package com.agricycle.p03.emissoes;

import com.agricycle.p03.comum.MensagemCalculo;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.emissoes.amonia.EntradaAmoniaRequest;
import com.agricycle.p03.emissoes.biomassaqueimada.EntradaBiomassaQueimadaRequest;
import com.agricycle.p03.emissoes.carbonouptake.EntradaCarbonUptakeRequest;
import com.agricycle.p03.emissoes.co2fossil.EntradaCo2FossilRequest;
import com.agricycle.p03.emissoes.fosforoagua.EntradaFosforoAguaRequest;
import com.agricycle.p03.emissoes.lucbrluc.EntradaLucBrlucRequest;
import com.agricycle.p03.emissoes.metaispesados.EntradaMetaisPesadosRequest;
import com.agricycle.p03.emissoes.n2oar.EntradaN2OArRequest;
import com.agricycle.p03.emissoes.nitrateleaching.EntradaNitrateLeachingRequest;
import com.agricycle.p03.emissoes.no2.EntradaNo2Request;
import com.agricycle.p03.emissoes.operacoesagricolas.EntradaOperacoesAgricolasRequest;
import com.agricycle.p03.emissoes.pesticidaspestlci.EntradaPesticidasPestLciRequest;
import com.agricycle.p03.emissoes.residuossolidos.EntradaResiduosSolidosRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
class EmissaoWorkflow {

    private static final String AVISO_RESIDUOS_SOLIDOS =
            "Este dado está registrado no inventário, mas não gera uma emissão calculada nesta versão. Ele não deve ser interpretado como emissão zero.";

    private final CadastroEmissaoRepository cadastroRepository;
    private final ResultadoEmissaoRepository resultadoRepository;
    private final CatalogoCalculosEmissao catalogo;
    private final ResultadoEmissaoProjector resultadoProjector;
    private final ObjectMapper objectMapper;

    EmissaoWorkflow(
            CadastroEmissaoRepository cadastroRepository,
            ResultadoEmissaoRepository resultadoRepository,
            CatalogoCalculosEmissao catalogo,
            ResultadoEmissaoProjector resultadoProjector,
            ObjectMapper objectMapper
    ) {
        this.cadastroRepository = cadastroRepository;
        this.resultadoRepository = resultadoRepository;
        this.catalogo = catalogo;
        this.resultadoProjector = resultadoProjector;
        this.objectMapper = objectMapper;
    }

    CadastroEmissao salvarEntradaAmonia(CadastroEmissao cadastro, EntradaAmoniaRequest entrada) {
        return salvarEntrada(cadastro, TipoCalculoEmissao.AMONIA_BR, entrada);
    }

    CadastroEmissao salvarEntradaCarbonUptake(CadastroEmissao cadastro, EntradaCarbonUptakeRequest entrada) {
        return salvarEntrada(cadastro, TipoCalculoEmissao.CARBON_UPTAKE, entrada);
    }

    CadastroEmissao salvarEntradaCo2Fossil(CadastroEmissao cadastro, EntradaCo2FossilRequest entrada) {
        return salvarEntrada(cadastro, TipoCalculoEmissao.CO2_FOSSIL, entrada);
    }

    CadastroEmissao salvarEntradaBiomassaQueimada(CadastroEmissao cadastro, EntradaBiomassaQueimadaRequest entrada) {
        return salvarEntrada(cadastro, TipoCalculoEmissao.BIOMASSA_QUEIMADA, entrada);
    }

    CadastroEmissao salvarEntradaFosforoAgua(CadastroEmissao cadastro, EntradaFosforoAguaRequest entrada) {
        return salvarEntrada(cadastro, TipoCalculoEmissao.FOSFORO_AGUA, entrada);
    }

    CadastroEmissao salvarEntradaLucBrluc(CadastroEmissao cadastro, EntradaLucBrlucRequest entrada) {
        return salvarEntrada(cadastro, TipoCalculoEmissao.LUC_BRLUC, entrada);
    }

    CadastroEmissao salvarEntradaMetaisPesados(CadastroEmissao cadastro, EntradaMetaisPesadosRequest entrada) {
        return salvarEntrada(cadastro, TipoCalculoEmissao.METAIS_PESADOS, entrada);
    }

    CadastroEmissao salvarEntradaN2OAr(CadastroEmissao cadastro, EntradaN2OArRequest entrada) {
        return salvarEntrada(cadastro, TipoCalculoEmissao.N2O_AR, entrada);
    }

    CadastroEmissao salvarEntradaNitrateLeaching(CadastroEmissao cadastro, EntradaNitrateLeachingRequest entrada) {
        return salvarEntrada(cadastro, TipoCalculoEmissao.NITRATE_LEACHING, entrada);
    }

    CadastroEmissao salvarEntradaNo2(CadastroEmissao cadastro, EntradaNo2Request entrada) {
        return salvarEntrada(cadastro, TipoCalculoEmissao.NO2, entrada);
    }

    CadastroEmissao salvarEntradaPesticidasPestLci(CadastroEmissao cadastro, EntradaPesticidasPestLciRequest entrada) {
        return salvarEntrada(cadastro, TipoCalculoEmissao.PESTICIDAS_PESTLCI, entrada);
    }

    CadastroEmissao salvarEntradaOperacoesAgricolas(CadastroEmissao cadastro, EntradaOperacoesAgricolasRequest entrada) {
        return salvarEntrada(cadastro, TipoCalculoEmissao.OPERACOES_AGRICOLAS, entrada);
    }

    CadastroEmissao salvarEntradaResiduosSolidos(CadastroEmissao cadastro, EntradaResiduosSolidosRequest entrada) {
        exigirAtivo(TipoCalculoEmissao.RESIDUOS_SOLIDOS);
        cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.RESIDUOS_SOLIDOS);
        cadastro.definirEstado(EstadoCadastroEmissao.DADO_DECLARADO);
        desativarResultados(cadastro);
        return cadastroRepository.save(cadastro);
    }

    CadastroEmissao salvarEntrada(CadastroEmissao cadastro, TipoCalculoEmissao tipoCalculo, Object entrada) {
        exigirAtivo(tipoCalculo);
        try {
            Object entradaTipada = catalogo.normalizarEntrada(cadastro, tipoCalculo, entrada, objectMapper);
            catalogo.calcular(cadastro, tipoCalculo, entradaTipada);
            cadastro.salvarEntradaJson(toJson(entradaTipada), tipoCalculo);
            cadastro.definirEstado(EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
            desativarResultados(cadastro);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, MensagemCalculo.de(exception));
        }
    }

    CadastroEmissao calcular(CadastroEmissao cadastro) {
        TipoCalculoEmissao tipoCalculo = cadastro.getTipoCalculo();
        exigirCalculavel(tipoCalculo);
        Object entrada = catalogo.entradaDoCadastro(cadastro, objectMapper);
        if (entrada == null) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, catalogo.mensagemEntradaAusente(tipoCalculo));
        }
        try {
            if (entrada instanceof EntradaAmoniaRequest amonia) {
                entrada = amonia.comClimaPadrao();
                cadastro.salvarEntradaJson(toJson(entrada), tipoCalculo);
            }
            Object resultado = catalogo.calcular(cadastro, tipoCalculo, entrada);
            registrarResultado(cadastro, tipoCalculo, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, MensagemCalculo.de(exception));
        }
    }

    CadastroEmissao salvarECalcularAmonia(CadastroEmissao cadastro, EntradaAmoniaRequest entrada) {
        return salvarECalcular(cadastro, TipoCalculoEmissao.AMONIA_BR, entrada);
    }

    CadastroEmissao salvarECalcularCarbonUptake(CadastroEmissao cadastro, EntradaCarbonUptakeRequest entrada) {
        return salvarECalcular(cadastro, TipoCalculoEmissao.CARBON_UPTAKE, entrada);
    }

    CadastroEmissao salvarECalcularCo2Fossil(CadastroEmissao cadastro, EntradaCo2FossilRequest entrada) {
        return salvarECalcular(cadastro, TipoCalculoEmissao.CO2_FOSSIL, entrada);
    }

    CadastroEmissao salvarECalcularBiomassaQueimada(CadastroEmissao cadastro, EntradaBiomassaQueimadaRequest entrada) {
        return salvarECalcular(cadastro, TipoCalculoEmissao.BIOMASSA_QUEIMADA, entrada);
    }

    CadastroEmissao salvarECalcularFosforoAgua(CadastroEmissao cadastro, EntradaFosforoAguaRequest entrada) {
        return salvarECalcular(cadastro, TipoCalculoEmissao.FOSFORO_AGUA, entrada);
    }

    CadastroEmissao salvarECalcularLucBrluc(CadastroEmissao cadastro, EntradaLucBrlucRequest entrada) {
        return salvarECalcular(cadastro, TipoCalculoEmissao.LUC_BRLUC, entrada);
    }

    CadastroEmissao salvarECalcularMetaisPesados(CadastroEmissao cadastro, EntradaMetaisPesadosRequest entrada) {
        return salvarECalcular(cadastro, TipoCalculoEmissao.METAIS_PESADOS, entrada);
    }

    CadastroEmissao salvarECalcularN2OAr(CadastroEmissao cadastro, EntradaN2OArRequest entrada) {
        return salvarECalcular(cadastro, TipoCalculoEmissao.N2O_AR, entrada);
    }

    CadastroEmissao salvarECalcularNitrateLeaching(CadastroEmissao cadastro, EntradaNitrateLeachingRequest entrada) {
        return salvarECalcular(cadastro, TipoCalculoEmissao.NITRATE_LEACHING, entrada);
    }

    CadastroEmissao salvarECalcularNo2(CadastroEmissao cadastro, EntradaNo2Request entrada) {
        return salvarECalcular(cadastro, TipoCalculoEmissao.NO2, entrada);
    }

    CadastroEmissao salvarECalcularPesticidasPestLci(CadastroEmissao cadastro, EntradaPesticidasPestLciRequest entrada) {
        return salvarECalcular(cadastro, TipoCalculoEmissao.PESTICIDAS_PESTLCI, entrada);
    }

    CadastroEmissao salvarECalcularOperacoesAgricolas(CadastroEmissao cadastro, EntradaOperacoesAgricolasRequest entrada) {
        return salvarECalcular(cadastro, TipoCalculoEmissao.OPERACOES_AGRICOLAS, entrada);
    }

    CadastroEmissao salvarECalcular(CadastroEmissao cadastro, TipoCalculoEmissao tipoCalculo, Object entrada) {
        exigirCalculavel(tipoCalculo);
        try {
            Object entradaTipada = catalogo.normalizarEntrada(cadastro, tipoCalculo, entrada, objectMapper);
            Object resultado = catalogo.calcular(cadastro, tipoCalculo, entradaTipada);
            cadastro.salvarEntradaJson(toJson(entradaTipada), tipoCalculo);
            registrarResultado(cadastro, tipoCalculo, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, MensagemCalculo.de(exception));
        }
    }

    CadastroEmissaoResponse toResponse(CadastroEmissao cadastro) {
        ResultadoEmissaoResponse resultado = resultadoRepository.findFirstByCadastroIdAndAtivoTrue(cadastro.getId())
                .map(this::toResultadoResponse)
                .orElse(null);
        EntradasCalculoEmissao entradas = cadastro.getTipoCalculo().calculavel()
                ? catalogo.entradasDoCadastro(cadastro, objectMapper)
                : EntradasCalculoEmissao.vazias();
        EntradaResiduosSolidosRequest entradaResiduosSolidos = cadastro.getTipoCalculo() == TipoCalculoEmissao.RESIDUOS_SOLIDOS
                ? lerEntradaResiduosSolidos(cadastro)
                : null;
        return new CadastroEmissaoResponse(
                cadastro.getId().toString(),
                cadastro.getFazenda().getId().toString(),
                cadastro.getFazenda().getNome(),
                cadastro.getTalhao().getId().toString(),
                cadastro.getTalhao().getNome(),
                cadastro.getDataReferencia(),
                cadastro.getTipoCalculo().name(),
                cadastro.getEstado().name(),
                cadastro.getStatus().name(),
                entradas.amonia(),
                entradas.carbonUptake(),
                entradas.co2Fossil(),
                entradas.biomassaQueimada(),
                entradas.fosforoAgua(),
                entradas.lucBrluc(),
                entradas.metaisPesados(),
                entradas.n2oAr(),
                entradas.nitrateLeaching(),
                entradas.no2(),
                entradas.operacoesAgricolas(),
                entradas.pesticidasPestLci(),
                entradaResiduosSolidos,
                resultado
        );
    }

    private EntradaResiduosSolidosRequest lerEntradaResiduosSolidos(CadastroEmissao cadastro) {
        if (cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(cadastro.getEntradaJson(), EntradaResiduosSolidosRequest.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Nao foi possivel ler o dado declarado de residuos solidos.", exception);
        }
    }

    private void exigirCalculavel(TipoCalculoEmissao tipoCalculo) {
        exigirAtivo(tipoCalculo);
        if (!tipoCalculo.calculavel()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, AVISO_RESIDUOS_SOLIDOS);
        }
    }

    private void exigirAtivo(TipoCalculoEmissao tipoCalculo) {
        if (!tipoCalculo.ativo())
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Operações, combustíveis e resíduos sólidos estão desativados. Consulte os registros históricos ou escolha outro cálculo.");
    }

    private ResultadoEmissaoResponse toResultadoResponse(ResultadoEmissao resultado) {
        return resultadoProjector.project(resultado);
    }

    private void registrarResultado(CadastroEmissao cadastro, TipoCalculoEmissao tipoCalculo, Object resultado) {
        desativarResultados(cadastro);
        resultadoRepository.save(resultadoProjector.snapshot(cadastro, tipoCalculo, resultado));
    }

    private void desativarResultados(CadastroEmissao cadastro) {
        resultadoRepository.findAllByCadastroIdAndAtivoTrue(cadastro.getId()).forEach(resultado -> {
            resultado.desativar();
            resultadoRepository.save(resultado);
        });
    }

    private void marcarErro(CadastroEmissao cadastro) {
        cadastro.definirEstado(EstadoCadastroEmissao.ERRO);
        cadastroRepository.save(cadastro);
    }

    private String toJson(Object valor) {
        try {
            return objectMapper.writeValueAsString(valor);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Nao foi possivel registrar os dados do calculo.", exception);
        }
    }
}
