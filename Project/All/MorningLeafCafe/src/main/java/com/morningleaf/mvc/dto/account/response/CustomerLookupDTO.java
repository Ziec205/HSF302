package com.morningleaf.mvc.dto.account.response;

import com.morningleaf.mvc.entity.account.Account;

/** Lightweight customer lookup item for staff phone search when creating counter orders. */
public class CustomerLookupDTO {

    private Integer accountId;
    private String fullName;
    private String phone;
    private String email;

    public static CustomerLookupDTO toDto(Account account) {
        CustomerLookupDTO dto = new CustomerLookupDTO();
        if (account == null) {
            return dto;
        }
        dto.setAccountId(account.getAccountId());
        dto.setFullName(account.getFullName());
        dto.setPhone(account.getPhone());
        dto.setEmail(account.getEmail());
        return dto;
    }

    public Integer getAccountId() {
        return accountId;
    }

    public void setAccountId(Integer accountId) {
        this.accountId = accountId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
