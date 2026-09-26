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
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Não encontramos este Talhão. Volte à Fazenda e confira a lista de Talhões."));
    }

    @Transactional
    public Talhao criar(UUID usuarioId, UUID fazendaId, TalhaoCommand command) {
        Fazenda fazenda = fazendaService.buscarDoUsuario(usuarioId, fazendaId);
        Cultura cultura = culturaRepository.findById(command.culturaId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Não encontramos a cultura selecionada. Escolha uma cultura disponível no formulário."));
        validarSomaTalhoes(fazenda, null, command.hectares());
        return talhaoRepository.save(new Talhao(fazenda, cultura, command.nome(), command.hectares()));
    }

    @Transactional
    public Talhao atualizar(UUID usuarioId, UUID talhaoId, TalhaoCommand command) {
        Talhao talhao = buscarDoUsuario(usuarioId, talhaoId);
        Cultura cultura = culturaRepository.findById(command.culturaId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Não encontramos a cultura selecionada. Escolha uma cultura disponível no formulário."));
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
            throw new ApiException(HttpStatus.BAD_REQUEST, "A soma das áreas dos Talhões ativos ultrapassa a área produtiva da Fazenda. Confira as áreas antes de salvar.");
        }
    }

    public record TalhaoCommand(String nome, BigDecimal hectares, UUID culturaId) {
    }
}
