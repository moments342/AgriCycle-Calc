package com.agricycle.backend.plot;

import com.agricycle.backend.common.domain.AuditableEntity;
import com.agricycle.backend.farm.Farm;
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
import java.util.UUID;

@Entity
@Table(name = "plots")
public class Plot extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farm_id", nullable = false)
    private Farm farm;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal areaHectares;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlotStatus status;

    protected Plot() {
    }

    public Plot(Farm farm, String name, BigDecimal areaHectares, PlotStatus status) {
        this.farm = farm;
        this.name = name;
        this.areaHectares = areaHectares;
        this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public Farm getFarm() {
        return farm;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getAreaHectares() {
        return areaHectares;
    }

    public PlotStatus getStatus() {
        return status;
    }

    public void update(String name, BigDecimal areaHectares, PlotStatus status) {
        this.name = name;
        this.areaHectares = areaHectares;
        this.status = status;
    }
}
