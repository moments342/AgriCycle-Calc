package com.agricycle.p03.emissoes;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.amonia.EntradaAmoniaRequest;
import com.agricycle.p03.emissoes.amonia.MotorAmoniaBr;
import com.agricycle.p03.emissoes.carbonouptake.CarbonUptakeResultado;
import com.agricycle.p03.emissoes.carbonouptake.EntradaCarbonUptakeRequest;
import com.agricycle.p03.emissoes.carbonouptake.MotorCarbonUptake;
import com.agricycle.p03.emissoes.co2fossil.Co2FossilResultado;
import com.agricycle.p03.emissoes.co2fossil.EntradaCo2FossilRequest;
import com.agricycle.p03.emissoes.co2fossil.MotorCo2Fossil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
class EmissaoWorkflow {

    private final CadastroEmissaoRepository cadastroRepository;
    private final ResultadoEmissaoRepository resultadoRepository;
    private final MotorAmoniaBr motorAmonia;
    private final MotorCarbonUptake motorCarbonUptake;
    private final MotorCo2Fossil motorCo2Fossil;
    private final ObjectMapper objectMapper;

    EmissaoWorkflow(
            CadastroEmissaoRepository cadastroRepository,
            ResultadoEmissaoRepository resultadoRepository,
            MotorAmoniaBr motorAmonia,
            MotorCarbonUptake motorCarbonUptake,
            MotorCo2Fossil motorCo2Fossil,
            ObjectMapper objectMapper
    ) {
        this.cadastroRepository = cadastroRepository;
        this.resultadoRepository = resultadoRepository;
        this.motorAmonia = motorAmonia;
        this.motorCarbonUptake = motorCarbonUptake;
        this.motorCo2Fossil = motorCo2Fossil;
        this.objectMapper = objectMapper;
    }

    CadastroEmissao salvarEntradaAmonia(CadastroEmissao cadastro, EntradaAmoniaRequest entrada) {
        try {
            calcularResultadoAmonia(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.AMONIA_BR);
            cadastro.definirEstado(EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
            desativarResultados(cadastro);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarEntradaCarbonUptake(CadastroEmissao cadastro, EntradaCarbonUptakeRequest entrada) {
        try {
            calcularResultadoCarbonUptake(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.CARBON_UPTAKE);
            cadastro.definirEstado(EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
            desativarResultados(cadastro);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarEntradaCo2Fossil(CadastroEmissao cadastro, EntradaCo2FossilRequest entrada) {
        try {
            calcularResultadoCo2Fossil(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.CO2_FOSSIL);
            cadastro.definirEstado(EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
            desativarResultados(cadastro);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao calcular(CadastroEmissao cadastro) {
        return switch (cadastro.getTipoCalculo()) {
            case AMONIA_BR -> calcularAmonia(cadastro);
            case CARBON_UPTAKE -> calcularCarbonUptake(cadastro);
            case CO2_FOSSIL -> calcularCo2Fossil(cadastro);
        };
    }

    private CadastroEmissao calcularAmonia(CadastroEmissao cadastro) {
        EntradaAmoniaRequest entrada = entradaAmoniaDoCadastro(cadastro);
        if (entrada == null) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a entrada estruturada de amonia antes de calcular.");
        }
        try {
            AmoniaResultado resultado = calcularResultadoAmonia(cadastro, entrada);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    private CadastroEmissao calcularCarbonUptake(CadastroEmissao cadastro) {
        EntradaCarbonUptakeRequest entrada = entradaCarbonUptakeDoCadastro(cadastro);
        if (entrada == null) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a entrada estruturada de Carbon Uptake antes de calcular.");
        }
        try {
            CarbonUptakeResultado resultado = calcularResultadoCarbonUptake(cadastro, entrada);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    private CadastroEmissao calcularCo2Fossil(CadastroEmissao cadastro) {
        EntradaCo2FossilRequest entrada = entradaCo2FossilDoCadastro(cadastro);
        if (entrada == null) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a entrada estruturada de CO2 fossil antes de calcular.");
        }
        try {
            Co2FossilResultado resultado = calcularResultadoCo2Fossil(cadastro, entrada);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarECalcularAmonia(CadastroEmissao cadastro, EntradaAmoniaRequest entrada) {
        try {
            AmoniaResultado resultado = calcularResultadoAmonia(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.AMONIA_BR);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarECalcularCarbonUptake(CadastroEmissao cadastro, EntradaCarbonUptakeRequest entrada) {
        try {
            CarbonUptakeResultado resultado = calcularResultadoCarbonUptake(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.CARBON_UPTAKE);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarECalcularCo2Fossil(CadastroEmissao cadastro, EntradaCo2FossilRequest entrada) {
        try {
            Co2FossilResultado resultado = calcularResultadoCo2Fossil(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.CO2_FOSSIL);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissaoResponse toResponse(CadastroEmissao cadastro) {
        ResultadoEmissaoResponse resultado = resultadoRepository.findFirstByCadastroIdAndAtivoTrue(cadastro.getId())
                .map(this::toResultadoResponse)
                .orElse(null);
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
                entradaAmoniaDoCadastro(cadastro),
                entradaCarbonUptakeDoCadastro(cadastro),
                entradaCo2FossilDoCadastro(cadastro),
                resultado
        );
    }

    private ResultadoEmissaoResponse toResultadoResponse(ResultadoEmissao resultado) {
        if (resultado.getTipoCalculo() == TipoCalculoEmissao.CO2_FOSSIL) {
            Co2FossilResultado dados = fromJson(resultado.getResultadoJson(), Co2FossilResultado.class);
            return new ResultadoEmissaoResponse(
                    resultado.getId().toString(),
                    resultado.getTipoCalculo().name(),
                    dados.versaoMotor(),
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    dados,
                    dados.co2FossilKg(),
                    dados.co2FossilKgHa(),
                    dados.porToneladaKgCo2(),
                    resultado.getStatusCalculo(),
                    List.of(),
                    List.of(),
                    dados.detalhes(),
                    dados.alertas()
            );
        }
        if (resultado.getTipoCalculo() == TipoCalculoEmissao.CARBON_UPTAKE) {
            CarbonUptakeResultado dados = fromJson(resultado.getResultadoJson(), CarbonUptakeResultado.class);
            return new ResultadoEmissaoResponse(
                    resultado.getId().toString(),
                    resultado.getTipoCalculo().name(),
                    dados.versaoMotor(),
                    null,
                    null,
                    null,
                    null,
                    dados,
                    dados.co2CapturadoKgHa(),
                    dados.co2CapturadoKgTalhao(),
                    dados.porToneladaKgCo2(),
                    null,
                    null,
                    null,
                    null,
                    resultado.getStatusCalculo(),
                    List.of(),
                    dados.detalhes(),
                    List.of(),
                    dados.alertas()
            );
        }
        AmoniaResultado dados = fromJson(resultado.getResultadoJson(), AmoniaResultado.class);
        return new ResultadoEmissaoResponse(
                resultado.getId().toString(),
                resultado.getTipoCalculo().name(),
                dados.versaoMotor(),
                dados.componentes(),
                dados.totalKgNh3Ha(),
                dados.totalKgNh3Talhao(),
                dados.porToneladaKgNh3(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                resultado.getStatusCalculo(),
                dados.detalhes(),
                List.of(),
                List.of(),
                dados.alertas()
        );
    }

    private AmoniaResultado calcularResultadoAmonia(CadastroEmissao cadastro, EntradaAmoniaRequest entrada) {
        return motorAmonia.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa());
    }

    private CarbonUptakeResultado calcularResultadoCarbonUptake(CadastroEmissao cadastro, EntradaCarbonUptakeRequest entrada) {
        return motorCarbonUptake.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa());
    }

    private Co2FossilResultado calcularResultadoCo2Fossil(CadastroEmissao cadastro, EntradaCo2FossilRequest entrada) {
        return motorCo2Fossil.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa());
    }

    private void registrarResultado(CadastroEmissao cadastro, AmoniaResultado resultado) {
        desativarResultados(cadastro);
        ResultadoGerado gerado = new ResultadoGerado(
                TipoCalculoEmissao.AMONIA_BR,
                resultado.versaoMotor(),
                cadastro.getDataReferencia(),
                cadastro.getFazenda().getId(),
                cadastro.getFazenda().getNome(),
                cadastro.getTalhao().getId(),
                cadastro.getTalhao().getNome(),
                cadastro.getTalhao().getCultura().getId(),
                cadastro.getTalhao().getCultura().getNome(),
                cadastro.getTalhao().getHectares(),
                cadastro.getFazenda().getProdutividadeTonHa(),
                cadastro.getEntradaJson(),
                toJson(resultado),
                resultado.componentes().fertilizantesMineraisKgNh3Ha(),
                resultado.componentes().vinhacaKgNh3Ha(),
                resultado.componentes().manureKgNh3Ha(),
                resultado.totalKgNh3Ha(),
                resultado.totalKgNh3Talhao(),
                resultado.porToneladaKgNh3(),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "CALCULADO",
                String.join(", ", resultado.alertas())
        );
        resultadoRepository.save(new ResultadoEmissao(cadastro, gerado));
    }

    private void registrarResultado(CadastroEmissao cadastro, CarbonUptakeResultado resultado) {
        desativarResultados(cadastro);
        ResultadoGerado gerado = new ResultadoGerado(
                TipoCalculoEmissao.CARBON_UPTAKE,
                resultado.versaoMotor(),
                cadastro.getDataReferencia(),
                cadastro.getFazenda().getId(),
                cadastro.getFazenda().getNome(),
                cadastro.getTalhao().getId(),
                cadastro.getTalhao().getNome(),
                cadastro.getTalhao().getCultura().getId(),
                cadastro.getTalhao().getCultura().getNome(),
                cadastro.getTalhao().getHectares(),
                cadastro.getFazenda().getProdutividadeTonHa(),
                cadastro.getEntradaJson(),
                toJson(resultado),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                resultado.co2CapturadoKgHa(),
                resultado.co2CapturadoKgTalhao(),
                resultado.porToneladaKgCo2(),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "CALCULADO",
                String.join(", ", resultado.alertas())
        );
        resultadoRepository.save(new ResultadoEmissao(cadastro, gerado));
    }

    private void registrarResultado(CadastroEmissao cadastro, Co2FossilResultado resultado) {
        desativarResultados(cadastro);
        ResultadoGerado gerado = new ResultadoGerado(
                TipoCalculoEmissao.CO2_FOSSIL,
                resultado.versaoMotor(),
                cadastro.getDataReferencia(),
                cadastro.getFazenda().getId(),
                cadastro.getFazenda().getNome(),
                cadastro.getTalhao().getId(),
                cadastro.getTalhao().getNome(),
                cadastro.getTalhao().getCultura().getId(),
                cadastro.getTalhao().getCultura().getNome(),
                cadastro.getTalhao().getHectares(),
                cadastro.getFazenda().getProdutividadeTonHa(),
                cadastro.getEntradaJson(),
                toJson(resultado),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                resultado.co2FossilKg(),
                resultado.co2FossilKgHa(),
                resultado.porToneladaKgCo2(),
                "CALCULADO",
                String.join(", ", resultado.alertas())
        );
        resultadoRepository.save(new ResultadoEmissao(cadastro, gerado));
    }

    private void desativarResultados(CadastroEmissao cadastro) {
        resultadoRepository.findAllByCadastroIdAndAtivoTrue(cadastro.getId()).forEach(resultado -> {
            resultado.desativar();
            resultadoRepository.save(resultado);
        });
    }

    private EntradaAmoniaRequest entradaAmoniaDoCadastro(CadastroEmissao cadastro) {
        if (cadastro.getTipoCalculo() != TipoCalculoEmissao.AMONIA_BR || cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        return fromJson(cadastro.getEntradaJson(), EntradaAmoniaRequest.class);
    }

    private EntradaCarbonUptakeRequest entradaCarbonUptakeDoCadastro(CadastroEmissao cadastro) {
        if (cadastro.getTipoCalculo() != TipoCalculoEmissao.CARBON_UPTAKE || cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        return fromJson(cadastro.getEntradaJson(), EntradaCarbonUptakeRequest.class);
    }

    private EntradaCo2FossilRequest entradaCo2FossilDoCadastro(CadastroEmissao cadastro) {
        if (cadastro.getTipoCalculo() != TipoCalculoEmissao.CO2_FOSSIL || cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        return fromJson(cadastro.getEntradaJson(), EntradaCo2FossilRequest.class);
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

    private <T> T fromJson(String json, Class<T> tipo) {
        try {
            return objectMapper.readValue(json, tipo);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Nao foi possivel ler os dados do calculo.", exception);
        }
    }
}
