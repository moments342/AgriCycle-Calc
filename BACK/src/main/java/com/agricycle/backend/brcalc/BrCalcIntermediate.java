package com.agricycle.backend.brcalc;

import com.agricycle.backend.common.domain.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "br_calc_intermediates")
public class BrCalcIntermediate extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "br_calc_run_id", nullable = false)
    private BrCalcRun brCalcRun;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private BrCalcModuleCode moduleCode;

    @Column(nullable = false, length = 120)
    private String sourceSheet;

    @Column(length = 40)
    private String sourceCell;

    @Column(nullable = false, length = 220)
    private String label;

    @Column(length = 80)
    private String unit;

    @Column(name = "intermediate_value", precision = 20, scale = 6)
    private BigDecimal value;

    @Lob
    private String sourceFormula;

    protected BrCalcIntermediate() {
    }

    public BrCalcIntermediate(
            BrCalcRun brCalcRun,
            BrCalcModuleCode moduleCode,
            String sourceSheet,
            String sourceCell,
            String label,
            String unit,
            BigDecimal value,
            String sourceFormula
    ) {
        this.brCalcRun = brCalcRun;
        this.moduleCode = moduleCode;
        this.sourceSheet = sourceSheet;
        this.sourceCell = sourceCell;
        this.label = label;
        this.unit = unit;
        this.value = value;
        this.sourceFormula = sourceFormula;
    }

    public BrCalcModuleCode getModuleCode() {
        return moduleCode;
    }

    public String getSourceSheet() {
        return sourceSheet;
    }

    public String getSourceCell() {
        return sourceCell;
    }

    public String getLabel() {
        return label;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getValue() {
        return value;
    }

    public String getSourceFormula() {
        return sourceFormula;
    }
}
