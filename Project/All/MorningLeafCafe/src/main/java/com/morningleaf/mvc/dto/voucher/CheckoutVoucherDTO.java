package com.morningleaf.mvc.dto.voucher;

import com.morningleaf.mvc.entity.voucher.DiscountType;
import com.morningleaf.mvc.entity.voucher.Voucher;
import com.morningleaf.mvc.entity.voucher.VoucherType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One voucher option displayed on the customer checkout page (personal wallet or public promo). */
public class CheckoutVoucherDTO {

    private String code;
    private String voucherName;
    private boolean personal;
    private boolean percent;
    private BigDecimal discountValue;
    private BigDecimal maxDiscount;
    private BigDecimal minOrderAmount;
    private BigDecimal estimatedDiscount;
    private LocalDateTime expiresAt;
    private boolean eligible;
    private BigDecimal amountShort;

    public static CheckoutVoucherDTO of(Voucher voucher,
                                        LocalDateTime expiresAt,
                                        BigDecimal estimatedDiscount,
                                        boolean eligible,
                                        BigDecimal amountShort) {
        CheckoutVoucherDTO dto = new CheckoutVoucherDTO();
        dto.code = voucher.getCode();
        dto.voucherName = voucher.getVoucherName();
        dto.personal = voucher.getVoucherType() == VoucherType.PERSONAL;
        dto.percent = voucher.getDiscountType() == DiscountType.PERCENT;
        dto.discountValue = voucher.getDiscountValue();
        dto.maxDiscount = voucher.getMaxDiscount();
        dto.minOrderAmount = voucher.getMinOrderAmount() != null ? voucher.getMinOrderAmount() : BigDecimal.ZERO;
        dto.estimatedDiscount = estimatedDiscount != null ? estimatedDiscount : BigDecimal.ZERO;
        dto.expiresAt = expiresAt;
        dto.eligible = eligible;
        dto.amountShort = amountShort != null ? amountShort : BigDecimal.ZERO;
        return dto;
    }

    public String getCode() {
        return code;
    }

    public String getVoucherName() {
        return voucherName;
    }

    public boolean isPersonal() {
        return personal;
    }

    public boolean isPercent() {
        return percent;
    }

    public BigDecimal getDiscountValue() {
        return discountValue;
    }

    public BigDecimal getMaxDiscount() {
        return maxDiscount;
    }

    public BigDecimal getMinOrderAmount() {
        return minOrderAmount;
    }

    public BigDecimal getEstimatedDiscount() {
        return estimatedDiscount;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public boolean isEligible() {
        return eligible;
    }

    public BigDecimal getAmountShort() {
        return amountShort;
    }
}
