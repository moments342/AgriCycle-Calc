package com.agricycle.backend.record;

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

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "operational_record_items")
public class OperationalRecordItem extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operational_record_id", nullable = false)
    private OperationalRecord operationalRecord;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private OperationalItemCategory category;

    @Column(name = "item_name", nullable = false, length = 180)
    private String itemName;

    @Column(name = "catalog_code", length = 160)
    private String catalogCode;

    @Column(nullable = false, precision = 16, scale = 4)
    private BigDecimal quantity;

    @Column(nullable = false, length = 40)
    private String unit;

    @Column(name = "density_kg_per_m3", precision = 12, scale = 4)
    private BigDecimal densityKgPerM3;

    @Column(name = "benefit_time_years", precision = 8, scale = 4)
    private BigDecimal benefitTimeYears;

    @Column(name = "active_ingredient_name", length = 160)
    private String activeIngredientName;

    @Column(name = "active_ingredient_concentration", precision = 12, scale = 4)
    private BigDecimal activeIngredientConcentration;

    @Column(name = "composition_n_percent", precision = 8, scale = 4)
    private BigDecimal compositionNPercent;

    @Column(name = "composition_p2o5_percent", precision = 8, scale = 4)
    private BigDecimal compositionP2o5Percent;

    @Column(name = "composition_k2o_percent", precision = 8, scale = 4)
    private BigDecimal compositionK2oPercent;

    @Column(name = "reliability_score")
    private Integer reliabilityScore;

    @Column(name = "completeness_score")
    private Integer completenessScore;

    @Column(name = "temporal_difference_score")
    private Integer temporalDifferenceScore;

    @Column(name = "geographical_difference_score")
    private Integer geographicalDifferenceScore;

    @Column(name = "technological_difference_score")
    private Integer technologicalDifferenceScore;

    @Column(length = 500)
    private String notes;

    protected OperationalRecordItem() {
    }

    public OperationalRecordItem(
            OperationalItemCategory category,
            String itemName,
            String catalogCode,
            BigDecimal quantity,
            String unit,
            BigDecimal densityKgPerM3,
            BigDecimal benefitTimeYears,
            String activeIngredientName,
            BigDecimal activeIngredientConcentration,
            BigDecimal compositionNPercent,
            BigDecimal compositionP2o5Percent,
            BigDecimal compositionK2oPercent,
            Integer reliabilityScore,
            Integer completenessScore,
            Integer temporalDifferenceScore,
            Integer geographicalDifferenceScore,
            Integer technologicalDifferenceScore,
            String notes
    ) {
        this.category = category;
        this.itemName = itemName;
        this.catalogCode = catalogCode;
        this.quantity = quantity;
        this.unit = unit;
        this.densityKgPerM3 = densityKgPerM3;
        this.benefitTimeYears = benefitTimeYears;
        this.activeIngredientName = activeIngredientName;
        this.activeIngredientConcentration = activeIngredientConcentration;
        this.compositionNPercent = compositionNPercent;
        this.compositionP2o5Percent = compositionP2o5Percent;
        this.compositionK2oPercent = compositionK2oPercent;
        this.reliabilityScore = reliabilityScore;
        this.completenessScore = completenessScore;
        this.temporalDifferenceScore = temporalDifferenceScore;
        this.geographicalDifferenceScore = geographicalDifferenceScore;
        this.technologicalDifferenceScore = technologicalDifferenceScore;
        this.notes = notes;
    }

    void attachTo(OperationalRecord operationalRecord) {
        this.operationalRecord = operationalRecord;
    }

    public UUID getId() {
        return id;
    }

    public OperationalItemCategory getCategory() {
        return category;
    }

    public String getItemName() {
        return itemName;
    }

    public String getCatalogCode() {
        return catalogCode;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getDensityKgPerM3() {
        return densityKgPerM3;
    }

    public BigDecimal getBenefitTimeYears() {
        return benefitTimeYears;
    }

    public String getActiveIngredientName() {
        return activeIngredientName;
    }

    public BigDecimal getActiveIngredientConcentration() {
        return activeIngredientConcentration;
    }

    public BigDecimal getCompositionNPercent() {
        return compositionNPercent;
    }

    public BigDecimal getCompositionP2o5Percent() {
        return compositionP2o5Percent;
    }

    public BigDecimal getCompositionK2oPercent() {
        return compositionK2oPercent;
    }

    public Integer getReliabilityScore() {
        return reliabilityScore;
    }

    public Integer getCompletenessScore() {
        return completenessScore;
    }

    public Integer getTemporalDifferenceScore() {
        return temporalDifferenceScore;
    }

    public Integer getGeographicalDifferenceScore() {
        return geographicalDifferenceScore;
    }

    public Integer getTechnologicalDifferenceScore() {
        return technologicalDifferenceScore;
    }

    public String getNotes() {
        return notes;
    }
}
