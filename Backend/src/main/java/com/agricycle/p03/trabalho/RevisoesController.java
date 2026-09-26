package com.agricycle.p03.trabalho;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;

@RestController
@RequestMapping("/api/trabalho")
public class RevisoesController {
    private final RevisoesService revisoes;
    public RevisoesController(RevisoesService revisoes) { this.revisoes = revisoes; }

    @GetMapping("/revisoes/{id}/prontidao")
    public RevisoesService.Prontidao prontidao(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return revisoes.prontidao(usuario, id);
    }
    @PostMapping("/revisoes/{id}/finalizacao")
    public JsonNode finalizar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Finalizar comando) {
        return revisoes.finalizar(usuario, id, comando);
    }
    @GetMapping("/inventarios/{id}/resultado-oficial")
    public JsonNode oficial(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return revisoes.oficial(usuario, id); }
    @GetMapping("/revisoes/{id}/resultado-finalizado")
    public JsonNode finalizado(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return revisoes.finalizado(usuario, id); }
    @GetMapping("/inventarios/{id}/revisoes")
    public List<InventariosService.Revisao> listar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return revisoes.listar(usuario, id); }
    @GetMapping("/revisoes/{id}")
    public InventariosService.Revisao obter(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return revisoes.obter(usuario, id); }
    @PostMapping("/inventarios/{id}/revisoes")
    public InventariosService.Inventario criar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody NovaRevisao comando) {
        return revisoes.criar(usuario, id, comando);
    }
    @PostMapping("/revisoes/{id}/descarte")
    public InventariosService.Inventario descartar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody AlterarEstado comando) {
        return revisoes.transicionar(usuario, id, comando, false);
    }
    @PostMapping("/revisoes/{id}/restauracao")
    public InventariosService.Inventario restaurar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody AlterarEstado comando) {
        return revisoes.transicionar(usuario, id, comando, true);
    }
    public record AlterarEstado(@NotNull @Positive Long versaoEsperada, @NotNull @Positive Long inventarioVersaoEsperada, @NotNull UUID chaveIdempotente) { }
    public record NovaRevisao(@NotNull @Positive Long versaoEsperada, @NotNull UUID chaveIdempotente, UUID origemRevisaoId,
                             @Valid PreparacaoNovaRevisao preparacao) { }
    public record PreparacaoNovaRevisao(@NotNull java.time.LocalDate dataInicial, @NotNull java.time.LocalDate dataFinal,
                                 @NotNull InventariosController.ModoTerritorial modoTerritorial,
                                 @NotNull @Size(max = 1000) List<@NotNull UUID> talhaoIds, InventariosController.Clima condicaoClimatica) { }
    public record Finalizar(@NotNull @Positive Long versaoEsperada, @NotNull Map<@NotNull UUID, @NotNull @Positive Long> versoesCiclos,
                            @NotNull UUID chaveIdempotente) { }
}
