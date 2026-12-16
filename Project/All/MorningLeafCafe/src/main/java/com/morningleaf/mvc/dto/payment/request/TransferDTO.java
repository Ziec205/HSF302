package com.morningleaf.mvc.dto.payment.request;

import jakarta.validation.constraints.*;

/** Customer submits a bank / e-wallet transaction code (BR22). */
public class TransferDTO {

    @NotBlank(message = "Transaction code is required")
    @Pattern(regexp = "^[A-Za-z0-9-]{6,50}$", message = "Transaction code: 6-50 letters, digits or dashes")
    private String transactionCode;

    public String getTransactionCode() {
        return transactionCode;
    }

    public void setTransactionCode(String transactionCode) {
        this.transactionCode = transactionCode == null ? null : transactionCode.trim();
    }
}
