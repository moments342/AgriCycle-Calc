package com.agricycle.p03.trabalho;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/trabalho/revisoes/{id}")
public class PersonalizacaoContextoController {
    private final PersonalizacaoContextoService service;
    public PersonalizacaoContextoController(PersonalizacaoContextoService service) { this.service = service; }
    @PutMapping("/personalizacao")
    public InventariosService.Revisao salvar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Salvar comando) {
        return service.salvar(usuario, id, comando);
    }
    @PostMapping("/migracao-personalizacao")
    public InventariosService.Revisao migrar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody CiclosController.Comando comando) {
        return service.migrar(usuario, id, comando);
    }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    // Ausência mantém o backup; null explícito ou texto vazio limpa somente o número.
    public record AjustePh(com.fasterxml.jackson.databind.JsonNode ph, @Size(max = 240) String fonte, PersonalizacaoFatores personalizacao,
        com.fasterxml.jackson.databind.JsonNode teorArgilaPercentual, com.fasterxml.jackson.databind.JsonNode carbonoOrganicoSolo,
        PersonalizacaoFatores personalizacaoNitrogenio, com.fasterxml.jackson.databind.JsonNode dadosNecessarios,
        com.fasterxml.jackson.databind.JsonNode phNecessario) { }
    public record PhTalhao(@NotNull UUID talhaoId, @NotNull @Valid AjustePh solo) { }
    public record Salvar(@NotNull Integer schemaVersao, @Valid AjustePh solo,
        com.fasterxml.jackson.databind.JsonNode precipitacao, PersonalizacaoFatores personalizacaoPrecipitacao,
        com.fasterxml.jackson.databind.JsonNode precipitacaoNecessaria, @Size(max = 1000) List<@NotNull @Valid PhTalhao> solosTalhoes,
                         @NotNull @Positive Long versaoEsperada, @NotNull UUID chaveIdempotente) { }
}
