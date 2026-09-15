package com.agricycle.p03.trabalho;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/trabalho")
public class CiclosController {
    private final CiclosService ciclos;
    public CiclosController(CiclosService ciclos) { this.ciclos = ciclos; }
    @PostMapping("/revisoes/{id}/ciclos")
    public CiclosService.Ciclo criar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Comando comando) {
        return ciclos.criar(usuario, id, comando);
    }
    @GetMapping("/revisoes/{id}/ciclos")
    public CiclosService.Listagem listar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return ciclos.listar(usuario, id); }
    @GetMapping("/ciclos/{id}")
    public CiclosService.Ciclo obter(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return ciclos.obter(usuario, id); }
    @PutMapping("/ciclos/{id}/documento")
    public CiclosService.Ciclo salvar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Salvar comando) {
        return ciclos.salvar(usuario, id, comando);
    }
    @PutMapping("/ciclos/{id}/retomada")
    public CiclosService.PontoRetomada retomar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Retomar comando) {
        return ciclos.retomar(usuario, id, comando);
    }
    @PostMapping("/ciclos/{id}/copiar-etapa")
    public CiclosService.Ciclo copiar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Copiar comando) {
        return ciclos.copiar(usuario, id, comando);
    }
    public record Copiar(@NotNull UUID origemCicloId, @NotNull @Positive Long origemVersaoEsperada, @NotNull UUID etapaId,
                         @NotNull @PositiveOrZero Long versaoEsperada, @NotNull UUID chaveIdempotente) { }
    public record Comando(@NotNull @PositiveOrZero Long versaoEsperada, @NotNull UUID chaveIdempotente) { }
    public record Salvar(@NotNull JsonNode documento, @NotNull UUID sessaoEdicao, @NotNull @PositiveOrZero Long versaoEsperada, @NotNull UUID chaveIdempotente) { }
    public record Retomar(@NotBlank @Size(max = 80) String subsecao, @NotNull @PositiveOrZero Long versaoEsperada, @NotNull UUID chaveIdempotente) { }
}
