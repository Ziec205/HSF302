package com.morningleaf.mvc.dto.voucher.response;

import com.morningleaf.mvc.entity.voucher.CustomerVoucher;
import com.morningleaf.mvc.entity.voucher.CustomerVoucherStatus;
import com.morningleaf.mvc.entity.voucher.DiscountType;
import com.morningleaf.mvc.entity.voucher.Voucher;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class WalletVoucherDTO {
    public static final String AVAILABLE = "AVAILABLE";
    public static final String USED = "USED";
    public static final String EXPIRED = "EXPIRED";

    private String state;
    private String code;
    private String voucherName;
    private boolean percent;
    private BigDecimal discountValue;
    private BigDecimal maxDiscount;
    private BigDecimal minOrderAmount;
    private String branchName;
    private LocalDateTime expiresAt;
    private LocalDateTime usedAt;
    private String usedOrderCode;
    private String reason;

    //Call inside a transaction: usedOrder is a lazy relation
    public static WalletVoucherDTO toDto(CustomerVoucher customerVoucher, LocalDateTime now) {
        Voucher voucher = customerVoucher.getVoucher();
        WalletVoucherDTO dto = new WalletVoucherDTO();

        dto.state = findState(customerVoucher, now);
        dto.code = voucher.getCode();
        dto.voucherName = voucher.getVoucherName();
        dto.percent = voucher.getDiscountType() == DiscountType.PERCENT;
        dto.discountValue = voucher.getDiscountValue();
        dto.maxDiscount = voucher.getMaxDiscount();
        dto.minOrderAmount = voucher.getMinOrderAmount();
        if (voucher.getBranch() != null) {
            dto.branchName = voucher.getBranch().getBranchName();
        }
        dto.expiresAt = customerVoucher.getExpiresAt();
        dto.usedAt = customerVoucher.getUsedAt();
        if (customerVoucher.getUsedOrder() != null) {
            dto.usedOrderCode = customerVoucher.getUsedOrder().getCode();
        }
        dto.reason = customerVoucher.getNote();
        return dto;
    }

    private static String findState(CustomerVoucher customerVoucher, LocalDateTime now) {
        CustomerVoucherStatus status = customerVoucher.getStatus();
        if (status == CustomerVoucherStatus.USED) {
            return USED;
        }
        if (status == CustomerVoucherStatus.EXPIRED) {
            return EXPIRED;
        }
        if (status != CustomerVoucherStatus.AVAILABLE) {
            return null;
        }

        //The expire job runs on a schedule, so a voucher can be past its date but still AVAILABLE
        LocalDateTime expiresAt = customerVoucher.getExpiresAt();
        if (expiresAt != null && expiresAt.isBefore(now)) {
            return EXPIRED;
        }
        return AVAILABLE;
    }

    public String getState() {
        return state;
    }

    public String getCode() {
        return code;
    }

    public String getVoucherName() {
        return voucherName;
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

    public String getBranchName() {
        return branchName;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public LocalDateTime getUsedAt() {
        return usedAt;
    }

    public String getUsedOrderCode() {
        return usedOrderCode;
    }

    public String getReason() {
        return reason;
    }
}
