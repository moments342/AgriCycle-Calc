package com.agricycle.p03.dashboards;

import com.agricycle.p03.seguranca.AcessoProduto;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/dashboards")
public class DashboardController {

    private final DashboardService dashboardService;
    private final AcessoProduto acessoProduto;

    public DashboardController(DashboardService dashboardService, AcessoProduto acessoProduto) {
        this.dashboardService = dashboardService;
        this.acessoProduto = acessoProduto;
    }

    @GetMapping("/semestral")
    public List<DashboardService.IndicadorPeriodo> semestral(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(required = false) UUID fazendaId,
            @RequestParam(required = false) UUID talhaoId,
            @RequestParam(required = false) UUID culturaId
    ) {
        acessoProduto.exigirUsuario(usuario);
        return dashboardService.semestral(usuario.id(), new DashboardService.Filtros(fazendaId, talhaoId, culturaId));
    }

    @GetMapping("/anual")
    public List<DashboardService.IndicadorPeriodo> anual(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(required = false) UUID fazendaId,
            @RequestParam(required = false) UUID talhaoId,
            @RequestParam(required = false) UUID culturaId
    ) {
        acessoProduto.exigirUsuario(usuario);
        return dashboardService.anual(usuario.id(), new DashboardService.Filtros(fazendaId, talhaoId, culturaId));
    }
}
