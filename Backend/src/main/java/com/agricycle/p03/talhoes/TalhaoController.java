package com.agricycle.p03.talhoes;

import com.agricycle.p03.seguranca.AcessoProduto;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
public class TalhaoController {

    private final TalhaoService talhaoService;
    private final AcessoProduto acessoProduto;

    public TalhaoController(TalhaoService talhaoService, AcessoProduto acessoProduto) {
        this.talhaoService = talhaoService;
        this.acessoProduto = acessoProduto;
    }

    @GetMapping("/api/fazendas/{fazendaId}/talhoes")
    public List<TalhaoResponse> listar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID fazendaId) {
        acessoProduto.exigirUsuario(usuario);
        return talhaoService.listar(usuario.id(), fazendaId).stream().map(TalhaoResponse::from).toList();
    }

    @PostMapping("/api/fazendas/{fazendaId}/talhoes")
    public TalhaoResponse criar(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID fazendaId,
            @Valid @RequestBody TalhaoRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return TalhaoResponse.from(talhaoService.criar(usuario.id(), fazendaId, request.toCommand()));
    }

    @PutMapping("/api/talhoes/{id}")
    public TalhaoResponse atualizar(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody TalhaoRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return TalhaoResponse.from(talhaoService.atualizar(usuario.id(), id, request.toCommand()));
    }

    @PostMapping("/api/talhoes/{id}/arquivar")
    public TalhaoResponse arquivar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        acessoProduto.exigirUsuario(usuario);
        return TalhaoResponse.from(talhaoService.arquivar(usuario.id(), id));
    }

    public record TalhaoRequest(
            @NotBlank String nome,
            @NotNull @DecimalMin("0.01") BigDecimal hectares,
            @NotNull UUID culturaId
    ) {
        TalhaoService.TalhaoCommand toCommand() {
            return new TalhaoService.TalhaoCommand(nome, hectares, culturaId);
        }
    }

    public record TalhaoResponse(
            String id,
            String fazendaId,
            String nome,
            BigDecimal hectares,
            String culturaId,
            String culturaNome,
            String status
    ) {
        static TalhaoResponse from(Talhao talhao) {
            return new TalhaoResponse(
                    talhao.getId().toString(),
                    talhao.getFazenda().getId().toString(),
                    talhao.getNome(),
                    talhao.getHectares(),
                    talhao.getCultura().getId().toString(),
                    talhao.getCultura().getNome(),
                    talhao.getStatus().name()
            );
        }
    }
}
