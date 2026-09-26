package com.agricycle.p03.trabalho;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/trabalho")
public class ResultadosCicloController {
    private final ResultadosCicloService resultados;
    private final LoteCalculo lotes;
    public ResultadosCicloController(ResultadosCicloService resultados, LoteCalculo lotes) {
        this.resultados = resultados;
        this.lotes = lotes;
    }
    @PostMapping("/ciclos/{id}/conclusao")
    public LoteCalculo.Conclusao concluir(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Concluir comando) {
        return lotes.concluir(usuario, id, comando);
    }
    @PostMapping("/ciclos/{id}/recalculos")
    public LoteCalculo.Conclusao recalcular(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Concluir comando) {
        return lotes.recalcular(usuario, id, comando);
    }
    @GetMapping("/ciclos/{id}/resultados")
    public List<JsonNode> historico(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return resultados.historico(usuario, id); }
    @GetMapping("/revisoes/{id}/previa")
    public ResultadosCicloService.Previa previa(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
            @RequestParam(required = false) UUID cicloId, @RequestParam(required = false) String motor, @RequestParam(required = false) String produto) {
        return resultados.previa(usuario, id, cicloId, motor, produto);
    }
    public record Concluir(@NotNull @Positive Long versaoEsperada, @NotNull @Positive Long revisaoVersaoEsperada, @NotNull UUID chaveIdempotente) { }
}
