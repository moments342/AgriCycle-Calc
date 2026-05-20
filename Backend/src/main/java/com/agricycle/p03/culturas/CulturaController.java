package com.agricycle.p03.culturas;

import com.agricycle.p03.comum.StatusRegistro;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/culturas")
public class CulturaController {

    private final CulturaRepository culturaRepository;

    public CulturaController(CulturaRepository culturaRepository) {
        this.culturaRepository = culturaRepository;
    }

    @GetMapping
    public List<CulturaResponse> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return culturaRepository.findAllByStatusOrderByNomeAsc(StatusRegistro.ATIVO).stream()
                .map(cultura -> new CulturaResponse(cultura.getId().toString(), cultura.getCodigo(), cultura.getNome()))
                .toList();
    }

    public record CulturaResponse(String id, String codigo, String nome) {
    }
}
