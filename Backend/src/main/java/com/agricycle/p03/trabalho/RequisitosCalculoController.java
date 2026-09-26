package com.agricycle.p03.trabalho;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/trabalho/ciclos")
public class RequisitosCalculoController {
    private final RequisitosCalculoService requisitos;
    public RequisitosCalculoController(RequisitosCalculoService requisitos) { this.requisitos = requisitos; }
    @GetMapping("/{id}/requisitos-calculo")
    public RequisitosCalculo consultar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return requisitos.consultar(usuario, id);
    }
}
