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
    private final CatalogoMunicipios municipios;
    private final TalhoesTrabalhoService talhoes;

    public TrabalhoController(TrabalhoService trabalho, FazendasTrabalhoService fazendas, CatalogoRegioes regioes, CatalogoMunicipios municipios, TalhoesTrabalhoService talhoes) {
        this.trabalho = trabalho;
        this.fazendas = fazendas;
        this.regioes = regioes;
        this.municipios = municipios;
        this.talhoes = talhoes;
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
    public List<ComandosTrabalho.Evento> auditoria(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
                                                 @RequestParam(defaultValue = "true") boolean agruparAutosaves) {
        return trabalho.auditoria(usuario, id, agruparAutosaves);
    }

    @PutMapping("/projetos/{id}")
    public TrabalhoService.Projeto renomearProjeto(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
                                                   @Valid @RequestBody NomeProjeto comando) {
        return trabalho.renomearProjeto(usuario, id, comando);
    }

    public record NomeProjeto(@NotBlank @Size(max = 160) String nome,
                              @NotNull @PositiveOrZero Long versaoEsperada,
                              @NotNull UUID chaveIdempotente) { }

    @PostMapping("/projetos/{id}/arquivamento")
    public TrabalhoService.Projeto arquivarProjeto(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
                                                   @Valid @RequestBody Arquivamento comando) {
        return trabalho.arquivar(usuario, id, comando);
    }

    public record Arquivamento(@NotNull Boolean arquivado, @Size(max = 160) String novoNome,
                               @NotNull @PositiveOrZero Long versaoEsperada, @NotNull UUID chaveIdempotente) { }

    @GetMapping("/regioes")
    public List<CatalogoRegioes.Regiao> regioes() { return regioes.listar(); }

    @GetMapping("/municipios")
    public List<CatalogoMunicipios.Municipio> municipios() { return municipios.listar(); }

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

    @PutMapping("/fazendas/{id}")
    public FazendasTrabalhoService.Fazenda editarFazenda(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
                                                        @Valid @RequestBody EditarFazenda comando) {
        return fazendas.editar(usuario, id, comando);
    }

    public record EditarFazenda(@NotBlank @Size(max = 160) String nome, @Size(max = 160) String produtor,
                                @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 6) BigDecimal areaTotal,
                                @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 6) BigDecimal areaProdutiva,
                                @Size(max = 7) String municipioId, @NotNull @PositiveOrZero Long versaoEsperada,
                                @NotNull UUID chaveIdempotente) { }

    @PostMapping("/fazendas/{id}/talhoes")
    public FazendasTrabalhoService.Fazenda criarTalhao(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
                                                      @Valid @RequestBody CriarTalhao comando) {
        return talhoes.criar(usuario, id, comando);
    }

    public record CriarTalhao(@NotBlank @Size(max = 160) String nome,
                              @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 6) BigDecimal area,
                              @NotNull @PositiveOrZero Long versaoEsperada, @NotNull UUID chaveIdempotente) { }

    @PostMapping("/fazendas/{id}/arquivamento")
    public FazendasTrabalhoService.Fazenda arquivarFazenda(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
                                                         @Valid @RequestBody Arquivamento comando) {
        return fazendas.arquivar(usuario, id, comando);
    }

    public record NovaFazenda(@NotBlank @Size(max = 160) String nome, @Size(max = 160) String produtor,
                              @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 6) BigDecimal areaTotal,
                              @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 6) BigDecimal areaProdutiva,
                              @Size(max = 7) String municipioId, @Size(max = 220) String regiaoId,
                              @NotNull List<@NotNull @Valid NovoTalhao> talhoes,
                              @NotNull @PositiveOrZero Long versaoEsperada, @NotNull UUID chaveIdempotente) { }

    @PostMapping("/fazendas/{id}/movimentacao")
    public FazendasTrabalhoService.Fazenda moverFazenda(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
                                                       @Valid @RequestBody MoverFazenda comando) {
        return fazendas.mover(usuario, id, comando);
    }

    public record MoverFazenda(@NotNull UUID projetoDestinoId, @NotNull @PositiveOrZero Long versaoEsperada,
                               @NotNull @PositiveOrZero Long versaoProjetoOrigem, @NotNull @PositiveOrZero Long versaoProjetoDestino,
                               @NotNull UUID chaveIdempotente) { }

    @PutMapping("/fazendas/{fazendaId}/talhoes/{id}")
    public FazendasTrabalhoService.Fazenda editarTalhao(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID fazendaId,
                                                       @PathVariable UUID id, @Valid @RequestBody EditarTalhao comando) {
        return talhoes.editar(usuario, fazendaId, id, comando);
    }

    @PostMapping("/fazendas/{fazendaId}/talhoes/{id}/exclusao")
    public FazendasTrabalhoService.Fazenda excluirTalhao(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID fazendaId,
                                                        @PathVariable UUID id, @Valid @RequestBody ExcluirTalhao comando) {
        return talhoes.excluir(usuario, fazendaId, id, comando);
    }

    public record EditarTalhao(@NotBlank @Size(max = 160) String nome,
                               @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 6) BigDecimal area,
                               @NotNull @PositiveOrZero Long versaoEsperada, @NotNull @PositiveOrZero Long versaoFazenda, @NotNull UUID chaveIdempotente) { }
    public record ExcluirTalhao(@NotNull @PositiveOrZero Long versaoEsperada, @NotNull @PositiveOrZero Long versaoFazenda, @NotNull UUID chaveIdempotente) { }
}
