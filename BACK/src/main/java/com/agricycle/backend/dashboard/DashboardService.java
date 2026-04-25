package com.agricycle.backend.dashboard;

import com.agricycle.backend.brcalc.BrCalcRunStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DashboardService {

    private final CalculatedFlowRepository calculatedFlowRepository;

    public DashboardService(CalculatedFlowRepository calculatedFlowRepository) {
        this.calculatedFlowRepository = calculatedFlowRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary(UUID ownerId, DashboardFilter filter) {
        List<CalculatedFlow> flows = findFlows(ownerId, filter);
        List<FlowTotal> biosphereTotals = totalsByFlow(flows, CalculatedFlowType.BIOSPHERE);
        List<FlowTotal> technosphereTotals = totalsByFlow(flows, CalculatedFlowType.TECHNOSPHERE);
        return new DashboardSummary(
                flows.stream().map(flow -> flow.getFarm().getId()).distinct().count(),
                flows.stream().map(flow -> flow.getPlot().getId()).distinct().count(),
                flows.stream().map(flow -> flow.getBrCalcRun().getId()).distinct().count(),
                biosphereTotals,
                technosphereTotals,
                totalsByModule(flows),
                totalsByCategory(flows)
        );
    }

    @Transactional(readOnly = true)
    public List<PeriodTotal> monthly(UUID ownerId, DashboardFilter filter) {
        return periodTotals(findFlows(ownerId, filter), true);
    }

    @Transactional(readOnly = true)
    public List<PeriodTotal> annual(UUID ownerId, DashboardFilter filter) {
        return periodTotals(findFlows(ownerId, filter), false);
    }

    @Transactional(readOnly = true)
    public List<PlotRanking> plotsRanking(UUID ownerId, DashboardFilter filter) {
        Map<PlotKey, BigDecimal> totals = new LinkedHashMap<>();
        findFlows(ownerId, filter).stream()
                .filter(flow -> flow.getFlowType() == CalculatedFlowType.BIOSPHERE)
                .forEach(flow -> totals.merge(
                        new PlotKey(flow.getPlot().getId(), flow.getPlot().getName()),
                        flow.getQuantity(),
                        BigDecimal::add
                ));
        return totals.entrySet().stream()
                .map(entry -> new PlotRanking(entry.getKey().plotId(), entry.getKey().plotName(), entry.getValue()))
                .sorted(Comparator.comparing(PlotRanking::totalQuantity).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FarmComparison> farmsComparison(UUID ownerId, DashboardFilter filter) {
        Map<FarmKey, BigDecimal> totals = new LinkedHashMap<>();
        findFlows(ownerId, filter).stream()
                .filter(flow -> flow.getFlowType() == CalculatedFlowType.BIOSPHERE)
                .forEach(flow -> totals.merge(
                        new FarmKey(flow.getFarm().getId(), flow.getFarm().getName()),
                        flow.getQuantity(),
                        BigDecimal::add
                ));
        return totals.entrySet().stream()
                .map(entry -> new FarmComparison(entry.getKey().farmId(), entry.getKey().farmName(), entry.getValue()))
                .sorted(Comparator.comparing(FarmComparison::totalQuantity).reversed())
                .toList();
    }

    private List<CalculatedFlow> findFlows(UUID ownerId, DashboardFilter filter) {
        return calculatedFlowRepository.findDashboardFlows(
                ownerId,
                BrCalcRunStatus.STALE,
                filter.from(),
                filter.to(),
                filter.year(),
                filter.farmId(),
                filter.plotId()
        );
    }

    private List<PeriodTotal> periodTotals(List<CalculatedFlow> flows, boolean monthly) {
        Map<PeriodKey, BigDecimal> totals = new LinkedHashMap<>();
        flows.stream()
                .filter(flow -> flow.getFlowType() == CalculatedFlowType.BIOSPHERE)
                .forEach(flow -> {
                    PeriodKey key = new PeriodKey(
                            flow.getYearValue(),
                            monthly ? flow.getMonthValue() : null,
                            flow.getModuleCode(),
                            flow.getFlowName(),
                            flow.getUnit()
                    );
                    totals.merge(key, flow.getQuantity(), BigDecimal::add);
                });
        return totals.entrySet().stream()
                .map(entry -> new PeriodTotal(
                        entry.getKey().year(),
                        entry.getKey().month(),
                        entry.getKey().moduleCode(),
                        entry.getKey().flowName(),
                        entry.getKey().unit(),
                        entry.getValue()
                ))
                .sorted(Comparator.comparing(PeriodTotal::year)
                        .thenComparing(total -> total.month() == null ? 0 : total.month())
                        .thenComparing(PeriodTotal::flowName))
                .toList();
    }

    private List<FlowTotal> totalsByFlow(List<CalculatedFlow> flows, CalculatedFlowType flowType) {
        Map<FlowKey, BigDecimal> totals = new LinkedHashMap<>();
        flows.stream()
                .filter(flow -> flow.getFlowType() == flowType)
                .forEach(flow -> totals.merge(
                        new FlowKey(flow.getFlowName(), flow.getUnit()),
                        flow.getQuantity(),
                        BigDecimal::add
                ));
        return totals.entrySet().stream()
                .map(entry -> new FlowTotal(entry.getKey().flowName(), entry.getKey().unit(), entry.getValue()))
                .sorted(Comparator.comparing(FlowTotal::flowName))
                .toList();
    }

    private List<ModuleTotal> totalsByModule(List<CalculatedFlow> flows) {
        Map<ModuleKey, BigDecimal> totals = new LinkedHashMap<>();
        flows.stream()
                .filter(flow -> flow.getFlowType() == CalculatedFlowType.BIOSPHERE)
                .forEach(flow -> totals.merge(
                        new ModuleKey(flow.getModuleCode(), flow.getUnit()),
                        flow.getQuantity(),
                        BigDecimal::add
                ));
        return totals.entrySet().stream()
                .map(entry -> new ModuleTotal(entry.getKey().moduleCode(), entry.getKey().unit(), entry.getValue()))
                .sorted(Comparator.comparing(ModuleTotal::moduleCode))
                .toList();
    }

    private List<CategoryTotal> totalsByCategory(List<CalculatedFlow> flows) {
        Map<CategoryKey, BigDecimal> totals = new LinkedHashMap<>();
        flows.stream()
                .filter(flow -> flow.getFlowType() == CalculatedFlowType.TECHNOSPHERE)
                .forEach(flow -> totals.merge(
                        new CategoryKey(flow.getCategoryCode(), flow.getUnit()),
                        flow.getQuantity(),
                        BigDecimal::add
                ));
        return totals.entrySet().stream()
                .map(entry -> new CategoryTotal(entry.getKey().categoryCode(), entry.getKey().unit(), entry.getValue()))
                .sorted(Comparator.comparing(CategoryTotal::categoryCode))
                .toList();
    }

    public record DashboardFilter(LocalDate from, LocalDate to, Integer year, UUID farmId, UUID plotId) {
    }

    public record DashboardSummary(
            long farmsWithResults,
            long plotsWithResults,
            long runsWithResults,
            List<FlowTotal> biosphereTotals,
            List<FlowTotal> technosphereTotals,
            List<ModuleTotal> moduleTotals,
            List<CategoryTotal> categoryTotals
    ) {
    }

    public record FlowTotal(String flowName, String unit, BigDecimal totalQuantity) {
    }

    public record ModuleTotal(String moduleCode, String unit, BigDecimal totalQuantity) {
    }

    public record CategoryTotal(String categoryCode, String unit, BigDecimal totalQuantity) {
    }

    public record PeriodTotal(Integer year, Integer month, String moduleCode, String flowName, String unit, BigDecimal totalQuantity) {
    }

    public record PlotRanking(UUID plotId, String plotName, BigDecimal totalQuantity) {
    }

    public record FarmComparison(UUID farmId, String farmName, BigDecimal totalQuantity) {
    }

    private record FlowKey(String flowName, String unit) {
    }

    private record ModuleKey(String moduleCode, String unit) {
    }

    private record CategoryKey(String categoryCode, String unit) {
    }

    private record PeriodKey(Integer year, Integer month, String moduleCode, String flowName, String unit) {
    }

    private record PlotKey(UUID plotId, String plotName) {
    }

    private record FarmKey(UUID farmId, String farmName) {
    }
}
