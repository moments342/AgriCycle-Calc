package com.agricycle.backend.crop;

import com.agricycle.backend.common.domain.AuditableEntity;
import com.agricycle.backend.plot.Plot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "crop_periods")
public class CropPeriod extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plot_id", nullable = false)
    private Plot plot;

    @Column(nullable = false, length = 120)
    private String cropName;

    @Column(nullable = false)
    private LocalDate startDate;

    private LocalDate endDate;

    @Column(length = 500)
    private String notes;

    protected CropPeriod() {
    }

    public CropPeriod(Plot plot, String cropName, LocalDate startDate, LocalDate endDate, String notes) {
        this.plot = plot;
        this.cropName = cropName;
        this.startDate = startDate;
        this.endDate = endDate;
        this.notes = notes;
    }

    public UUID getId() {
        return id;
    }

    public Plot getPlot() {
        return plot;
    }

    public String getCropName() {
        return cropName;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public String getNotes() {
        return notes;
    }

    public boolean includes(LocalDate date) {
        boolean starts = !date.isBefore(startDate);
        boolean ends = endDate == null || !date.isAfter(endDate);
        return starts && ends;
    }

    public void update(String cropName, LocalDate startDate, LocalDate endDate, String notes) {
        this.cropName = cropName;
        this.startDate = startDate;
        this.endDate = endDate;
        this.notes = notes;
    }
}
