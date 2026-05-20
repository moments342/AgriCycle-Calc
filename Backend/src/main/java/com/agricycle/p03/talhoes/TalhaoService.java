package com.agricycle.p03.talhoes;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.StatusRegistro;
import com.agricycle.p03.culturas.Cultura;
import com.agricycle.p03.culturas.CulturaRepository;
import com.agricycle.p03.fazendas.Fazenda;
import com.agricycle.p03.fazendas.FazendaService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class TalhaoService {

    private final TalhaoRepository talhaoRepository;
    private final CulturaRepository culturaRepository;
    private final FazendaService fazendaService;

    public TalhaoService(TalhaoRepository talhaoRepository, CulturaRepository culturaRepository, FazendaService fazendaService) {
        this.talhaoRepository = talhaoRepository;
        this.culturaRepository = culturaRepository;
        this.fazendaService = fazendaService;
    }

    public List<Talhao> listar(UUID usuarioId, UUID fazendaId) {
        fazendaService.buscarDoUsuario(usuarioId, fazendaId);
        return talhaoRepository.findAllByFazendaIdAndStatusOrderByNomeAsc(fazendaId, StatusRegistro.ATIVO);
    }

    public Talhao buscarDoUsuario(UUID usuarioId, UUID talhaoId) {
        return talhaoRepository.findByIdAndFazendaUsuarioId(talhaoId, usuarioId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Talhao nao encontrado."));
    }

    @Transactional
    public Talhao criar(UUID usuarioId, UUID fazendaId, TalhaoCommand command) {
        Fazenda fazenda = fazendaService.buscarDoUsuario(usuarioId, fazendaId);
        Cultura cultura = culturaRepository.findById(command.culturaId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cultura nao encontrada."));
        validarSomaTalhoes(fazenda, null, command.hectares());
        return talhaoRepository.save(new Talhao(fazenda, cultura, command.nome(), command.hectares()));
    }

    @Transactional
    public Talhao atualizar(UUID usuarioId, UUID talhaoId, TalhaoCommand command) {
        Talhao talhao = buscarDoUsuario(usuarioId, talhaoId);
        Cultura cultura = culturaRepository.findById(command.culturaId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cultura nao encontrada."));
        validarSomaTalhoes(talhao.getFazenda(), talhaoId, command.hectares());
        talhao.atualizar(cultura, command.nome(), command.hectares());
        return talhaoRepository.save(talhao);
    }

    @Transactional
    public Talhao arquivar(UUID usuarioId, UUID talhaoId) {
        Talhao talhao = buscarDoUsuario(usuarioId, talhaoId);
        talhao.arquivar();
        return talhaoRepository.save(talhao);
    }

    private void validarSomaTalhoes(Fazenda fazenda, UUID talhaoAtualId, BigDecimal novaArea) {
        BigDecimal soma = talhaoRepository.findAllByFazendaIdAndStatusOrderByNomeAsc(fazenda.getId(), StatusRegistro.ATIVO)
                .stream()
                .filter(talhao -> talhaoAtualId == null || !talhao.getId().equals(talhaoAtualId))
                .map(Talhao::getHectares)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(novaArea);
        if (soma.compareTo(fazenda.getHectaresProdutivos()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A soma dos talhoes ativos nao pode ultrapassar os hectares produtivos da fazenda.");
        }
    }

    public record TalhaoCommand(String nome, BigDecimal hectares, UUID culturaId) {
    }
}
