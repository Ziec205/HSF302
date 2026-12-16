package com.morningleaf.mvc.dto.finance.request;

import com.morningleaf.mvc.entity.finance.ReceivingAccountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Admin form for a receiving account (bank account or branch cash drawer). */
public class ReceivingAccountDTO {

    private Integer accountId;

    @NotNull(message = "Type is required")
    private ReceivingAccountType accountType = ReceivingAccountType.BANK;

    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String accountName;

    @Size(max = 100, message = "Bank name must not exceed 100 characters")
    private String bankName;

    @Pattern(regexp = "^$|^[0-9]{6,20}$", message = "Account number: 6-20 digits")
    private String accountNumber;

    @Size(max = 100, message = "Holder must not exceed 100 characters")
    private String accountHolder;

    private Integer branchId;

    public Integer getAccountId() { return accountId; }
    public void setAccountId(Integer accountId) { this.accountId = accountId; }
    public ReceivingAccountType getAccountType() { return accountType; }
    public void setAccountType(ReceivingAccountType accountType) { this.accountType = accountType; }
    public String getAccountName() { return accountName; }
    public void setAccountName(String v) { this.accountName = v == null ? null : v.trim(); }
    public String getBankName() { return bankName; }
    public void setBankName(String v) { this.bankName = v == null || v.isBlank() ? null : v.trim(); }
    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String v) { this.accountNumber = v == null ? "" : v.replace(" ", "").trim(); }
    public String getAccountHolder() { return accountHolder; }
    public void setAccountHolder(String v) { this.accountHolder = v == null || v.isBlank() ? null : v.trim(); }
    public Integer getBranchId() { return branchId; }
    public void setBranchId(Integer branchId) { this.branchId = branchId; }
}
