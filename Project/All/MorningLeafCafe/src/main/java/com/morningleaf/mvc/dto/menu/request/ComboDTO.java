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

    @NotBlank(message = "Vui lòng nhập tên combo")
    @Size(max = 100, message = "Tên combo không được quá 100 ký tự")
    private String comboName;

    @Size(max = 500, message = "Mô tả không được quá 500 ký tự")
    private String description;

    @NotNull(message = "Vui lòng nhập giá combo")
    @DecimalMin(value = "0", inclusive = false, message = "Giá combo phải lớn hơn 0")
    @Digits(integer = 8, fraction = 2, message = "Giá combo tối đa 2 số lẻ")
    private BigDecimal comboPrice;

    @Size(max = 500, message = "Đường dẫn ảnh quá dài")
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

    @AssertTrue(message = "Ngày kết thúc không được trước ngày bắt đầu")
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }
}
