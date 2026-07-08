package com.agricycle.p03.emissoes;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.amonia.EntradaAmoniaRequest;
import com.agricycle.p03.emissoes.amonia.MotorAmoniaBr;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
class EmissaoWorkflow {

    private final CadastroEmissaoRepository cadastroRepository;
    private final ResultadoEmissaoRepository resultadoRepository;
    private final MotorAmoniaBr motor;
    private final ObjectMapper objectMapper;

    EmissaoWorkflow(
            CadastroEmissaoRepository cadastroRepository,
            ResultadoEmissaoRepository resultadoRepository,
            MotorAmoniaBr motor,
            ObjectMapper objectMapper
    ) {
        this.cadastroRepository = cadastroRepository;
        this.resultadoRepository = resultadoRepository;
        this.motor = motor;
        this.objectMapper = objectMapper;
    }

    CadastroEmissao salvarEntradaAmonia(CadastroEmissao cadastro, EntradaAmoniaRequest entrada) {
        try {
            calcularResultado(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada));
            cadastro.definirEstado(EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
            desativarResultados(cadastro);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao calcular(CadastroEmissao cadastro) {
        EntradaAmoniaRequest entrada = entradaDoCadastro(cadastro);
        if (entrada == null) {
            cadastro.definirEstado(EstadoCadastroEmissao.ERRO);
            cadastroRepository.save(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a entrada estruturada de amonia antes de calcular.");
        }
        try {
            AmoniaResultado resultado = calcularResultado(cadastro, entrada);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            cadastro.definirEstado(EstadoCadastroEmissao.ERRO);
            cadastroRepository.save(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarECalcularAmonia(CadastroEmissao cadastro, EntradaAmoniaRequest entrada) {
        try {
            AmoniaResultado resultado = calcularResultado(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada));
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            cadastro.definirEstado(EstadoCadastroEmissao.ERRO);
            cadastroRepository.save(cadastro);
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
                cadastro.getEstado().name(),
                cadastro.getStatus().name(),
                entradaDoCadastro(cadastro),
                resultado
        );
    }

    private ResultadoEmissaoResponse toResultadoResponse(ResultadoEmissao resultado) {
        AmoniaResultado dados = fromJson(resultado.getResultadoJson(), AmoniaResultado.class);
        return new ResultadoEmissaoResponse(
                resultado.getId().toString(),
                dados.versaoMotor(),
                dados.componentes(),
                dados.totalKgNh3Ha(),
                dados.totalKgNh3Talhao(),
                dados.porToneladaKgNh3(),
                resultado.getStatusCalculo(),
                dados.detalhes(),
                dados.alertas()
        );
    }

    private AmoniaResultado calcularResultado(CadastroEmissao cadastro, EntradaAmoniaRequest entrada) {
        return motor.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa());
    }

    private void registrarResultado(CadastroEmissao cadastro, AmoniaResultado resultado) {
        desativarResultados(cadastro);
        ResultadoGerado gerado = new ResultadoGerado(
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

    private EntradaAmoniaRequest entradaDoCadastro(CadastroEmissao cadastro) {
        if (cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        return fromJson(cadastro.getEntradaJson(), EntradaAmoniaRequest.class);
    }

    private String toJson(Object valor) {
        try {
            return objectMapper.writeValueAsString(valor);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Nao foi possivel registrar os dados de amonia.", exception);
        }
    }

    private <T> T fromJson(String json, Class<T> tipo) {
        try {
            return objectMapper.readValue(json, tipo);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Nao foi possivel ler os dados de amonia.", exception);
        }
    }
}
