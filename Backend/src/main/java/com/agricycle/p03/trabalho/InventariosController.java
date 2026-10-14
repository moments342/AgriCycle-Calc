package com.agricycle.p03.trabalho;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/trabalho")
public class InventariosController {
    private final InventariosService inventarios;

    public InventariosController(InventariosService inventarios) { this.inventarios = inventarios; }

    @GetMapping("/inventarios")
    public List<InventariosService.Inventario> acessiveis(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return inventarios.acessiveis(usuario);
    }

    @GetMapping("/fazendas/{id}/contexto")
    public com.fasterxml.jackson.databind.JsonNode contexto(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return inventarios.conferirContexto(usuario, id);
    }

    @PostMapping("/fazendas/{id}/inventarios")
    public InventariosService.Inventario criar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
                                               @Valid @RequestBody NovoInventario comando) {
        return inventarios.criar(usuario, id, comando);
    }

    @GetMapping("/fazendas/{id}/inventarios")
    public List<InventariosService.Inventario> listar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return inventarios.listar(usuario, id);
    }

    @GetMapping("/inventarios/{id}")
    public InventariosService.Inventario obter(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return inventarios.obter(usuario, id);
    }

    public enum ModoTerritorial { COM_TALHOES, SEM_TALHOES }

    @PostMapping("/inventarios/{id}/arquivamento")
    public InventariosService.Inventario arquivar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
                                                 @Valid @RequestBody TrabalhoController.Arquivamento comando) {
        return inventarios.arquivar(usuario, id, comando);
    }
    public enum Clima { COOL, TEMPERATE, WARM }

    public record DadoAmbiental(@NotNull @Size(max = 80) String valor,
                                @NotBlank @Size(max = 40) String unidade, @Size(max = 240) String fonte) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Solo(@Size(max = 80) String ph,
                       @Size(max = 240) String fonte, @Valid DadoAmbiental teorArgilaPercentual,
                       @Valid DadoAmbiental carbonoOrganicoSolo, PersonalizacaoFatores personalizacao, PersonalizacaoFatores personalizacaoNitrogenio, com.fasterxml.jackson.databind.JsonNode dadosNecessarios, @Size(max = 80) String phNecessario) {
        public Solo(String ph, String fonte, DadoAmbiental argila, DadoAmbiental carbono) { this(ph, fonte, argila, carbono, null, null, null, null); }
    }
    public record SoloTalhao(@NotNull UUID talhaoId, @NotNull @Valid Solo solo) { }

    public record NovoInventario(@NotBlank @Size(max = 160) String nome, @NotNull LocalDate dataInicial,
                                 @NotNull LocalDate dataFinal, @NotNull ModoTerritorial modoTerritorial,
                                 @NotNull List<@NotNull UUID> talhaoIds, Clima condicaoClimatica, @Valid Solo solo,
                                 @Size(max = 1000) List<@NotNull @Valid SoloTalhao> solosTalhoes,
                                 @Valid DadoAmbiental precipitacao, PersonalizacaoFatores personalizacaoPrecipitacao, @Valid DadoAmbiental precipitacaoNecessaria,
                                 @NotNull @PositiveOrZero Long versaoEsperada, @NotNull UUID chaveIdempotente) { }
}
