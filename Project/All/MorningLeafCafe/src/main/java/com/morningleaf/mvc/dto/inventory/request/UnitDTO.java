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

    @NotBlank(message = "Vui lòng nhập tên đơn vị")
    @Size(max = 50, message = "Tên đơn vị không được quá 50 ký tự")
    private String unitName;

    @NotBlank(message = "Vui lòng nhập ký hiệu")
    @Size(max = 20, message = "Ký hiệu không được quá 20 ký tự")
    private String symbol;

    @NotNull(message = "Vui lòng chọn loại đơn vị")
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
