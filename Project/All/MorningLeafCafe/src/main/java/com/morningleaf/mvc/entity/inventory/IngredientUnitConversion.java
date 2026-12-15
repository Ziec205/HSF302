package com.morningleaf.mvc.entity.inventory;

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

/** Tier 2 Item-specific packaging unit anchored directly to its ingredient's base unit (e.g. 1 Carton 1L = 1000 ml). */
@Entity
@Table(name = "ingredient_unit_conversions")
public class IngredientUnitConversion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "conversion_id")
    private Integer conversionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ingredient_id", nullable = false)
    private Ingredient ingredient;

    @Column(name = "unit_name", nullable = false, length = 50)
    private String unitName;

    /** Multiplier to convert 1 of this packaging unit into the ingredient's base unit. */
    @Column(name = "to_base_factor", nullable = false, precision = 18, scale = 6)
    private BigDecimal toBaseFactor;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public Integer getConversionId() {
        return conversionId;
    }

    public void setConversionId(Integer conversionId) {
        this.conversionId = conversionId;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public void setIngredient(Ingredient ingredient) {
        this.ingredient = ingredient;
    }

    public String getUnitName() {
        return unitName;
    }

    public void setUnitName(String unitName) {
        this.unitName = unitName;
    }

    public BigDecimal getToBaseFactor() {
        return toBaseFactor;
    }

    public void setToBaseFactor(BigDecimal toBaseFactor) {
        this.toBaseFactor = toBaseFactor;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
