package com.morningleaf.mvc.dto.inventory.request;

import com.morningleaf.mvc.entity.inventory.UnitType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/** Form DTO for creating or editing a Unit together with its N-N conversion rules. */
public class UnitDTO {

    private Integer unitId;

    @NotBlank(message = "Unit name is required")
    @Size(max = 50, message = "Unit name must not exceed 50 characters")
    private String unitName;

    @NotBlank(message = "Symbol is required")
    @Size(max = 20, message = "Symbol must not exceed 20 characters")
    private String symbol;

    @NotNull(message = "Unit type is required")
    private UnitType unitType = UnitType.MASS;

    /** Direct N-N conversion rules: 1 [this unit] = factor * [targetUnit]. */
    private List<UnitConversionLineDTO> conversions = new ArrayList<>();

    public Integer getUnitId() {
        return unitId;
    }

    public void setUnitId(Integer unitId) {
        this.unitId = unitId;
    }

    public String getUnitName() {
        return unitName;
    }

    public void setUnitName(String unitName) {
        this.unitName = unitName == null ? null : unitName.trim();
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol == null ? null : symbol.trim();
    }

    public UnitType getUnitType() {
        return unitType;
    }

    public void setUnitType(UnitType unitType) {
        this.unitType = unitType;
    }

    public List<UnitConversionLineDTO> getConversions() {
        return conversions;
    }

    public void setConversions(List<UnitConversionLineDTO> conversions) {
        this.conversions = conversions == null ? new ArrayList<>() : conversions;
    }
}
