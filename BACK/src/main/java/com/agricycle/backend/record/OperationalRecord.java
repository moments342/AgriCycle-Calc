package com.agricycle.backend.record;

import com.agricycle.backend.common.domain.AuditableEntity;
import com.agricycle.backend.crop.CropPeriod;
import com.agricycle.backend.plot.Plot;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "operational_records")
public class OperationalRecord extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plot_id", nullable = false)
    private Plot plot;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "crop_period_id", nullable = false)
    private CropPeriod cropPeriod;

    @Column(nullable = false)
    private LocalDate applicationDate;

    @Column(length = 1000)
    private String notes;

    @OneToMany(mappedBy = "operationalRecord", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OperationalRecordItem> items = new ArrayList<>();

    protected OperationalRecord() {
    }

    public OperationalRecord(Plot plot, CropPeriod cropPeriod, LocalDate applicationDate, String notes) {
        this.plot = plot;
        this.cropPeriod = cropPeriod;
        this.applicationDate = applicationDate;
        this.notes = notes;
    }

    public void addItem(OperationalRecordItem item) {
        item.attachTo(this);
        items.add(item);
    }

    public void update(Plot plot, CropPeriod cropPeriod, LocalDate applicationDate, String notes) {
        this.plot = plot;
        this.cropPeriod = cropPeriod;
        this.applicationDate = applicationDate;
        this.notes = notes;
    }

    public void replaceItems(List<OperationalRecordItem> nextItems) {
        items.clear();
        nextItems.forEach(this::addItem);
    }

    public UUID getId() {
        return id;
    }

    public Plot getPlot() {
        return plot;
    }

    public CropPeriod getCropPeriod() {
        return cropPeriod;
    }

    public LocalDate getApplicationDate() {
        return applicationDate;
    }

    public String getNotes() {
        return notes;
    }

    public List<OperationalRecordItem> getItems() {
        return items;
    }
}
