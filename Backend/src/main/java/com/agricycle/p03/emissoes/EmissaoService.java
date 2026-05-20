package com.agricycle.p03.emissoes;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.StatusRegistro;
import com.agricycle.p03.fazendas.Fazenda;
import com.agricycle.p03.talhoes.Talhao;
import com.agricycle.p03.talhoes.TalhaoService;
import com.agricycle.p03.usuarios.Usuario;
import com.agricycle.p03.usuarios.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class EmissaoService {

    private final CadastroEmissaoRepository cadastroRepository;
    private final RespostaEmissaoRepository respostaRepository;
    private final ResultadoEmissaoRepository resultadoRepository;
    private final UsuarioRepository usuarioRepository;
    private final TalhaoService talhaoService;
    private final MotorCanaEmissoes motor;

    public EmissaoService(
            CadastroEmissaoRepository cadastroRepository,
            RespostaEmissaoRepository respostaRepository,
            ResultadoEmissaoRepository resultadoRepository,
            UsuarioRepository usuarioRepository,
            TalhaoService talhaoService,
            MotorCanaEmissoes motor
    ) {
        this.cadastroRepository = cadastroRepository;
        this.respostaRepository = respostaRepository;
        this.resultadoRepository = resultadoRepository;
        this.usuarioRepository = usuarioRepository;
        this.talhaoService = talhaoService;
        this.motor = motor;
    }

    @Transactional(readOnly = true)
    public QuestionarioResponse questionario(UUID usuarioId, UUID talhaoId) {
        Talhao talhao = talhaoService.buscarDoUsuario(usuarioId, talhaoId);
        if (talhao.getStatus() != StatusRegistro.ATIVO || talhao.getFazenda().getStatus() != StatusRegistro.ATIVO) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selecione uma fazenda e um talhao ativos.");
        }
        return new QuestionarioResponse(MotorCanaEmissoes.VERSAO, PerguntaEmissao.canaEssencial());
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
    public CadastroResponse salvarRespostas(UUID usuarioId, UUID cadastroId, Map<String, BigDecimal> respostas) {
        CadastroEmissao cadastro = buscarCadastro(usuarioId, cadastroId);
        validarChaves(respostas);
        respostaRepository.deleteAllByCadastroId(cadastroId);
        respostaRepository.flush();
        respostas.forEach((chave, valor) -> PerguntaEmissao.porChave(chave).ifPresent(pergunta ->
                respostaRepository.save(new RespostaEmissao(cadastro, chave, valor, pergunta.unidade()))));
        List<RespostaEmissao> salvas = respostaRepository.findAllByCadastroId(cadastroId);
        List<String> ausentes = motor.obrigatoriosAusentes(motor.normalizar(salvas));
        if (ausentes.isEmpty()) {
            cadastro.definirEstado(cadastro.getEstado() == EstadoCadastroEmissao.CALCULADO
                    ? EstadoCadastroEmissao.CALCULADO
                    : EstadoCadastroEmissao.PRONTO_PARA_CALCULO);
            cadastroRepository.save(cadastro);
            if (cadastro.getEstado() == EstadoCadastroEmissao.CALCULADO) {
                calcularInterno(cadastro, salvas);
            }
        } else {
            cadastro.definirEstado(EstadoCadastroEmissao.RASCUNHO);
            cadastroRepository.save(cadastro);
        }
        return toResponse(cadastro);
    }

    @Transactional
    public CadastroResponse calcular(UUID usuarioId, UUID cadastroId) {
        CadastroEmissao cadastro = buscarCadastro(usuarioId, cadastroId);
        List<RespostaEmissao> respostas = respostaRepository.findAllByCadastroId(cadastroId);
        List<String> ausentes = motor.obrigatoriosAusentes(motor.normalizar(respostas));
        if (!ausentes.isEmpty()) {
            cadastro.definirEstado(EstadoCadastroEmissao.ERRO);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Preencha os campos obrigatorios: " + String.join(", ", ausentes));
        }
        calcularInterno(cadastro, respostas);
        cadastro.definirEstado(EstadoCadastroEmissao.CALCULADO);
        return toResponse(cadastroRepository.save(cadastro));
    }

    @Transactional
    public CadastroResponse arquivar(UUID usuarioId, UUID cadastroId) {
        CadastroEmissao cadastro = buscarCadastro(usuarioId, cadastroId);
        cadastro.arquivar();
        return toResponse(cadastroRepository.save(cadastro));
    }

    private void calcularInterno(CadastroEmissao cadastro, List<RespostaEmissao> respostas) {
        resultadoRepository.findAllByCadastroIdAndAtivoTrue(cadastro.getId()).forEach(resultado -> {
            resultado.desativar();
            resultadoRepository.save(resultado);
        });
        resultadoRepository.save(new ResultadoEmissao(cadastro, motor.calcular(cadastro, respostas)));
    }

    private CadastroEmissao buscarCadastro(UUID usuarioId, UUID cadastroId) {
        return cadastroRepository.findByIdAndUsuarioId(cadastroId, usuarioId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cadastro de emissao nao encontrado."));
    }

    private void validarChaves(Map<String, BigDecimal> respostas) {
        respostas.keySet().forEach(chave -> {
            if (PerguntaEmissao.porChave(chave).isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Entrada de emissao desconhecida: " + chave);
            }
        });
    }

    private CadastroResponse toResponse(CadastroEmissao cadastro) {
        List<RespostaEmissao> respostas = respostaRepository.findAllByCadastroId(cadastro.getId());
        ResultadoResponse resultado = resultadoRepository.findFirstByCadastroIdAndAtivoTrue(cadastro.getId())
                .map(ResultadoResponse::from)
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
                respostas.stream().collect(LinkedHashMap::new, (map, resposta) -> map.put(resposta.getChave(), resposta.getValor()), LinkedHashMap::putAll),
                resultado
        );
    }

    public record QuestionarioResponse(String versaoMotor, List<PerguntaEmissao> perguntas) {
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
            Map<String, BigDecimal> respostas,
            ResultadoResponse resultado
    ) {
    }

    public record ResultadoResponse(
            String id,
            String versaoMotor,
            BigDecimal emissaoTotalKgCo2e,
            BigDecimal emissaoPorHectareKgCo2e,
            BigDecimal emissaoPorToneladaKgCo2e,
            String statusCalculo,
            String alertas,
            String valoresPadrao
    ) {
        static ResultadoResponse from(ResultadoEmissao resultado) {
            return new ResultadoResponse(
                    resultado.getId().toString(),
                    resultado.getVersaoMotor(),
                    resultado.getEmissaoTotalKgCo2e(),
                    resultado.getEmissaoPorHectareKgCo2e(),
                    resultado.getEmissaoPorToneladaKgCo2e(),
                    resultado.getStatusCalculo(),
                    resultado.getAlertas(),
                    resultado.getValoresPadrao()
            );
        }
    }
}
