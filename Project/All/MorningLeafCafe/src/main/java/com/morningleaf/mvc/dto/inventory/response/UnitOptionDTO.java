package com.morningleaf.mvc.dto.inventory.response;

import java.math.BigDecimal;

/** One selectable unit option for an ingredient (either Tier 1 Global Unit or Tier 2 Item-Specific Conversion). */
public class UnitOptionDTO {

    /** Key format: "U:<unitId>" for Global Unit, "C:<conversionId>" for Item-Specific Conversion. */
    private final String key;
    private final String label;
    private final BigDecimal toBaseFactor;
    private final String baseSymbol;
    private final boolean itemSpecific;

    public UnitOptionDTO(String key, String label, BigDecimal toBaseFactor, String baseSymbol, boolean itemSpecific) {
        this.key = key;
        this.label = label;
        this.toBaseFactor = toBaseFactor;
        this.baseSymbol = baseSymbol;
        this.itemSpecific = itemSpecific;
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getToBaseFactor() {
        return toBaseFactor;
    }

    public String getBaseSymbol() {
        return baseSymbol;
    }

    public boolean isItemSpecific() {
        return itemSpecific;
    }
}
