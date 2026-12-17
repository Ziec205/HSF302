package com.morningleaf.mvc.dto.inventory.request;

import com.morningleaf.mvc.entity.inventory.StockMovementType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class StockChangeDTO {

    @NotNull(message = "Vui lòng chọn nguyên liệu.")
    private Integer ingredientId;

    @NotNull(message = "Vui lòng chọn loại thay đổi.")
    private StockMovementType movementType;

    @NotNull(message = "Vui lòng nhập số lượng.")
    @DecimalMin(value = "0", message = "Số lượng không được âm.")
    @Digits(integer = 9, fraction = 3, message = "Số lượng tối đa 9 chữ số và 3 số lẻ.")
    private BigDecimal quantity;

    @NotBlank(message = "Vui lòng chọn đơn vị.")
    private String unitKey;

    @Size(max = 255, message = "Ghi chú không được quá 255 ký tự.")
    private String note;

    public Integer getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(Integer ingredientId) {
        this.ingredientId = ingredientId;
    }

    public StockMovementType getMovementType() {
        return movementType;
    }

    public void setMovementType(StockMovementType movementType) {
        this.movementType = movementType;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public String getUnitKey() {
        return unitKey;
    }

    public void setUnitKey(String unitKey) {
        this.unitKey = unitKey;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
