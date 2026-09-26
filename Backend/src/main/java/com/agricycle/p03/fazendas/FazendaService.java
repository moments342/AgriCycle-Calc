package com.agricycle.p03.fazendas;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.StatusRegistro;
import com.agricycle.p03.talhoes.Talhao;
import com.agricycle.p03.talhoes.TalhaoRepository;
import com.agricycle.p03.usuarios.Usuario;
import com.agricycle.p03.usuarios.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class FazendaService {

    private final FazendaRepository fazendaRepository;
    private final TalhaoRepository talhaoRepository;
    private final UsuarioRepository usuarioRepository;

    public FazendaService(FazendaRepository fazendaRepository, TalhaoRepository talhaoRepository, UsuarioRepository usuarioRepository) {
        this.fazendaRepository = fazendaRepository;
        this.talhaoRepository = talhaoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public List<Fazenda> listarAtivas(UUID usuarioId) {
        return fazendaRepository.findAllByUsuarioIdAndStatusOrderByNomeAsc(usuarioId, StatusRegistro.ATIVO);
    }

    public Fazenda buscarDoUsuario(UUID usuarioId, UUID fazendaId) {
        return fazendaRepository.findByIdAndUsuarioId(fazendaId, usuarioId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Não encontramos esta Fazenda. Volte à lista e confira o cadastro."));
    }

    @Transactional
    public Fazenda criar(UUID usuarioId, FazendaCommand command) {
        validarArea(command.hectaresTotais(), command.hectaresProdutivos());
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Não encontramos esta conta. Volte à lista de usuários e confira o cadastro."));
        return fazendaRepository.save(new Fazenda(
                usuario,
                command.nome(),
                command.hectaresTotais(),
                command.hectaresProdutivos(),
                command.produtividadeTonHa(),
                command.localizacao()
        ));
    }

    @Transactional
    public Fazenda atualizar(UUID usuarioId, UUID fazendaId, FazendaCommand command) {
        validarArea(command.hectaresTotais(), command.hectaresProdutivos());
        Fazenda fazenda = buscarDoUsuario(usuarioId, fazendaId);
        BigDecimal areaTalhoes = talhaoRepository.findAllByFazendaIdAndStatusOrderByNomeAsc(fazendaId, StatusRegistro.ATIVO)
                .stream()
                .map(Talhao::getHectares)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (areaTalhoes.compareTo(command.hectaresProdutivos()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A área produtiva informada é menor que a soma dos Talhões ativos. Confira as áreas antes de salvar.");
        }
        fazenda.atualizar(command.nome(), command.hectaresTotais(), command.hectaresProdutivos(), command.produtividadeTonHa(), command.localizacao());
        return fazendaRepository.save(fazenda);
    }

    @Transactional
    public Fazenda arquivar(UUID usuarioId, UUID fazendaId) {
        Fazenda fazenda = buscarDoUsuario(usuarioId, fazendaId);
        fazenda.arquivar();
        return fazendaRepository.save(fazenda);
    }

    private void validarArea(BigDecimal hectaresTotais, BigDecimal hectaresProdutivos) {
        if (hectaresProdutivos.compareTo(hectaresTotais) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A área produtiva não pode ser maior que a área total da Fazenda. Confira os dois valores em hectares.");
        }
    }

    public record FazendaCommand(
            String nome,
            BigDecimal hectaresTotais,
            BigDecimal hectaresProdutivos,
            BigDecimal produtividadeTonHa,
            String localizacao
    ) {
    }
}
