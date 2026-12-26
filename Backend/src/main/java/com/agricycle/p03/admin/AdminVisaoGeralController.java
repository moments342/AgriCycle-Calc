package com.agricycle.p03.admin;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminVisaoGeralController {
    private final AdminVisaoGeralService visaoGeral;

    public AdminVisaoGeralController(AdminVisaoGeralService visaoGeral) {
        this.visaoGeral = visaoGeral;
    }

    @GetMapping("/api/admin/visao-geral")
    public AdminVisaoGeralService.VisaoGeral consultar() {
        return visaoGeral.consultar();
    }
}
