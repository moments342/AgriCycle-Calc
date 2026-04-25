package com.agricycle.backend.farm;

import com.agricycle.backend.common.domain.AuditableEntity;
import com.agricycle.backend.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "farms")
public class Farm extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private AppUser owner;

    @Column(nullable = false, length = 140)
    private String name;

    @Column(length = 180)
    private String location;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAreaHectares;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal productiveAreaHectares;

    protected Farm() {
    }

    public Farm(AppUser owner, String name, String location, BigDecimal totalAreaHectares, BigDecimal productiveAreaHectares) {
        this.owner = owner;
        this.name = name;
        this.location = location;
        this.totalAreaHectares = totalAreaHectares;
        this.productiveAreaHectares = productiveAreaHectares;
    }

    public UUID getId() {
        return id;
    }

    public AppUser getOwner() {
        return owner;
    }

    public String getName() {
        return name;
    }

    public String getLocation() {
        return location;
    }

    public BigDecimal getTotalAreaHectares() {
        return totalAreaHectares;
    }

    public BigDecimal getProductiveAreaHectares() {
        return productiveAreaHectares;
    }

    public void update(String name, String location, BigDecimal totalAreaHectares, BigDecimal productiveAreaHectares) {
        this.name = name;
        this.location = location;
        this.totalAreaHectares = totalAreaHectares;
        this.productiveAreaHectares = productiveAreaHectares;
    }
}
