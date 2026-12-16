package com.morningleaf.mvc.dto.menu.request;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Create / edit a combo (F-AD05). Price rule BR08 is checked in ComboService. */
public class ComboDTO {

    private Integer comboId;

    @NotBlank(message = "Combo name is required")
    @Size(max = 100, message = "Combo name must not exceed 100 characters")
    private String comboName;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @NotNull(message = "Combo price is required")
    @DecimalMin(value = "0", inclusive = false, message = "Combo price must be greater than 0")
    @Digits(integer = 8, fraction = 2, message = "Combo price must have at most 2 decimal places")
    private BigDecimal comboPrice;

    @Size(max = 500, message = "Image URL is too long")
    private String imageUrl;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private boolean active = true;

    @Valid
    private List<ComboLineDTO> lines = new ArrayList<>();

    public Integer getComboId() {
        return comboId;
    }

    public void setComboId(Integer comboId) {
        this.comboId = comboId;
    }

    public String getComboName() {
        return comboName;
    }

    public void setComboName(String comboName) {
        this.comboName = comboName == null ? null : comboName.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }

    public BigDecimal getComboPrice() {
        return comboPrice;
    }

    public void setComboPrice(BigDecimal comboPrice) {
        this.comboPrice = comboPrice;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl == null ? null : imageUrl.trim();
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<ComboLineDTO> getLines() {
        return lines;
    }

    public void setLines(List<ComboLineDTO> lines) {
        this.lines = lines;
    }

    @AssertTrue(message = "End date must not be before start date")
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }
}
