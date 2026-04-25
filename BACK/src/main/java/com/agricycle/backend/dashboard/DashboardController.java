package com.agricycle.backend.dashboard;

import com.agricycle.backend.auth.AuthenticatedUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public DashboardService.DashboardSummary summary(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) UUID farmId,
            @RequestParam(required = false) UUID plotId
    ) {
        return dashboardService.summary(authenticatedUser.id(), new DashboardService.DashboardFilter(from, to, year, farmId, plotId));
    }

    @GetMapping("/monthly")
    public List<DashboardService.PeriodTotal> monthly(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) UUID farmId,
            @RequestParam(required = false) UUID plotId
    ) {
        return dashboardService.monthly(authenticatedUser.id(), new DashboardService.DashboardFilter(from, to, year, farmId, plotId));
    }

    @GetMapping("/annual")
    public List<DashboardService.PeriodTotal> annual(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) UUID farmId,
            @RequestParam(required = false) UUID plotId
    ) {
        return dashboardService.annual(authenticatedUser.id(), new DashboardService.DashboardFilter(from, to, year, farmId, plotId));
    }

    @GetMapping("/plots-ranking")
    public List<DashboardService.PlotRanking> plotsRanking(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) UUID farmId,
            @RequestParam(required = false) UUID plotId
    ) {
        return dashboardService.plotsRanking(authenticatedUser.id(), new DashboardService.DashboardFilter(from, to, year, farmId, plotId));
    }

    @GetMapping("/farms-comparison")
    public List<DashboardService.FarmComparison> farmsComparison(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) UUID farmId,
            @RequestParam(required = false) UUID plotId
    ) {
        return dashboardService.farmsComparison(authenticatedUser.id(), new DashboardService.DashboardFilter(from, to, year, farmId, plotId));
    }
}
