package com.agricycle.p03.anteriores;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/trabalho/calculos-anteriores")
public class CalculosAnterioresController {
    private final CalculosAnterioresService service;
    public CalculosAnterioresController(CalculosAnterioresService service) { this.service = service; }

    @GetMapping
    public List<CalculosAnterioresService.Resumo> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.listar(usuario);
    }

    @GetMapping("/{id}")
    public CalculosAnterioresService.Detalhe consultar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return service.consultar(usuario, id);
    }

    @PostMapping("/{id}/execucoes")
    public CalculosAnterioresService.Detalhe executar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id,
                                                     @Valid @RequestBody CalculosAnterioresService.Comando comando) {
        return service.executar(usuario, id, comando);
    }
}
