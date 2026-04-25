package com.agricycle.backend.brcalc;

import com.agricycle.backend.common.domain.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "br_calc_input_snapshots")
public class BrCalcInputSnapshot extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "br_calc_run_id", nullable = false)
    private BrCalcRun brCalcRun;

    @Column(nullable = false, length = 80)
    private String sourceVersion;

    @Lob
    @Column(nullable = false)
    private String snapshotJson;

    protected BrCalcInputSnapshot() {
    }

    public BrCalcInputSnapshot(BrCalcRun brCalcRun, String sourceVersion, String snapshotJson) {
        this.brCalcRun = brCalcRun;
        this.sourceVersion = sourceVersion;
        this.snapshotJson = snapshotJson;
    }

    public String getSourceVersion() {
        return sourceVersion;
    }

    public String getSnapshotJson() {
        return snapshotJson;
    }
}
