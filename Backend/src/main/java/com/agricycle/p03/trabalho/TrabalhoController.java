package com.agricycle.p03.trabalho;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/trabalho")
public class TrabalhoController {
    private final TrabalhoService trabalho;
    private final FazendasTrabalhoService fazendas;
    private final CatalogoRegioes regioes;

    public TrabalhoController(TrabalhoService trabalho, FazendasTrabalhoService fazendas, CatalogoRegioes regioes) {
        this.trabalho = trabalho;
        this.fazendas = fazendas;
        this.regioes = regioes;
    }

    @GetMapping("/projetos")
    public List<TrabalhoService.Projeto> projetos(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return trabalho.projetos(usuario);
    }

    @PostMapping("/projetos")
    public TrabalhoService.Projeto criarProjeto(@AuthenticationPrincipal UsuarioAutenticado usuario,
                                                @Valid @RequestBody NomeProjeto comando) {
        return trabalho.criarProjeto(usuario, comando);
    }

    @GetMapping("/projetos/{id}")
    public TrabalhoService.Projeto projeto(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return trabalho.consultarProjeto(usuario, id);
    }

    @GetMapping("/projetos/{id}/auditoria")
    public List<ComandosTrabalho.Evento> auditoria(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return trabalho.auditoria(usuario, id);
    }

    @PutMapping("/projetos/{id}")
    public TrabalhoService.Projeto renomearProjeto(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
                                                   @Valid @RequestBody NomeProjeto comando) {
        return trabalho.renomearProjeto(usuario, id, comando);
    }

    public record NomeProjeto(@NotBlank @Size(max = 160) String nome,
                              @NotNull @PositiveOrZero Long versaoEsperada,
                              @NotNull UUID chaveIdempotente) { }

    @GetMapping("/regioes")
    public List<CatalogoRegioes.Regiao> regioes() { return regioes.listar(); }

    @GetMapping("/projetos/{id}/fazendas")
    public List<FazendasTrabalhoService.Fazenda> fazendas(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return fazendas.listar(usuario, id);
    }

    @PostMapping("/projetos/{id}/fazendas")
    public FazendasTrabalhoService.Fazenda criarFazenda(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
                                                       @Valid @RequestBody NovaFazenda comando) {
        return fazendas.criar(usuario, id, comando);
    }

    @GetMapping("/fazendas/{id}")
    public FazendasTrabalhoService.Fazenda fazenda(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return fazendas.obter(usuario, id);
    }

    public record NovoTalhao(@NotBlank @Size(max = 160) String nome,
                             @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 6) BigDecimal area) { }

    public record NovaFazenda(@NotBlank @Size(max = 160) String nome, @Size(max = 160) String produtor,
                              @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 6) BigDecimal areaTotal,
                              @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 6) BigDecimal areaProdutiva,
                              @NotBlank String regiaoId, @NotNull List<@NotNull @Valid NovoTalhao> talhoes,
                              @NotNull @PositiveOrZero Long versaoEsperada, @NotNull UUID chaveIdempotente) { }
}
