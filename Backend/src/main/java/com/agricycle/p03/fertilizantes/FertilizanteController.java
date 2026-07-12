package com.agricycle.p03.fertilizantes;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/fertilizantes")
public class FertilizanteController {

    private final CatalogoComposicaoFertilizantes catalogo;

    public FertilizanteController(CatalogoComposicaoFertilizantes catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping
    public List<ComposicaoFertilizante> listar() {
        return catalogo.listar();
    }
}
