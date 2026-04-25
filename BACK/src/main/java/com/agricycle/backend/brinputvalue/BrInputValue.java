package com.agricycle.backend.brinputvalue;

import com.agricycle.backend.common.domain.AuditableEntity;
import com.agricycle.backend.crop.CropPeriod;
import com.agricycle.backend.farm.Farm;
import com.agricycle.backend.plot.Plot;
import com.agricycle.backend.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "br_input_values")
public class BrInputValue extends AuditableEntity {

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

    @Column(nullable = false, length = 160)
    private String fieldKey;

    @Lob
    @Column(name = "field_value")
    private String value;

    @Column(length = 80)
    private String unit;

    @Column(length = 1000)
    private String comment;

    protected BrInputValue() {
    }

    public BrInputValue(AppUser owner, Farm farm, Plot plot, CropPeriod cropPeriod, String fieldKey, String value, String unit, String comment) {
        this.owner = owner;
        this.farm = farm;
        this.plot = plot;
        this.cropPeriod = cropPeriod;
        this.fieldKey = fieldKey;
        this.value = value;
        this.unit = unit;
        this.comment = comment;
    }

    public void update(String value, String unit, String comment) {
        this.value = value;
        this.unit = unit;
        this.comment = comment;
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

    public CropPeriod getCropPeriod() {
        return cropPeriod;
    }

    public String getFieldKey() {
        return fieldKey;
    }

    public String getValue() {
        return value;
    }

    public String getUnit() {
        return unit;
    }

    public String getComment() {
        return comment;
    }
}
