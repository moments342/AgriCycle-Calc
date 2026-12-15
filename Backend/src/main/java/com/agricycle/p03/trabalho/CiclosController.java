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
    public CiclosService.Ciclo criar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Criar comando) {
        return ciclos.criar(usuario, id, comando);
    }
    @GetMapping("/revisoes/{id}/ciclos")
    public CiclosService.Listagem listar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return ciclos.listar(usuario, id); }
    @GetMapping("/ciclos/{id}")
    public CiclosService.Ciclo obter(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return ciclos.obter(usuario, id); }
    @PostMapping("/ciclos/{id}/reabertura")
    public CiclosService.Ciclo reabrir(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Comando comando) {
        return ciclos.transicionar(usuario, id, comando, "REABRIR_CICLO", "CONCLUIDO", "RASCUNHO");
    }
    @PostMapping("/ciclos/{id}/descarte")
    public CiclosService.Ciclo descartar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Comando comando) {
        return ciclos.transicionar(usuario, id, comando, "DESCARTAR_CICLO", "RASCUNHO", "DESCARTADO");
    }
    @PostMapping("/ciclos/{id}/restauracao")
    public CiclosService.Ciclo restaurar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Comando comando) {
        return ciclos.transicionar(usuario, id, comando, "RESTAURAR_CICLO", "DESCARTADO", "RASCUNHO");
    }
    @PutMapping("/ciclos/{id}/documento")
    public CiclosService.Ciclo salvar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Salvar comando) {
        return ciclos.salvar(usuario, id, comando);
    }
    @PostMapping("/ciclos/{id}/migracao")
    public CiclosService.Ciclo migrar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Comando comando) {
        return ciclos.migrar(usuario, id, comando);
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
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Criar(@NotNull @PositiveOrZero Long versaoEsperada, @NotNull UUID chaveIdempotente,
                       UUID talhaoId, DocumentoAgricola.Estacao estacao, @Valid EscolhaSafra escolhaSafra) { }
    public record EscolhaSafra(@NotNull UUID cicloId, @NotNull Boolean reutilizar) { }
    public record Salvar(@NotNull JsonNode documento, @NotNull UUID sessaoEdicao, @NotNull @PositiveOrZero Long versaoEsperada, @NotNull UUID chaveIdempotente) { }
    public record Retomar(@NotBlank @Size(max = 80) String subsecao, @NotNull @PositiveOrZero Long versaoEsperada, @NotNull UUID chaveIdempotente) { }
}
