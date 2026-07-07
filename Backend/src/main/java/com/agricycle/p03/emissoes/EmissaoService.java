package com.agricycle.p03.emissoes;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.StatusRegistro;
import com.agricycle.p03.emissoes.amonia.AmoniaComponentes;
import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.amonia.DetalheCalculoAmonia;
import com.agricycle.p03.emissoes.amonia.EntradaAmoniaRequest;
import com.agricycle.p03.emissoes.amonia.MotorAmoniaBr;
import com.agricycle.p03.fazendas.Fazenda;
import com.agricycle.p03.talhoes.Talhao;
import com.agricycle.p03.talhoes.TalhaoService;
import com.agricycle.p03.usuarios.Usuario;
import com.agricycle.p03.usuarios.UsuarioRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class EmissaoService {

    private final CadastroEmissaoRepository cadastroRepository;
    private final ResultadoEmissaoRepository resultadoRepository;
    private final UsuarioRepository usuarioRepository;
    private final TalhaoService talhaoService;
    private final MotorAmoniaBr motor;
    private final ObjectMapper objectMapper;

    public EmissaoService(
            CadastroEmissaoRepository cadastroRepository,
            ResultadoEmissaoRepository resultadoRepository,
            UsuarioRepository usuarioRepository,
            TalhaoService talhaoService,
            MotorAmoniaBr motor,
            ObjectMapper objectMapper
    ) {
        this.cadastroRepository = cadastroRepository;
        this.resultadoRepository = resultadoRepository;
        this.usuarioRepository = usuarioRepository;
        this.talhaoService = talhaoService;
        this.motor = motor;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<CadastroResponse> listar(UUID usuarioId) {
        return cadastroRepository.findAllByUsuarioIdAndStatusOrderByDataReferenciaDesc(usuarioId, StatusRegistro.ATIVO)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CadastroResponse buscar(UUID usuarioId, UUID cadastroId) {
        return toResponse(buscarCadastro(usuarioId, cadastroId));
    }

    @Transactional
    public CadastroResponse criar(UUID usuarioId, UUID talhaoId, LocalDate dataReferencia) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Usuario nao encontrado."));
        Talhao talhao = talhaoService.buscarDoUsuario(usuarioId, talhaoId);
        Fazenda fazenda = talhao.getFazenda();
        if (talhao.getStatus() != StatusRegistro.ATIVO || fazenda.getStatus() != StatusRegistro.ATIVO) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selecione uma fazenda e um talhao ativos.");
        }
        CadastroEmissao cadastro = cadastroRepository.save(new CadastroEmissao(usuario, fazenda, talhao, dataReferencia));
        return toResponse(cadastro);
    }

    @Transactional
    public CadastroResponse salvarEntradaAmonia(UUID usuarioId, UUID cadastroId, EntradaAmoniaRequest entrada) {
        CadastroEmissao cadastro = buscarCadastro(usuarioId, cadastroId);
        validarEntradaContraMotor(cadastro, entrada);
        cadastro.salvarEntradaJson(toJson(entrada));
        cadastro.definirEstado(EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
        desativarResultados(cadastro.getId());
        return toResponse(cadastroRepository.save(cadastro));
    }

    @Transactional
    public CadastroResponse calcular(UUID usuarioId, UUID cadastroId) {
        CadastroEmissao cadastro = buscarCadastro(usuarioId, cadastroId);
        EntradaAmoniaRequest entrada = entradaDoCadastro(cadastro);
        if (entrada == null) {
            cadastro.definirEstado(EstadoCadastroEmissao.ERRO);
            cadastroRepository.save(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a entrada estruturada de amonia antes de calcular.");
        }
        try {
            calcularInterno(cadastro, entrada);
        } catch (IllegalArgumentException exception) {
            cadastro.definirEstado(EstadoCadastroEmissao.ERRO);
            cadastroRepository.save(cadastro);
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
        cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
        return toResponse(cadastroRepository.save(cadastro));
    }

    @Transactional
    public CadastroResponse arquivar(UUID usuarioId, UUID cadastroId) {
        CadastroEmissao cadastro = buscarCadastro(usuarioId, cadastroId);
        cadastro.arquivar();
        return toResponse(cadastroRepository.save(cadastro));
    }

    private void validarEntradaContraMotor(CadastroEmissao cadastro, EntradaAmoniaRequest entrada) {
        try {
            motor.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa());
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    private void calcularInterno(CadastroEmissao cadastro, EntradaAmoniaRequest entrada) {
        desativarResultados(cadastro.getId());
        AmoniaResultado resultado = motor.calcular(
                entrada,
                cadastro.getTalhao().getHectares(),
                cadastro.getFazenda().getProdutividadeTonHa()
        );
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

    private void desativarResultados(UUID cadastroId) {
        resultadoRepository.findAllByCadastroIdAndAtivoTrue(cadastroId).forEach(resultado -> {
            resultado.desativar();
            resultadoRepository.save(resultado);
        });
    }

    private CadastroEmissao buscarCadastro(UUID usuarioId, UUID cadastroId) {
        return cadastroRepository.findByIdAndUsuarioId(cadastroId, usuarioId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cadastro de emissao nao encontrado."));
    }

    private CadastroResponse toResponse(CadastroEmissao cadastro) {
        ResultadoResponse resultado = resultadoRepository.findFirstByCadastroIdAndAtivoTrue(cadastro.getId())
                .map(this::toResultadoResponse)
                .orElse(null);
        return new CadastroResponse(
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

    private ResultadoResponse toResultadoResponse(ResultadoEmissao resultado) {
        AmoniaResultado dados = fromJson(resultado.getResultadoJson(), AmoniaResultado.class);
        return new ResultadoResponse(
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

    public record CadastroResponse(
            String id,
            String fazendaId,
            String fazendaNome,
            String talhaoId,
            String talhaoNome,
            LocalDate dataReferencia,
            String estado,
            String status,
            EntradaAmoniaRequest entradaAmonia,
            ResultadoResponse resultado
    ) {
    }

    public record ResultadoResponse(
            String id,
            String versaoMotor,
            AmoniaComponentes componentes,
            java.math.BigDecimal totalKgNh3Ha,
            java.math.BigDecimal totalKgNh3Talhao,
            java.math.BigDecimal porToneladaKgNh3,
            String statusCalculo,
            List<DetalheCalculoAmonia> detalhes,
            List<String> alertas
    ) {
    }
}
