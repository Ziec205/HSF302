package com.morningleaf.mvc.dto.voucher.request;

import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;

/** Admin issues a PERSONAL voucher to customers. */
public class IssueVoucherDTO {

    @NotNull(message = "Voucher is required")
    private Integer voucherId;

    @NotEmpty(message = "Choose at least one customer")
    private List<Integer> customerIds = new ArrayList<>();

    @Size(max = 255, message = "Note must not exceed 255 characters")
    private String note;

    public Integer getVoucherId() {
        return voucherId;
    }

    public void setVoucherId(Integer voucherId) {
        this.voucherId = voucherId;
    }

    public List<Integer> getCustomerIds() {
        return customerIds;
    }

    public void setCustomerIds(List<Integer> customerIds) {
        this.customerIds = customerIds;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note == null ? null : note.trim();
    }
}
