package com.morningleaf.mvc.dto.voucher.request;

import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;

/** Admin issues a PERSONAL voucher to customers. */
public class IssueVoucherDTO {

    @NotNull(message = "Vui lòng chọn voucher")
    private Integer voucherId;

    @NotEmpty(message = "Vui lòng chọn ít nhất một khách hàng")
    private List<Integer> customerIds = new ArrayList<>();

    @Size(max = 255, message = "Ghi chú không được quá 255 ký tự")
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
