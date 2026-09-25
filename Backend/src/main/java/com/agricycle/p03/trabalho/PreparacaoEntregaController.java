package com.agricycle.p03.trabalho;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/trabalho/revisoes/{id}")
public class PreparacaoEntregaController {
    private final PreparacaoEntregaService service;
    public PreparacaoEntregaController(PreparacaoEntregaService service) { this.service = service; }
    @GetMapping("/preparacao-entrega")
    public JsonNode obter(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return service.obter(usuario, id); }
    @PutMapping("/preparacao-entrega")
    public JsonNode salvar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Salvar comando) {
        return service.salvar(usuario, id, null, comando);
    }
    @PutMapping("/qualidade/{contribuicaoId}")
    public JsonNode qualidade(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @PathVariable UUID contribuicaoId, @Valid @RequestBody Salvar comando) {
        return service.salvar(usuario, id, contribuicaoId, comando);
    }
    public record Salvar(@NotNull @Positive Long versaoEsperada, @NotNull UUID chaveIdempotente, @NotNull JsonNode dados) { }
}
