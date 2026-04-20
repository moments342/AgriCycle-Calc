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
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "br_calc_module_results")
public class BrCalcModuleResult extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "br_calc_run_id", nullable = false)
    private BrCalcRun brCalcRun;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private BrCalcModuleCode moduleCode;

    @Column(nullable = false, length = 160)
    private String moduleDisplayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BrCalcModuleStatus status;

    @Column(length = 500)
    private String note;

    @Column(name = "result_payload_json", columnDefinition = "text")
    private String resultPayloadJson;

    protected BrCalcModuleResult() {
    }

    public BrCalcModuleResult(
            BrCalcModuleCode moduleCode,
            String moduleDisplayName,
            BrCalcModuleStatus status,
            String note,
            String resultPayloadJson
    ) {
        this.moduleCode = moduleCode;
        this.moduleDisplayName = moduleDisplayName;
        this.status = status;
        this.note = note;
        this.resultPayloadJson = resultPayloadJson;
    }

    void attachTo(BrCalcRun brCalcRun) {
        this.brCalcRun = brCalcRun;
    }

    public UUID getId() {
        return id;
    }

    public BrCalcRun getBrCalcRun() {
        return brCalcRun;
    }

    public BrCalcModuleCode getModuleCode() {
        return moduleCode;
    }

    public String getModuleDisplayName() {
        return moduleDisplayName;
    }

    public BrCalcModuleStatus getStatus() {
        return status;
    }

    public String getNote() {
        return note;
    }

    public String getResultPayloadJson() {
        return resultPayloadJson;
    }
}
