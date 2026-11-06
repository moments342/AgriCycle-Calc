package com.agricycle.p03.trabalho;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trabalho")
public class ExportacoesController {
    private final ExportacoesService service;
    public ExportacoesController(ExportacoesService service) { this.service = service; }

    public record Gerar(@NotNull UUID revisaoId, @NotNull Long versaoEsperada, @NotNull UUID chaveIdempotente,
                        String escopo, String selecao, List<String> modulos, String perfil) { }

    @PostMapping("/inventarios/{id}/exportacoes")
    JsonNode gerar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @Valid @RequestBody Gerar comando) {
        return service.gerar(usuario, id, comando);
    }
    @GetMapping("/inventarios/{id}/exportacoes")
    List<JsonNode> listar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return service.listar(usuario, id); }
    @GetMapping("/revisoes/{id}/exportacoes/preparacao")
    JsonNode preparacao(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return service.preparacao(usuario, id); }
    @GetMapping("/exportacoes/{id}")
    JsonNode obter(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) { return service.obter(usuario, id); }
    @GetMapping("/exportacoes/{id}/arquivos/{tipo}")
    ResponseEntity<byte[]> baixar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id, @PathVariable String tipo) {
        var arquivo = service.baixar(usuario, id, tipo);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(arquivo.mediaType()))
                .contentLength(arquivo.bytes().length).eTag("\"" + arquivo.sha256() + "\"")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"agricycle-" + id + "." + arquivo.extensao() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header("X-Content-Type-Options", "nosniff").body(arquivo.bytes());
    }
}
