package com.agricycle.backend.dashboard;

import com.agricycle.backend.brcalc.BrCalcRun;
import com.agricycle.backend.common.domain.AuditableEntity;
import com.agricycle.backend.crop.CropPeriod;
import com.agricycle.backend.farm.Farm;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "calculated_flows")
public class CalculatedFlow extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private AppUser owner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farm_id", nullable = false)
    private Farm farm;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plot_id", nullable = false)
    private Plot plot;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "crop_period_id", nullable = false)
    private CropPeriod cropPeriod;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operational_record_id", nullable = false)
    private OperationalRecord operationalRecord;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "br_calc_run_id", nullable = false)
    private BrCalcRun brCalcRun;

    @Column(nullable = false)
    private LocalDate applicationDate;

    @Column(nullable = false)
    private int yearValue;

    @Column(nullable = false)
    private int monthValue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CalculatedFlowType flowType;

    @Column(length = 40)
    private String moduleCode;

    @Column(length = 50)
    private String categoryCode;

    @Column(length = 80)
    private String lciCategory;

    @Column(length = 80)
    private String compartment;

    @Column(nullable = false, length = 220)
    private String flowName;

    @Column(nullable = false, precision = 20, scale = 6)
    private BigDecimal quantity;

    @Column(nullable = false, length = 60)
    private String unit;

    @Column(nullable = false, precision = 20, scale = 6)
    private BigDecimal quantityPerHectare;

    @Column(precision = 20, scale = 6)
    private BigDecimal quantityPerKg;

    @Column(length = 120)
    private String sourceSheet;

    @Column(length = 40)
    private String sourceCell;

    protected CalculatedFlow() {
    }

    public CalculatedFlow(
            AppUser owner,
            Farm farm,
            Plot plot,
            CropPeriod cropPeriod,
            OperationalRecord operationalRecord,
            BrCalcRun brCalcRun,
            CalculatedFlowType flowType,
            String moduleCode,
            String categoryCode,
            String flowName,
            BigDecimal quantity,
            String unit,
            BigDecimal quantityPerHectare
    ) {
        this.owner = owner;
        this.farm = farm;
        this.plot = plot;
        this.cropPeriod = cropPeriod;
        this.operationalRecord = operationalRecord;
        this.brCalcRun = brCalcRun;
        this.applicationDate = operationalRecord.getApplicationDate();
        this.yearValue = applicationDate.getYear();
        this.monthValue = applicationDate.getMonthValue();
        this.flowType = flowType;
        this.moduleCode = moduleCode;
        this.categoryCode = categoryCode;
        this.flowName = flowName;
        this.quantity = quantity;
        this.unit = unit;
        this.quantityPerHectare = quantityPerHectare;
    }

    public CalculatedFlow(
            AppUser owner,
            Farm farm,
            Plot plot,
            CropPeriod cropPeriod,
            OperationalRecord operationalRecord,
            BrCalcRun brCalcRun,
            CalculatedFlowType flowType,
            String moduleCode,
            String categoryCode,
            String lciCategory,
            String compartment,
            String flowName,
            BigDecimal quantity,
            String unit,
            BigDecimal quantityPerHectare,
            BigDecimal quantityPerKg,
            String sourceSheet,
            String sourceCell
    ) {
        this(owner, farm, plot, cropPeriod, operationalRecord, brCalcRun, flowType, moduleCode, categoryCode, flowName, quantity, unit, quantityPerHectare);
        this.lciCategory = lciCategory;
        this.compartment = compartment;
        this.quantityPerKg = quantityPerKg;
        this.sourceSheet = sourceSheet;
        this.sourceCell = sourceCell;
    }

    public UUID getId() {
        return id;
    }

    public Farm getFarm() {
        return farm;
    }

    public Plot getPlot() {
        return plot;
    }

    public BrCalcRun getBrCalcRun() {
        return brCalcRun;
    }

    public LocalDate getApplicationDate() {
        return applicationDate;
    }

    public int getYearValue() {
        return yearValue;
    }

    public int getMonthValue() {
        return monthValue;
    }

    public CalculatedFlowType getFlowType() {
        return flowType;
    }

    public String getModuleCode() {
        return moduleCode;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public String getLciCategory() {
        return lciCategory;
    }

    public String getCompartment() {
        return compartment;
    }

    public String getFlowName() {
        return flowName;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getQuantityPerHectare() {
        return quantityPerHectare;
    }

    public BigDecimal getQuantityPerKg() {
        return quantityPerKg;
    }

    public String getSourceSheet() {
        return sourceSheet;
    }

    public String getSourceCell() {
        return sourceCell;
    }
}
