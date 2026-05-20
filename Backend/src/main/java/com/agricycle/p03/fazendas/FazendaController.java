package com.agricycle.p03.fazendas;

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
@RequestMapping("/api/fazendas")
public class FazendaController {

    private final FazendaService fazendaService;
    private final AcessoProduto acessoProduto;

    public FazendaController(FazendaService fazendaService, AcessoProduto acessoProduto) {
        this.fazendaService = fazendaService;
        this.acessoProduto = acessoProduto;
    }

    @GetMapping
    public List<FazendaResponse> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        acessoProduto.exigirUsuario(usuario);
        return fazendaService.listarAtivas(usuario.id()).stream().map(FazendaResponse::from).toList();
    }

    @PostMapping
    public FazendaResponse criar(@AuthenticationPrincipal UsuarioAutenticado usuario, @Valid @RequestBody FazendaRequest request) {
        acessoProduto.exigirUsuario(usuario);
        return FazendaResponse.from(fazendaService.criar(usuario.id(), request.toCommand()));
    }

    @PutMapping("/{id}")
    public FazendaResponse atualizar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody FazendaRequest request) {
        acessoProduto.exigirUsuario(usuario);
        return FazendaResponse.from(fazendaService.atualizar(usuario.id(), id, request.toCommand()));
    }

    @PostMapping("/{id}/arquivar")
    public FazendaResponse arquivar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        acessoProduto.exigirUsuario(usuario);
        return FazendaResponse.from(fazendaService.arquivar(usuario.id(), id));
    }

    public record FazendaRequest(
            @NotBlank String nome,
            @NotNull @DecimalMin("0.01") BigDecimal hectaresTotais,
            @NotNull @DecimalMin("0.01") BigDecimal hectaresProdutivos,
            @NotNull @DecimalMin("0.01") BigDecimal produtividadeTonHa,
            @NotBlank String localizacao
    ) {
        FazendaService.FazendaCommand toCommand() {
            return new FazendaService.FazendaCommand(nome, hectaresTotais, hectaresProdutivos, produtividadeTonHa, localizacao);
        }
    }

    public record FazendaResponse(
            String id,
            String nome,
            BigDecimal hectaresTotais,
            BigDecimal hectaresProdutivos,
            BigDecimal produtividadeTonHa,
            String localizacao,
            String status
    ) {
        static FazendaResponse from(Fazenda fazenda) {
            return new FazendaResponse(
                    fazenda.getId().toString(),
                    fazenda.getNome(),
                    fazenda.getHectaresTotais(),
                    fazenda.getHectaresProdutivos(),
                    fazenda.getProdutividadeTonHa(),
                    fazenda.getLocalizacao(),
                    fazenda.getStatus().name()
            );
        }
    }
}
