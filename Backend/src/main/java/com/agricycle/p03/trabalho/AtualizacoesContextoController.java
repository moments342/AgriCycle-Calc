package com.agricycle.p03.trabalho;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/trabalho/revisoes/{id}/atualizacoes-contexto")
public class AtualizacoesContextoController {
    private final AtualizacoesContextoService contextos;
    public AtualizacoesContextoController(AtualizacoesContextoService contextos) { this.contextos = contextos; }
    @GetMapping
    public AtualizacoesContextoService.Comparacao comparar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
            @RequestParam(required = false) InventariosController.Clima condicaoClimatica) {
        return contextos.comparar(usuario, id, condicaoClimatica);
    }
    @PostMapping
    public InventariosService.Revisao adotar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Adotar comando) {
        return contextos.adotar(usuario, id, comando);
    }
    public record Adotar(@NotNull @Positive Long versaoEsperada, @NotBlank @Size(max = 64) String comparacao,
            @NotNull UUID chaveIdempotente, InventariosController.Clima condicaoClimatica) { }
}
