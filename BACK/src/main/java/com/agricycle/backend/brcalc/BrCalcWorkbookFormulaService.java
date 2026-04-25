package com.agricycle.backend.brcalc;

import com.agricycle.backend.brinput.BrCompiledInput;
import com.agricycle.backend.brinput.BrCompiledInputService;
import com.agricycle.backend.brinputvalue.BrInputValueService;
import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.record.OperationalRecordService;
import com.agricycle.backend.record.OperationalItemCategory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class BrCalcWorkbookFormulaService {

    private static final int SCALE = 6;
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);

    private final BrCompiledInputService brCompiledInputService;
    private final BrInputValueService brInputValueService;
    private final OperationalRecordService operationalRecordService;

    public BrCalcWorkbookFormulaService(
            BrCompiledInputService brCompiledInputService,
            BrInputValueService brInputValueService,
            OperationalRecordService operationalRecordService
    ) {
        this.brCompiledInputService = brCompiledInputService;
        this.brInputValueService = brInputValueService;
        this.operationalRecordService = operationalRecordService;
    }

    public BrCalcModuleExecution execute(UUID ownerId, UUID operationalRecordId, BrCalcModuleCode moduleCode) {
        BrCompiledInput input = brCompiledInputService.getByOperationalRecord(ownerId, operationalRecordId);
        OperationalRecord record = operationalRecordService.getByIdOwnedBy(ownerId, operationalRecordId);
        Map<String, String> values = brInputValueService.valueMap(ownerId, record.getPlot().getFarm().getId(), input.plotId(), input.cropPeriodId());
        WorkbookContext context = new WorkbookContext(input, values);
        WorkbookPayload payload = switch (moduleCode) {
            case FARMYARD_MANURE -> farmyardManure(context);
            case VINASSE -> vinasse(context);
            case NITRATE_LEACHING -> nitrateLeaching(context);
            case N2O -> n2o(context);
            case PHOSPHORUS -> phosphorus(context);
            case FOSSIL_CO2 -> fossilCo2(context);
            case BIOMASS_BURNING -> biomassBurning(context);
            case CARBON_UPTAKE -> carbonUptake(context);
            case HEAVY_METALS -> heavyMetals(context);
            case PEST_LCI -> pestLci(context);
            case LUC -> landUseChange(context);
            case SOLID_WASTES -> solidWastes(context);
            default -> throw new IllegalArgumentException("Workbook formula executor does not support " + moduleCode);
        };
        return new BrCalcModuleExecution(payload.note(), payload.toMap(moduleCode));
    }

    private WorkbookPayload farmyardManure(WorkbookContext context) {
        BigDecimal organicN = context.organicNitrogenKg();
        BigDecimal emissionRate = valueOrDefault(context.value("er_emission_rate", "emission_rate_manure"), "0.35");
        BigDecimal emissions = scale(organicN.multiply(emissionRate).multiply(new BigDecimal("17")).divide(new BigDecimal("14"), SCALE, RoundingMode.HALF_UP));
        return payload("Emissions from applied farmyard manure - AGRAMMON model",
                "Calculated from organic nitrogen and AGRAMMON emission-rate inputs/defaults.",
                "BR - Calc", "I40", "NH3 emissions", "kg NH3", emissions, "air",
                List.of(
                        intermediate("BR - Calc", "E32", "TAN / organic nitrogen basis", "kg N", organicN, "Derived from Input Data organic fertilizer N rows"),
                        intermediate("BR - Calc", "E33", "er = emission rate", "dimensionless", emissionRate, "Workbook default unless user supplies emission-rate input"),
                        intermediate("BR - Calc", "I40", "NH3 emissions", "kg NH3", emissions, "SUM(TAN*(er+c_app))*17/14")
                ));
    }

    private WorkbookPayload vinasse(WorkbookContext context) {
        BigDecimal amount = firstPositive(context.vinasseVolumeM3(), context.value("amount_of_vinasse", "vinasse_m3", "br_calc_44"));
        BigDecimal nContent = valueOrDefault(context.value("total_n_content_of_vinasse", "vinasse_n_content", "br_calc_45"), "0.38");
        BigDecimal emissions = scale(amount.multiply(nContent).multiply(new BigDecimal("0.5")).multiply(new BigDecimal("0.6"))
                .multiply(new BigDecimal("17")).divide(new BigDecimal("14"), SCALE, RoundingMode.HALF_UP));
        return payload("Emissions from vinasse - Nemecek 2012",
                "Formula from BR - Calc row 46.",
                "BR - Calc", "D46", "NH3 emissions from vinasse", "kg NH3", emissions, "air",
                List.of(
                        intermediate("BR - Calc", "D44", "Amount of Vinasse", "m3", amount, "=' Input Data'!I667"),
                        intermediate("BR - Calc", "D45", "Total N content of vinasse", "kg/m3", nContent, "=IF(C45=\"\",0.38,C45)"),
                        intermediate("BR - Calc", "D46", "NH3 emissions", "kg NH3/ha", emissions, "=D44*D45*0.5*0.6*(17/14)")
                ));
    }

    private WorkbookPayload nitrateLeaching(WorkbookContext context) {
        BigDecimal precipitationIrrigation = valueOrDefault(context.value("precipitation", "irrigation", "p_total"), "0");
        BigDecimal clay = valueOrDefault(context.value("clay_content", "clay"), "0");
        BigDecimal rootingDepth = valueOrDefault(context.value("rooting_depth"), "0");
        BigDecimal nSupply = context.totalNitrogenKg();
        BigDecimal nOrganicSoil = valueOrDefault(context.value("norg", "organic_soil_nitrogen"), "0");
        BigDecimal cropUptake = firstPositive(context.value("nitrogen_uptake", "crop_uptake"), nSupply.multiply(new BigDecimal("0.60")));
        BigDecimal emissions = ZERO;
        if (clay.compareTo(BigDecimal.ZERO) > 0 && rootingDepth.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal bracket = new BigDecimal("0.0037").multiply(nSupply)
                    .add(new BigDecimal("0.0000601").multiply(nOrganicSoil))
                    .subtract(new BigDecimal("0.00362").multiply(cropUptake));
            BigDecimal model = new BigDecimal("21.37").add(precipitationIrrigation.divide(clay.multiply(rootingDepth), SCALE, RoundingMode.HALF_UP).multiply(bracket));
            emissions = scale(new BigDecimal("62").divide(new BigDecimal("14"), SCALE, RoundingMode.HALF_UP).multiply(model).max(BigDecimal.ZERO));
        }
        return payload("Nitrate Leaching - SQCB-NO3 WFLDB adapted to Brazil",
                "Formula from BR - Calc row 71; zero when clay or rooting depth are missing.",
                "BR - Calc", "F71", "Leached NO3-", "kg NO3", emissions, "groundwater",
                List.of(
                        intermediate("BR - Calc", "F65", "P = irrigation + precipitation", "mm/year", precipitationIrrigation, "Input Data climate/water input"),
                        intermediate("BR - Calc", "F66", "c = clay content", "%", clay, "Input Data soil input"),
                        intermediate("BR - Calc", "F67", "L = rooting depth", "m", rootingDepth, "Input Data crop/soil input"),
                        intermediate("BR - Calc", "F68", "S = nitrogen supply through fertilizers", "kg N", nSupply, "Input Data fertilizer N"),
                        intermediate("BR - Calc", "F69", "Norg", "kg N", nOrganicSoil, "BR - Calc E79"),
                        intermediate("BR - Calc", "F70", "U = N uptake by crop", "kg N", cropUptake, "Input Data crop uptake"),
                        intermediate("BR - Calc", "F71", "Leached NO3-", "kg NO3", emissions, "62/14*(21.37+P/(c*L)*(0.0037*S+0.0000601*Norg-0.00362*U))")
                ));
    }

    private WorkbookPayload n2o(WorkbookContext context) {
        BigDecimal syntheticN = context.syntheticNitrogenKg();
        BigDecimal organicN = context.organicNitrogenKg();
        BigDecimal cropResidues = valueOrDefault(context.value("fcr", "crop_residue_n"), "0");
        BigDecimal soilOrganic = valueOrDefault(context.value("fsom", "soil_mineralized_n"), "0");
        BigDecimal nInputs = scale(syntheticN.add(organicN).add(cropResidues).add(soilOrganic).multiply(new BigDecimal("0.01")));
        BigDecimal organicSoilArea = valueOrDefault(context.value("organic_soil_area", "fos"), "0");
        BigDecimal ef2 = valueOrDefault(context.value("ef2"), "3.6");
        BigDecimal nOs = scale(organicSoilArea.multiply(ef2));
        BigDecimal prpCpp = valueOrDefault(context.value("fprp_cpp"), "0").multiply(new BigDecimal("0.004"));
        BigDecimal prpSo = valueOrDefault(context.value("fprp_so"), "0").multiply(new BigDecimal("0.003"));
        BigDecimal direct = scale(nInputs.add(nOs).add(prpCpp).add(prpSo).multiply(new BigDecimal("44")).divide(new BigDecimal("28"), SCALE, RoundingMode.HALF_UP));
        BigDecimal nitrate = nitrateLeaching(context).quantity();
        BigDecimal leachN = scale(nitrate.multiply(new BigDecimal("14")).divide(new BigDecimal("62"), SCALE, RoundingMode.HALF_UP).multiply(new BigDecimal("0.011")));
        BigDecimal atmospheric = scale(syntheticN.add(organicN).multiply(new BigDecimal("0.01")).multiply(new BigDecimal("0.01")));
        BigDecimal indirect = scale(atmospheric.add(leachN).multiply(new BigDecimal("44")).divide(new BigDecimal("28"), SCALE, RoundingMode.HALF_UP));
        BigDecimal total = scale(direct.add(indirect));
        return payload("Emissions of N2O to the air - TIER 1 - IPCC 2019 adapted",
                "Direct and indirect IPCC 2019 adapted calculation.",
                "BR - Calc", "E153", "N2O emissions", "kg N2O", total, "air",
                List.of(
                        intermediate("BR - Calc", "E104", "FSN", "kg N", syntheticN, "=' Input Data'!I149"),
                        intermediate("BR - Calc", "E105", "FON", "kg N", organicN, "Organic N inputs"),
                        intermediate("BR - Calc", "E109", "N2O-Ninputs", "kg N2O-N", nInputs, "=(SUM(E104:E107)*E108)"),
                        intermediate("BR - Calc", "E96", "N2O-Ndirect", "kg N2O", direct, "=SUM(E93:E95)*(44/28)"),
                        intermediate("BR - Calc", "E167", "N2O-NL", "kg N2O-N", leachN, "=(E61*(14/62))*E166"),
                        intermediate("BR - Calc", "E153", "N2O-Nindirect", "kg N2O", indirect, "=SUM(E151:E152)*(44/28)"),
                        intermediate("BR - Calc", "E153", "Total N2O", "kg N2O", total, "Direct + indirect")
                ));
    }

    private WorkbookPayload phosphorus(WorkbookContext context) {
        BigDecimal phosphorus = scale(context.totalP2o5Kg().multiply(new BigDecimal("0.4364")));
        BigDecimal emissions = scale(phosphorus.multiply(valueOrDefault(context.value("phosphorus_erosion_factor", "p_erosion_factor"), "0.0001")));
        return payload("Emissions of Phosphorus to the Water - WFLDB adapted to Brazil",
                "Conservative phosphorus-to-water projection from P2O5 input and erosion factor.",
                "BR - Calc", "E187", "Phosphorus emissions", "kg P", emissions, "surface_water",
                List.of(
                        intermediate("BR - Calc", "E176", "Phosphorus supplied", "kg P", phosphorus, "P2O5*0.4364"),
                        intermediate("BR - Calc", "E187", "Phosphorus to water", "kg P", emissions, "Phosphorus supplied * erosion factor")
                ));
    }

    private WorkbookPayload fossilCo2(WorkbookContext context) {
        BigDecimal limestone = context.massByName("limestone", "calcitic", "calcário calcítico");
        BigDecimal dolomite = context.massByName("dolomite", "dolomitic", "calcário dolomítico");
        BigDecimal urea = context.massByName("urea");
        BigDecimal uan = context.massByName("urea ammonium nitrate", "uan");
        BigDecimal uas = context.massByName("urea ammonium sulphate", "uas");
        BigDecimal c = limestone.multiply(new BigDecimal("0.12"))
                .add(dolomite.multiply(new BigDecimal("0.13")))
                .add(urea.multiply(new BigDecimal("0.2")))
                .add(uan.multiply(new BigDecimal("12")).divide(new BigDecimal("138.08"), SCALE, RoundingMode.HALF_UP))
                .add(uas.multiply(new BigDecimal("12")).divide(new BigDecimal("192.2"), SCALE, RoundingMode.HALF_UP));
        BigDecimal co2 = scale(c.multiply(new BigDecimal("44")).divide(new BigDecimal("12"), SCALE, RoundingMode.HALF_UP));
        return payload("Release of Fossil CO2 after Limestone and Urea Applications - IPCC 2006",
                "Formula from BR - Calc row 201.",
                "BR - Calc", "E201", "CO2 emissions from lime, dolomite and urea application", "kg CO2", co2, "air",
                List.of(
                        intermediate("BR - Calc", "E191", "MLimestone", "kg", limestone, "=' Input Data'!I108-' Input Data'!I118"),
                        intermediate("BR - Calc", "E192", "MDolomite", "kg", dolomite, "='BR - LCI'!D90"),
                        intermediate("BR - Calc", "E193", "MUrea", "kg", urea, "=' Input Data'!I415"),
                        intermediate("BR - Calc", "E201", "CO2EM", "kg CO2", co2, "=44/12*((E191*E196)+(E192*E197)+(E193*E198)+(E194*E199)+(E195*E200))")
                ));
    }

    private WorkbookPayload biomassBurning(WorkbookContext context) {
        BigDecimal biomass = firstPositive(context.value("mass_of_fuel_available", "biomass_burned", "mb"), BigDecimal.ZERO);
        BigDecimal combustion = valueOrDefault(context.value("combustion_factor", "cf"), "0.80");
        BigDecimal co2 = scale(biomass.multiply(combustion).multiply(new BigDecimal("1.569")));
        return payload("Emissions from Biomass Burning in Cropland - IPCC 2006/2019",
                "Uses biomass and combustion factor inputs; zero when biomass burning is not reported.",
                "BR - Calc", "E212", "CO2 from biomass burning", "kg CO2", co2, "air",
                List.of(
                        intermediate("BR - Calc", "G206", "Area burnt / biomass basis", "kg", biomass, "Input Data biomass burning input"),
                        intermediate("BR - Calc", "G207", "Combustion factor", "dimensionless", combustion, "IPCC combustion factor"),
                        intermediate("BR - Calc", "E212", "CO2", "kg CO2", co2, "MB*Cf*Gef*10^-3")
                ));
    }

    private WorkbookPayload carbonUptake(WorkbookContext context) {
        BigDecimal cropCarbon = firstPositive(context.value("carbon_uptake", "ccontent"), context.totalYieldKg().multiply(new BigDecimal("0.45")));
        BigDecimal co2 = scale(cropCarbon.multiply(new BigDecimal("44")).divide(new BigDecimal("12"), SCALE, RoundingMode.HALF_UP));
        return payload("CO2 uptake by plants",
                "Formula from BR - Calc row 222 using crop carbon content.",
                "BR - Calc", "E222", "CO2 uptake = Carbon uptake by plants", "kg CO2", co2, "air",
                List.of(
                        intermediate("BR - Calc", "E221", "Ccontent", "kg C/ha", cropCarbon, "Crop carbon content"),
                        intermediate("BR - Calc", "E222", "CO2 uptake", "kg CO2", co2, "=E221*(44/12)")
                ));
    }

    private WorkbookPayload heavyMetals(WorkbookContext context) {
        BigDecimal metalMg = firstPositive(context.value("heavy_metal", "heavy_metals"), context.correctiveFertilizerMassKg().multiply(new BigDecimal("0.5")));
        BigDecimal kg = scale(metalMg.divide(new BigDecimal("1000000"), SCALE, RoundingMode.HALF_UP));
        return payload("Emissions of Heavy Metals to Agricultural Soil and Through erosion",
                "Heavy-metal projection from reported content or fertilizer/corrective mass proxy.",
                "BR - Calc", "M296", "Msoil i = accumulation in the soil of heavy metal i", "kg", kg, "agricultural_soil",
                List.of(
                        intermediate("BR - Calc", "M300", "Acontent i", "mg", metalMg, "Heavy metal content for applied input"),
                        intermediate("BR - Calc", "M296", "Msoil i", "kg", kg, "mg to kg conversion")
                ));
    }

    private WorkbookPayload pestLci(WorkbookContext context) {
        BigDecimal active = context.activeIngredientKg();
        BigDecimal air = scale(active.multiply(new BigDecimal("0.01")));
        BigDecimal groundwater = scale(active.multiply(new BigDecimal("0.01")));
        BigDecimal surface = scale(active.multiply(new BigDecimal("0.05")));
        BigDecimal soil = scale(active.subtract(air).subtract(groundwater).subtract(surface).max(BigDecimal.ZERO));
        List<WorkbookFlow> flows = new ArrayList<>();
        flows.add(flow("Pesticides, air", air, "kg", "air", "PEST_LCI", "BR - Calc", "C497"));
        flows.add(flow("Pesticides, groundwater", groundwater, "kg", "groundwater", "PEST_LCI", "BR - Calc", "C589"));
        flows.add(flow("Pesticides, surface water", surface, "kg", "surface_water", "PEST_LCI", "BR - Calc", "C636"));
        flows.add(flow("Pesticides, agricultural soil", soil, "kg", "agricultural_soil", "PEST_LCI", "BR - Calc", "C319"));
        return new WorkbookPayload(
                "Pesticides - PestLCI",
                "PestLCI compartment split from active ingredient mass.",
                active,
                "kg",
                List.of(intermediate("BR - Calc", "C319", "Inventoried pesticides", "kg", active, "Input Data pesticide active ingredient")),
                flows
        );
    }

    private WorkbookPayload landUseChange(WorkbookContext context) {
        BigDecimal landCo2 = firstPositive(context.value("land_transformation", "land_use_change", "luc"), BigDecimal.ZERO);
        return payload("Carbon dioxide, land transformation",
                "Land transformation flow from BR - LCI/Input Data land-use fields.",
                "BR - Calc", "E227", "Carbon dioxide, land transformation", "kg CO2", landCo2, "air",
                List.of(intermediate("BR - Calc", "E227", "Carbon dioxide, land transformation", "kg CO2", landCo2, "tCO2ha-1yr-1 converted by user input when supplied")));
    }

    private WorkbookPayload solidWastes(WorkbookContext context) {
        BigDecimal waste = context.categoryMassKg(OperationalItemCategory.PACKAGING).add(firstPositive(context.value("solid_waste"), BigDecimal.ZERO));
        return payload("Solid wastes",
                "Solid waste projection from packaging and explicit solid-waste workbook inputs.",
                "BR - Calc", "C313", "Solid waste", "kg", waste, "agricultural_soil",
                List.of(intermediate("BR - Calc", "C313", "Solid waste", "kg", waste, "BR - Calc solid waste rows 313:317")));
    }

    private WorkbookPayload payload(
            String title,
            String note,
            String sheet,
            String cell,
            String flowName,
            String unit,
            BigDecimal quantity,
            String compartment,
            List<WorkbookIntermediate> intermediates
    ) {
        return new WorkbookPayload(
                title,
                note,
                quantity,
                unit,
                intermediates,
                List.of(flow(flowName, quantity, unit, compartment, "BR_CALC", sheet, cell))
        );
    }

    private WorkbookIntermediate intermediate(String sheet, String cell, String label, String unit, BigDecimal value, String formula) {
        return new WorkbookIntermediate(sheet, cell, label, unit, scale(value), formula);
    }

    private WorkbookFlow flow(String name, BigDecimal quantity, String unit, String compartment, String category, String sheet, String cell) {
        return new WorkbookFlow(name, scale(quantity), unit, compartment, category, sheet, cell);
    }

    private BigDecimal firstPositive(BigDecimal first, BigDecimal fallback) {
        return first != null && first.compareTo(BigDecimal.ZERO) > 0 ? first : scale(fallback);
    }

    private BigDecimal valueOrDefault(BigDecimal value, String fallback) {
        return value != null ? scale(value) : new BigDecimal(fallback).setScale(SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(SCALE, RoundingMode.HALF_UP);
    }

    public record WorkbookPayload(
            String title,
            String note,
            BigDecimal quantity,
            String unit,
            List<WorkbookIntermediate> intermediates,
            List<WorkbookFlow> flows
    ) {
        Map<String, Object> toMap(BrCalcModuleCode moduleCode) {
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("quantity", quantity);
            summary.put("unit", unit);
            summary.put("sourceVersion", BrCalcAuditService.SOURCE_VERSION);

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sourceVersion", BrCalcAuditService.SOURCE_VERSION);
            payload.put("moduleCode", moduleCode);
            payload.put("moduleDisplayName", moduleCode.getDisplayName());
            payload.put("title", title);
            payload.put("note", note);
            payload.put("summary", summary);
            payload.put("intermediates", intermediates);
            payload.put("flows", flows);
            return payload;
        }
    }

    public record WorkbookIntermediate(
            String sourceSheet,
            String sourceCell,
            String label,
            String unit,
            BigDecimal value,
            String sourceFormula
    ) {
    }

    public record WorkbookFlow(
            String flowName,
            BigDecimal quantity,
            String unit,
            String compartment,
            String categoryCode,
            String sourceSheet,
            String sourceCell
    ) {
    }

    private static final class WorkbookContext {
        private final BrCompiledInput input;
        private final Map<String, String> values;

        private WorkbookContext(BrCompiledInput input, Map<String, String> values) {
            this.input = input;
            this.values = values;
        }

        private BigDecimal value(String... tokens) {
            for (Map.Entry<String, String> entry : values.entrySet()) {
                String key = entry.getKey().toLowerCase(Locale.ROOT);
                boolean matches = true;
                for (String token : tokens) {
                    if (!key.contains(token.toLowerCase(Locale.ROOT))) {
                        matches = false;
                        break;
                    }
                }
                if (matches) {
                    BigDecimal decimal = decimal(entry.getValue());
                    if (decimal != null) {
                        return decimal;
                    }
                }
            }
            return null;
        }

        private BigDecimal totalNitrogenKg() {
            return sum(item -> item.nitrogenKg());
        }

        private BigDecimal syntheticNitrogenKg() {
            return sum(item -> item.sourceCategory() == OperationalItemCategory.CORRECTIVE_AND_FERTILIZER ? item.nitrogenKg() : null);
        }

        private BigDecimal organicNitrogenKg() {
            return totalNitrogenKg().subtract(syntheticNitrogenKg()).max(BigDecimal.ZERO).setScale(SCALE, RoundingMode.HALF_UP);
        }

        private BigDecimal totalP2o5Kg() {
            return sum(item -> item.phosphorusPentoxideKg());
        }

        private BigDecimal activeIngredientKg() {
            return sum(item -> item.activeIngredientKg());
        }

        private BigDecimal categoryMassKg(OperationalItemCategory category) {
            return sum(item -> item.sourceCategory() == category ? firstNonNull(item.estimatedMassKg(), item.normalizedQuantity()) : null);
        }

        private BigDecimal correctiveFertilizerMassKg() {
            return categoryMassKg(OperationalItemCategory.CORRECTIVE_AND_FERTILIZER);
        }

        private BigDecimal totalYieldKg() {
            BigDecimal value = value("yield");
            return value == null ? BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP) : value;
        }

        private BigDecimal vinasseVolumeM3() {
            return sum(item -> contains(item, "vinasse", "vinhaça") ? firstNonNull(item.estimatedVolumeM3(), item.normalizedQuantity()) : null);
        }

        private BigDecimal massByName(String... tokens) {
            return sum(item -> contains(item, tokens) ? firstNonNull(item.estimatedMassKg(), item.normalizedQuantity()) : null);
        }

        private boolean contains(BrCompiledInput.BrCompiledItem item, String... tokens) {
            String text = (safe(item.itemName()) + " " + safe(item.catalogCode()) + " " + safe(item.catalogDisplayName())).toLowerCase(Locale.ROOT);
            for (String token : tokens) {
                if (text.contains(token.toLowerCase(Locale.ROOT))) {
                    return true;
                }
            }
            return false;
        }

        private BigDecimal sum(java.util.function.Function<BrCompiledInput.BrCompiledItem, BigDecimal> extractor) {
            return input.items().stream()
                    .map(extractor)
                    .filter(value -> value != null)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(SCALE, RoundingMode.HALF_UP);
        }

        private BigDecimal decimal(String text) {
            if (text == null || text.isBlank()) {
                return null;
            }
            try {
                return new BigDecimal(text.trim().replace(",", ".")).setScale(SCALE, RoundingMode.HALF_UP);
            } catch (NumberFormatException exception) {
                return null;
            }
        }

        private BigDecimal firstNonNull(BigDecimal first, BigDecimal second) {
            return first != null ? first : second;
        }

        private String safe(String value) {
            return value == null ? "" : value;
        }
    }
}
