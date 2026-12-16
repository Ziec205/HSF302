package com.morningleaf.mvc.dto.voucher.request;

import com.morningleaf.mvc.entity.voucher.DiscountType;
import com.morningleaf.mvc.entity.voucher.Voucher;
import com.morningleaf.mvc.entity.voucher.VoucherPurpose;
import com.morningleaf.mvc.entity.voucher.VoucherType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.format.annotation.DateTimeFormat;

/** Create / edit a voucher (Admin, F-AD09). */
public class VoucherDTO {

    private Integer voucherId;

    @NotBlank(message = "Code is required")
    @Pattern(regexp = "^[A-Za-z0-9_-]{3,50}$", message = "Code: 3-50 letters, digits, - or _")
    private String code;

    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String voucherName;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @NotNull(message = "Voucher type is required")
    private VoucherType voucherType;

    @NotNull(message = "Purpose is required")
    private VoucherPurpose purpose = VoucherPurpose.GENERAL;

    @NotNull(message = "Discount type is required")
    private DiscountType discountType;

    @DecimalMin(value = "0", inclusive = false, message = "Discount must be greater than 0")
    private BigDecimal discountValue;

    private Integer buyDishId;

    @Min(value = 1, message = "Buy quantity must be at least 1")
    private Integer buyQuantity;

    private Integer giftDishId;

    @Min(value = 1, message = "Gift quantity must be at least 1")
    private Integer giftQuantity;

    @DecimalMin(value = "0", inclusive = false, message = "Max discount must be greater than 0")
    private BigDecimal maxDiscount;

    @NotNull(message = "Minimum order is required")
    @DecimalMin(value = "0", message = "Minimum order must not be negative")
    private BigDecimal minOrderAmount = BigDecimal.ZERO;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime startAt;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime endAt;

    @Min(value = 1, message = "Valid days must be at least 1")
    private Integer validDays;

    @Min(value = 1, message = "Usage limit must be at least 1")
    private Integer usageLimit;

    @Min(value = 1, message = "Per customer limit must be at least 1")
    private int perCustomerLimit = 1;

    /** Null = all branches. */
    private Integer branchId;

    private boolean active = true;

    public Integer getVoucherId() {
        return voucherId;
    }

    public void setVoucherId(Integer voucherId) {
        this.voucherId = voucherId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code == null ? null : code.trim();
    }

    public String getVoucherName() {
        return voucherName;
    }

    public void setVoucherName(String voucherName) {
        this.voucherName = voucherName == null ? null : voucherName.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }

    public VoucherType getVoucherType() {
        return voucherType;
    }

    public void setVoucherType(VoucherType voucherType) {
        this.voucherType = voucherType;
    }

    public VoucherPurpose getPurpose() {
        return purpose;
    }

    public void setPurpose(VoucherPurpose purpose) {
        this.purpose = purpose;
    }

    public DiscountType getDiscountType() {
        return discountType;
    }

    public void setDiscountType(DiscountType discountType) {
        this.discountType = discountType;
    }

    public BigDecimal getDiscountValue() {
        return discountValue;
    }

    public void setDiscountValue(BigDecimal discountValue) {
        this.discountValue = discountValue;
    }

    public Integer getBuyDishId() {
        return buyDishId;
    }

    public void setBuyDishId(Integer buyDishId) {
        this.buyDishId = buyDishId;
    }

    public Integer getBuyQuantity() {
        return buyQuantity;
    }

    public void setBuyQuantity(Integer buyQuantity) {
        this.buyQuantity = buyQuantity;
    }

    public Integer getGiftDishId() {
        return giftDishId;
    }

    public void setGiftDishId(Integer giftDishId) {
        this.giftDishId = giftDishId;
    }

    public Integer getGiftQuantity() {
        return giftQuantity;
    }

    public void setGiftQuantity(Integer giftQuantity) {
        this.giftQuantity = giftQuantity;
    }

    public BigDecimal getMaxDiscount() {
        return maxDiscount;
    }

    public void setMaxDiscount(BigDecimal maxDiscount) {
        this.maxDiscount = maxDiscount;
    }

    public BigDecimal getMinOrderAmount() {
        return minOrderAmount;
    }

    public void setMinOrderAmount(BigDecimal minOrderAmount) {
        this.minOrderAmount = minOrderAmount;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public void setStartAt(LocalDateTime startAt) {
        this.startAt = startAt;
    }

    public LocalDateTime getEndAt() {
        return endAt;
    }

    public void setEndAt(LocalDateTime endAt) {
        this.endAt = endAt;
    }

    public Integer getValidDays() {
        return validDays;
    }

    public void setValidDays(Integer validDays) {
        this.validDays = validDays;
    }

    public Integer getUsageLimit() {
        return usageLimit;
    }

    public void setUsageLimit(Integer usageLimit) {
        this.usageLimit = usageLimit;
    }

    public int getPerCustomerLimit() {
        return perCustomerLimit;
    }

    public void setPerCustomerLimit(int perCustomerLimit) {
        this.perCustomerLimit = perCustomerLimit;
    }

    public Integer getBranchId() {
        return branchId;
    }

    public void setBranchId(Integer branchId) {
        this.branchId = branchId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public static VoucherDTO toDto(Voucher voucher) {
        VoucherDTO dto = new VoucherDTO();
        if (voucher == null) {
            return dto;
        }
        dto.setVoucherId(voucher.getVoucherId());
        dto.setCode(voucher.getCode());
        dto.setVoucherName(voucher.getVoucherName());
        dto.setDescription(voucher.getDescription());
        dto.setVoucherType(voucher.getVoucherType());
        dto.setPurpose(voucher.getPurpose());
        dto.setDiscountType(voucher.getDiscountType());
        dto.setDiscountValue(voucher.getDiscountValue());
        dto.setMaxDiscount(voucher.getMaxDiscount());
        dto.setMinOrderAmount(voucher.getMinOrderAmount());
        dto.setStartAt(voucher.getStartAt());
        dto.setEndAt(voucher.getEndAt());
        dto.setValidDays(voucher.getValidDays());
        dto.setUsageLimit(voucher.getUsageLimit());
        dto.setPerCustomerLimit(voucher.getPerCustomerLimit());
        dto.setBranchId(voucher.getBranch() != null ? voucher.getBranch().getBranchId() : null);
        dto.setActive(voucher.isActive());
        dto.setBuyDishId(voucher.getBuyDish() != null ? voucher.getBuyDish().getDishId() : null);
        dto.setBuyQuantity(voucher.getBuyQuantity());
        dto.setGiftDishId(voucher.getGiftDish() != null ? voucher.getGiftDish().getDishId() : null);
        dto.setGiftQuantity(voucher.getGiftQuantity());
        return dto;
    }

    public Voucher toEntity() {
        Voucher voucher = new Voucher();
        applyToEntity(voucher);
        return voucher;
    }

    public void applyToEntity(Voucher voucher) {
        if (voucher == null) {
            return;
        }
        voucher.setCode(code == null ? null : code.trim().toUpperCase(Locale.ROOT));
        voucher.setVoucherName(voucherName);
        voucher.setDescription(description);
        voucher.setVoucherType(voucherType);
        voucher.setPurpose(purpose != null ? purpose : VoucherPurpose.GENERAL);
        voucher.setDiscountType(discountType);
        voucher.setDiscountValue(discountValue);
        voucher.setMaxDiscount(discountType == DiscountType.PERCENT ? maxDiscount : null);
        voucher.setMinOrderAmount(minOrderAmount != null ? minOrderAmount : BigDecimal.ZERO);
        voucher.setStartAt(startAt);
        voucher.setEndAt(endAt);
        voucher.setValidDays(voucherType == VoucherType.PERSONAL ? validDays : null);
        voucher.setUsageLimit(usageLimit);
        voucher.setPerCustomerLimit(perCustomerLimit);
        voucher.setActive(active);
    }
}
