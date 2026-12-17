package com.morningleaf.mvc.dto.payment.request;

import jakarta.validation.constraints.*;

/** Customer submits a bank / e-wallet transaction code (BR22). */
public class TransferDTO {

    @NotBlank(message = "Vui lòng nhập mã giao dịch")
    @Pattern(regexp = "^[A-Za-z0-9-]{6,50}$", message = "Mã giao dịch gồm 6-50 chữ, số hoặc dấu gạch ngang")
    private String transactionCode;

    public String getTransactionCode() {
        return transactionCode;
    }

    public void setTransactionCode(String transactionCode) {
        this.transactionCode = transactionCode == null ? null : transactionCode.trim();
    }
}
