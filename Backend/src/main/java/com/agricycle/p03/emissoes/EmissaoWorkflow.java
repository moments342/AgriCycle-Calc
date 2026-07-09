package com.agricycle.p03.emissoes;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.amonia.EntradaAmoniaRequest;
import com.agricycle.p03.emissoes.amonia.MotorAmoniaBr;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaResultado;
import com.agricycle.p03.emissoes.biomassaqueimada.EntradaBiomassaQueimadaRequest;
import com.agricycle.p03.emissoes.biomassaqueimada.MotorBiomassaQueimada;
import com.agricycle.p03.emissoes.carbonouptake.CarbonUptakeResultado;
import com.agricycle.p03.emissoes.carbonouptake.EntradaCarbonUptakeRequest;
import com.agricycle.p03.emissoes.carbonouptake.MotorCarbonUptake;
import com.agricycle.p03.emissoes.co2fossil.Co2FossilResultado;
import com.agricycle.p03.emissoes.co2fossil.EntradaCo2FossilRequest;
import com.agricycle.p03.emissoes.co2fossil.MotorCo2Fossil;
import com.agricycle.p03.emissoes.fosforoagua.EntradaFosforoAguaRequest;
import com.agricycle.p03.emissoes.fosforoagua.FosforoAguaResultado;
import com.agricycle.p03.emissoes.fosforoagua.MotorFosforoAgua;
import com.agricycle.p03.emissoes.lucbrluc.EntradaLucBrlucRequest;
import com.agricycle.p03.emissoes.lucbrluc.LucBrlucResultado;
import com.agricycle.p03.emissoes.lucbrluc.MotorLucBrluc;
import com.agricycle.p03.emissoes.metaispesados.EntradaMetaisPesadosRequest;
import com.agricycle.p03.emissoes.metaispesados.MetaisPesadosResultado;
import com.agricycle.p03.emissoes.metaispesados.MotorMetaisPesados;
import com.agricycle.p03.emissoes.n2oar.EntradaN2OArRequest;
import com.agricycle.p03.emissoes.n2oar.MotorN2OAr;
import com.agricycle.p03.emissoes.n2oar.N2OArResultado;
import com.agricycle.p03.emissoes.nitrateleaching.EntradaNitrateLeachingRequest;
import com.agricycle.p03.emissoes.nitrateleaching.MotorNitrateLeaching;
import com.agricycle.p03.emissoes.nitrateleaching.NitrateLeachingResultado;
import com.agricycle.p03.emissoes.no2.EntradaNo2Request;
import com.agricycle.p03.emissoes.no2.MotorNo2;
import com.agricycle.p03.emissoes.no2.No2Resultado;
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
    private final MotorBiomassaQueimada motorBiomassaQueimada;
    private final MotorFosforoAgua motorFosforoAgua;
    private final MotorLucBrluc motorLucBrluc;
    private final MotorMetaisPesados motorMetaisPesados;
    private final MotorN2OAr motorN2OAr;
    private final MotorNitrateLeaching motorNitrateLeaching;
    private final MotorNo2 motorNo2;
    private final ObjectMapper objectMapper;

    EmissaoWorkflow(
            CadastroEmissaoRepository cadastroRepository,
            ResultadoEmissaoRepository resultadoRepository,
            MotorAmoniaBr motorAmonia,
            MotorCarbonUptake motorCarbonUptake,
            MotorCo2Fossil motorCo2Fossil,
            MotorBiomassaQueimada motorBiomassaQueimada,
            MotorFosforoAgua motorFosforoAgua,
            MotorLucBrluc motorLucBrluc,
            MotorMetaisPesados motorMetaisPesados,
            MotorN2OAr motorN2OAr,
            MotorNitrateLeaching motorNitrateLeaching,
            MotorNo2 motorNo2,
            ObjectMapper objectMapper
    ) {
        this.cadastroRepository = cadastroRepository;
        this.resultadoRepository = resultadoRepository;
        this.motorAmonia = motorAmonia;
        this.motorCarbonUptake = motorCarbonUptake;
        this.motorCo2Fossil = motorCo2Fossil;
        this.motorBiomassaQueimada = motorBiomassaQueimada;
        this.motorFosforoAgua = motorFosforoAgua;
        this.motorLucBrluc = motorLucBrluc;
        this.motorMetaisPesados = motorMetaisPesados;
        this.motorN2OAr = motorN2OAr;
        this.motorNitrateLeaching = motorNitrateLeaching;
        this.motorNo2 = motorNo2;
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

    CadastroEmissao salvarEntradaBiomassaQueimada(CadastroEmissao cadastro, EntradaBiomassaQueimadaRequest entrada) {
        try {
            calcularResultadoBiomassaQueimada(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.BIOMASSA_QUEIMADA);
            cadastro.definirEstado(EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
            desativarResultados(cadastro);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarEntradaFosforoAgua(CadastroEmissao cadastro, EntradaFosforoAguaRequest entrada) {
        try {
            calcularResultadoFosforoAgua(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.FOSFORO_AGUA);
            cadastro.definirEstado(EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
            desativarResultados(cadastro);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarEntradaLucBrluc(CadastroEmissao cadastro, EntradaLucBrlucRequest entrada) {
        try {
            calcularResultadoLucBrluc(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.LUC_BRLUC);
            cadastro.definirEstado(EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
            desativarResultados(cadastro);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarEntradaMetaisPesados(CadastroEmissao cadastro, EntradaMetaisPesadosRequest entrada) {
        try {
            calcularResultadoMetaisPesados(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.METAIS_PESADOS);
            cadastro.definirEstado(EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
            desativarResultados(cadastro);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarEntradaN2OAr(CadastroEmissao cadastro, EntradaN2OArRequest entrada) {
        try {
            calcularResultadoN2OAr(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.N2O_AR);
            cadastro.definirEstado(EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
            desativarResultados(cadastro);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarEntradaNitrateLeaching(CadastroEmissao cadastro, EntradaNitrateLeachingRequest entrada) {
        try {
            calcularResultadoNitrateLeaching(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.NITRATE_LEACHING);
            cadastro.definirEstado(EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
            desativarResultados(cadastro);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarEntradaNo2(CadastroEmissao cadastro, EntradaNo2Request entrada) {
        try {
            calcularResultadoNo2(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.NO2);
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
            case BIOMASSA_QUEIMADA -> calcularBiomassaQueimada(cadastro);
            case FOSFORO_AGUA -> calcularFosforoAgua(cadastro);
            case LUC_BRLUC -> calcularLucBrluc(cadastro);
            case METAIS_PESADOS -> calcularMetaisPesados(cadastro);
            case N2O_AR -> calcularN2OAr(cadastro);
            case NITRATE_LEACHING -> calcularNitrateLeaching(cadastro);
            case NO2 -> calcularNo2(cadastro);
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

    private CadastroEmissao calcularBiomassaQueimada(CadastroEmissao cadastro) {
        EntradaBiomassaQueimadaRequest entrada = entradaBiomassaQueimadaDoCadastro(cadastro);
        if (entrada == null) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a entrada estruturada de biomassa queimada antes de calcular.");
        }
        try {
            BiomassaQueimadaResultado resultado = calcularResultadoBiomassaQueimada(cadastro, entrada);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    private CadastroEmissao calcularFosforoAgua(CadastroEmissao cadastro) {
        EntradaFosforoAguaRequest entrada = entradaFosforoAguaDoCadastro(cadastro);
        if (entrada == null) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a entrada estruturada de Fosforo agua antes de calcular.");
        }
        try {
            FosforoAguaResultado resultado = calcularResultadoFosforoAgua(cadastro, entrada);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    private CadastroEmissao calcularLucBrluc(CadastroEmissao cadastro) {
        EntradaLucBrlucRequest entrada = entradaLucBrlucDoCadastro(cadastro);
        if (entrada == null) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a entrada estruturada de LUC BRLUC antes de calcular.");
        }
        try {
            LucBrlucResultado resultado = calcularResultadoLucBrluc(cadastro, entrada);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    private CadastroEmissao calcularMetaisPesados(CadastroEmissao cadastro) {
        EntradaMetaisPesadosRequest entrada = entradaMetaisPesadosDoCadastro(cadastro);
        if (entrada == null) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a entrada estruturada de Metais Pesados antes de calcular.");
        }
        try {
            MetaisPesadosResultado resultado = calcularResultadoMetaisPesados(cadastro, entrada);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    private CadastroEmissao calcularN2OAr(CadastroEmissao cadastro) {
        EntradaN2OArRequest entrada = entradaN2OArDoCadastro(cadastro);
        if (entrada == null) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a entrada estruturada de N2O Ar antes de calcular.");
        }
        try {
            N2OArResultado resultado = calcularResultadoN2OAr(cadastro, entrada);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    private CadastroEmissao calcularNitrateLeaching(CadastroEmissao cadastro) {
        EntradaNitrateLeachingRequest entrada = entradaNitrateLeachingDoCadastro(cadastro);
        if (entrada == null) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a entrada estruturada de Nitrate Leaching antes de calcular.");
        }
        try {
            NitrateLeachingResultado resultado = calcularResultadoNitrateLeaching(cadastro, entrada);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    private CadastroEmissao calcularNo2(CadastroEmissao cadastro) {
        EntradaNo2Request entrada = entradaNo2DoCadastro(cadastro);
        if (entrada == null) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a entrada estruturada de NO2 antes de calcular.");
        }
        try {
            No2Resultado resultado = calcularResultadoNo2(cadastro, entrada);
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

    CadastroEmissao salvarECalcularBiomassaQueimada(CadastroEmissao cadastro, EntradaBiomassaQueimadaRequest entrada) {
        try {
            BiomassaQueimadaResultado resultado = calcularResultadoBiomassaQueimada(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.BIOMASSA_QUEIMADA);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarECalcularFosforoAgua(CadastroEmissao cadastro, EntradaFosforoAguaRequest entrada) {
        try {
            FosforoAguaResultado resultado = calcularResultadoFosforoAgua(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.FOSFORO_AGUA);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarECalcularLucBrluc(CadastroEmissao cadastro, EntradaLucBrlucRequest entrada) {
        try {
            LucBrlucResultado resultado = calcularResultadoLucBrluc(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.LUC_BRLUC);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarECalcularMetaisPesados(CadastroEmissao cadastro, EntradaMetaisPesadosRequest entrada) {
        try {
            MetaisPesadosResultado resultado = calcularResultadoMetaisPesados(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.METAIS_PESADOS);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarECalcularN2OAr(CadastroEmissao cadastro, EntradaN2OArRequest entrada) {
        try {
            N2OArResultado resultado = calcularResultadoN2OAr(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.N2O_AR);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarECalcularNitrateLeaching(CadastroEmissao cadastro, EntradaNitrateLeachingRequest entrada) {
        try {
            NitrateLeachingResultado resultado = calcularResultadoNitrateLeaching(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.NITRATE_LEACHING);
            registrarResultado(cadastro, resultado);
            cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
            return cadastroRepository.save(cadastro);
        } catch (IllegalArgumentException exception) {
            marcarErro(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    CadastroEmissao salvarECalcularNo2(CadastroEmissao cadastro, EntradaNo2Request entrada) {
        try {
            No2Resultado resultado = calcularResultadoNo2(cadastro, entrada);
            cadastro.salvarEntradaJson(toJson(entrada), TipoCalculoEmissao.NO2);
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
                entradaBiomassaQueimadaDoCadastro(cadastro),
                entradaFosforoAguaDoCadastro(cadastro),
                entradaLucBrlucDoCadastro(cadastro),
                entradaMetaisPesadosDoCadastro(cadastro),
                entradaN2OArDoCadastro(cadastro),
                entradaNitrateLeachingDoCadastro(cadastro),
                entradaNo2DoCadastro(cadastro),
                resultado
        );
    }

    private ResultadoEmissaoResponse toResultadoResponse(ResultadoEmissao resultado) {
        if (resultado.getTipoCalculo() == TipoCalculoEmissao.NO2) {
            No2Resultado dados = fromJson(resultado.getResultadoJson(), No2Resultado.class);
            return ResultadoEmissaoResponse.paraNo2(
                    resultado.getId().toString(),
                    resultado.getTipoCalculo().name(),
                    dados,
                    resultado.getStatusCalculo()
            );
        }
        if (resultado.getTipoCalculo() == TipoCalculoEmissao.NITRATE_LEACHING) {
            NitrateLeachingResultado dados = fromJson(resultado.getResultadoJson(), NitrateLeachingResultado.class);
            return ResultadoEmissaoResponse.paraNitrateLeaching(
                    resultado.getId().toString(),
                    resultado.getTipoCalculo().name(),
                    dados,
                    resultado.getStatusCalculo()
            );
        }
        if (resultado.getTipoCalculo() == TipoCalculoEmissao.N2O_AR) {
            N2OArResultado dados = fromJson(resultado.getResultadoJson(), N2OArResultado.class);
            return ResultadoEmissaoResponse.paraN2OAr(
                    resultado.getId().toString(),
                    resultado.getTipoCalculo().name(),
                    dados,
                    resultado.getStatusCalculo()
            );
        }
        if (resultado.getTipoCalculo() == TipoCalculoEmissao.METAIS_PESADOS) {
            MetaisPesadosResultado dados = fromJson(resultado.getResultadoJson(), MetaisPesadosResultado.class);
            return ResultadoEmissaoResponse.paraMetaisPesados(
                    resultado.getId().toString(),
                    resultado.getTipoCalculo().name(),
                    dados,
                    resultado.getStatusCalculo()
            );
        }
        if (resultado.getTipoCalculo() == TipoCalculoEmissao.LUC_BRLUC) {
            LucBrlucResultado dados = fromJson(resultado.getResultadoJson(), LucBrlucResultado.class);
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
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    dados,
                    dados.co2LucKgHaAno(),
                    dados.co2LucKgTalhaoAno(),
                    dados.porToneladaKgCo2(),
                    resultado.getStatusCalculo(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    dados.detalhes(),
                    dados.alertas()
            );
        }
        if (resultado.getTipoCalculo() == TipoCalculoEmissao.FOSFORO_AGUA) {
            FosforoAguaResultado dados = fromJson(resultado.getResultadoJson(), FosforoAguaResultado.class);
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
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    dados,
                    dados.fosforoAguaKgPHaAno(),
                    dados.fosforoAguaKgPTalhaoAno(),
                    dados.porToneladaKgP(),
                    null,
                    null,
                    null,
                    null,
                    resultado.getStatusCalculo(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    dados.detalhes(),
                    List.of(),
                    dados.alertas()
            );
        }
        if (resultado.getTipoCalculo() == TipoCalculoEmissao.BIOMASSA_QUEIMADA) {
            BiomassaQueimadaResultado dados = fromJson(resultado.getResultadoJson(), BiomassaQueimadaResultado.class);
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
                    null,
                    null,
                    null,
                    null,
                    dados,
                    dados.emissoes().co2BiogenicoKg(),
                    dados.emissoes().coKg(),
                    dados.emissoes().ch4Kg(),
                    dados.emissoes().n2oKg(),
                    dados.emissoes().noxKg(),
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    resultado.getStatusCalculo(),
                    List.of(),
                    List.of(),
                    List.of(),
                    dados.detalhes(),
                    List.of(),
                    List.of(),
                    dados.alertas()
            );
        }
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
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    resultado.getStatusCalculo(),
                    List.of(),
                    List.of(),
                    dados.detalhes(),
                    List.of(),
                    List.of(),
                    List.of(),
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
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    resultado.getStatusCalculo(),
                    List.of(),
                    dados.detalhes(),
                    List.of(),
                    List.of(),
                    List.of(),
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
                null,
                null,
                null,
                null,
                null,
                null,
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
                List.of(),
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

    private BiomassaQueimadaResultado calcularResultadoBiomassaQueimada(CadastroEmissao cadastro, EntradaBiomassaQueimadaRequest entrada) {
        return motorBiomassaQueimada.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa());
    }

    private FosforoAguaResultado calcularResultadoFosforoAgua(CadastroEmissao cadastro, EntradaFosforoAguaRequest entrada) {
        return motorFosforoAgua.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa());
    }

    private LucBrlucResultado calcularResultadoLucBrluc(CadastroEmissao cadastro, EntradaLucBrlucRequest entrada) {
        return motorLucBrluc.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa());
    }

    private MetaisPesadosResultado calcularResultadoMetaisPesados(CadastroEmissao cadastro, EntradaMetaisPesadosRequest entrada) {
        return motorMetaisPesados.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa());
    }

    private N2OArResultado calcularResultadoN2OAr(CadastroEmissao cadastro, EntradaN2OArRequest entrada) {
        return motorN2OAr.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa());
    }

    private NitrateLeachingResultado calcularResultadoNitrateLeaching(CadastroEmissao cadastro, EntradaNitrateLeachingRequest entrada) {
        return motorNitrateLeaching.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa());
    }

    private No2Resultado calcularResultadoNo2(CadastroEmissao cadastro, EntradaNo2Request entrada) {
        return motorNo2.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa());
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
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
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
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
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
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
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

    private void registrarResultado(CadastroEmissao cadastro, BiomassaQueimadaResultado resultado) {
        desativarResultados(cadastro);
        ResultadoGerado gerado = new ResultadoGerado(
                TipoCalculoEmissao.BIOMASSA_QUEIMADA,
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
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                resultado.emissoes().co2BiogenicoKg(),
                resultado.emissoes().coKg(),
                resultado.emissoes().ch4Kg(),
                resultado.emissoes().n2oKg(),
                resultado.emissoes().noxKg(),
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

    private void registrarResultado(CadastroEmissao cadastro, FosforoAguaResultado resultado) {
        desativarResultados(cadastro);
        ResultadoGerado gerado = new ResultadoGerado(
                TipoCalculoEmissao.FOSFORO_AGUA,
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
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                resultado.fosforoAguaKgPHaAno(),
                resultado.fosforoAguaKgPTalhaoAno(),
                resultado.porToneladaKgP(),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "CALCULADO",
                String.join(", ", resultado.alertas())
        );
        resultadoRepository.save(new ResultadoEmissao(cadastro, gerado));
    }

    private void registrarResultado(CadastroEmissao cadastro, LucBrlucResultado resultado) {
        desativarResultados(cadastro);
        ResultadoGerado gerado = new ResultadoGerado(
                TipoCalculoEmissao.LUC_BRLUC,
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
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                resultado.co2LucKgHaAno(),
                resultado.co2LucKgTalhaoAno(),
                resultado.porToneladaKgCo2(),
                "CALCULADO",
                String.join(", ", resultado.alertas())
        );
        resultadoRepository.save(new ResultadoEmissao(cadastro, gerado));
    }

    private void registrarResultado(CadastroEmissao cadastro, MetaisPesadosResultado resultado) {
        desativarResultados(cadastro);
        ResultadoGerado gerado = new ResultadoGerado(
                TipoCalculoEmissao.METAIS_PESADOS,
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
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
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

    private void registrarResultado(CadastroEmissao cadastro, N2OArResultado resultado) {
        desativarResultados(cadastro);
        ResultadoGerado gerado = new ResultadoGerado(
                TipoCalculoEmissao.N2O_AR,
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
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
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

    private void registrarResultado(CadastroEmissao cadastro, NitrateLeachingResultado resultado) {
        desativarResultados(cadastro);
        ResultadoGerado gerado = new ResultadoGerado(
                TipoCalculoEmissao.NITRATE_LEACHING,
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
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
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

    private void registrarResultado(CadastroEmissao cadastro, No2Resultado resultado) {
        desativarResultados(cadastro);
        ResultadoGerado gerado = new ResultadoGerado(
                TipoCalculoEmissao.NO2,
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
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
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

    private EntradaBiomassaQueimadaRequest entradaBiomassaQueimadaDoCadastro(CadastroEmissao cadastro) {
        if (cadastro.getTipoCalculo() != TipoCalculoEmissao.BIOMASSA_QUEIMADA || cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        return fromJson(cadastro.getEntradaJson(), EntradaBiomassaQueimadaRequest.class);
    }

    private EntradaFosforoAguaRequest entradaFosforoAguaDoCadastro(CadastroEmissao cadastro) {
        if (cadastro.getTipoCalculo() != TipoCalculoEmissao.FOSFORO_AGUA || cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        return fromJson(cadastro.getEntradaJson(), EntradaFosforoAguaRequest.class);
    }

    private EntradaLucBrlucRequest entradaLucBrlucDoCadastro(CadastroEmissao cadastro) {
        if (cadastro.getTipoCalculo() != TipoCalculoEmissao.LUC_BRLUC || cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        return fromJson(cadastro.getEntradaJson(), EntradaLucBrlucRequest.class);
    }

    private EntradaMetaisPesadosRequest entradaMetaisPesadosDoCadastro(CadastroEmissao cadastro) {
        if (cadastro.getTipoCalculo() != TipoCalculoEmissao.METAIS_PESADOS || cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        return fromJson(cadastro.getEntradaJson(), EntradaMetaisPesadosRequest.class);
    }

    private EntradaN2OArRequest entradaN2OArDoCadastro(CadastroEmissao cadastro) {
        if (cadastro.getTipoCalculo() != TipoCalculoEmissao.N2O_AR || cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        return fromJson(cadastro.getEntradaJson(), EntradaN2OArRequest.class);
    }

    private EntradaNitrateLeachingRequest entradaNitrateLeachingDoCadastro(CadastroEmissao cadastro) {
        if (cadastro.getTipoCalculo() != TipoCalculoEmissao.NITRATE_LEACHING || cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        return fromJson(cadastro.getEntradaJson(), EntradaNitrateLeachingRequest.class);
    }

    private EntradaNo2Request entradaNo2DoCadastro(CadastroEmissao cadastro) {
        if (cadastro.getTipoCalculo() != TipoCalculoEmissao.NO2 || cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        return fromJson(cadastro.getEntradaJson(), EntradaNo2Request.class);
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
