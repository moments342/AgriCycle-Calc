package com.agricycle.p03.culturas;

import com.agricycle.p03.comum.StatusRegistro;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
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
                .map(CulturaResponse::from)
                .toList();
    }

    public record CulturaResponse(String id, String codigo, String nome, PerfilFcrResponse perfilFcr) {
        static CulturaResponse from(Cultura cultura) {
            return new CulturaResponse(
                    cultura.getId().toString(),
                    cultura.getCodigo(),
                    cultura.getNome(),
                    PerfilFcrResponse.from(cultura.getPerfilFcr())
            );
        }
    }

    public record PerfilFcrResponse(
            String codigo,
            BigDecimal nitrogenioAcimaSolo,
            BigDecimal nitrogenioAbaixoSolo,
            BigDecimal razaoResiduoAcimaSolo,
            BigDecimal razaoBiomassaAbaixoSolo,
            BigDecimal fracaoMateriaSeca
    ) {
        static PerfilFcrResponse from(PerfilFcrCultura perfilFcr) {
            if (perfilFcr == null) {
                return null;
            }
            return new PerfilFcrResponse(
                    perfilFcr.name(),
                    perfilFcr.getNitrogenioAcimaSolo(),
                    perfilFcr.getNitrogenioAbaixoSolo(),
                    perfilFcr.getRazaoResiduoAcimaSolo(),
                    perfilFcr.getRazaoBiomassaAbaixoSolo(),
                    perfilFcr.getFracaoMateriaSeca()
            );
        }
    }
}
