package com.agricycle.backend.brcalc;

import com.agricycle.backend.common.domain.AuditableEntity;
import com.agricycle.backend.record.OperationalRecord;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "br_calc_runs")
public class BrCalcRun extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operational_record_id", nullable = false)
    private OperationalRecord operationalRecord;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ClimateCondition climateCondition;

    @Column(nullable = false, precision = 6, scale = 3)
    private BigDecimal soilPh;

    @Column(nullable = false, length = 10)
    private String phClass;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BrCalcRunStatus status;

    @OneToMany(mappedBy = "brCalcRun", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BrCalcModuleResult> moduleResults = new ArrayList<>();

    protected BrCalcRun() {
    }

    public BrCalcRun(
            OperationalRecord operationalRecord,
            ClimateCondition climateCondition,
            BigDecimal soilPh,
            String phClass,
            BrCalcRunStatus status
    ) {
        this.operationalRecord = operationalRecord;
        this.climateCondition = climateCondition;
        this.soilPh = soilPh;
        this.phClass = phClass;
        this.status = status;
    }

    public void addModuleResult(BrCalcModuleResult moduleResult) {
        moduleResult.attachTo(this);
        moduleResults.add(moduleResult);
    }

    public void setStatus(BrCalcRunStatus status) {
        this.status = status;
    }

    public void markStale() {
        this.status = BrCalcRunStatus.STALE;
    }

    public UUID getId() {
        return id;
    }

    public OperationalRecord getOperationalRecord() {
        return operationalRecord;
    }

    public ClimateCondition getClimateCondition() {
        return climateCondition;
    }

    public BigDecimal getSoilPh() {
        return soilPh;
    }

    public String getPhClass() {
        return phClass;
    }

    public BrCalcRunStatus getStatus() {
        return status;
    }

    public List<BrCalcModuleResult> getModuleResults() {
        return moduleResults;
    }
}
