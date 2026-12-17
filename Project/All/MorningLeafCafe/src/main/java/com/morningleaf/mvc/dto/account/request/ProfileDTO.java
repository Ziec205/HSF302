package com.morningleaf.mvc.dto.account.request;

import com.morningleaf.mvc.dto.account.response.ProfileViewDTO;
import com.morningleaf.mvc.entity.account.Account;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** Edit own profile (F-C02). */
public class ProfileDTO {

    @NotBlank(message = "Vui lòng nhập họ tên")
    @Size(max = 100, message = "Họ tên không được quá 100 ký tự")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập email")
    @Email(message = "Email không hợp lệ")
    @Size(max = 100, message = "Email quá dài")
    private String email;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^0\\d{9,10}$", message = "Số điện thoại phải bắt đầu bằng 0 và có 10-11 chữ số")
    private String phone;

    @Size(max = 255, message = "Địa chỉ không được quá 255 ký tự")
    private String address;

    @Past(message = "Ngày sinh phải ở trong quá khứ")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dateOfBirth;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName == null ? null : fullName.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? null : email.trim();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone == null ? null : phone.trim();
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        if (address == null) {
            this.address = null;
        } else {
            String trimmed = address.trim();
            this.address = trimmed.isEmpty() ? null : trimmed;
        }
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public static ProfileDTO toDto(Account account) {
        ProfileDTO dto = new ProfileDTO();
        if (account != null) {
            dto.setFullName(account.getFullName());
            dto.setEmail(account.getEmail());
            dto.setPhone(account.getPhone());
            dto.setAddress(account.getAddress());
            dto.setDateOfBirth(account.getDateOfBirth());
        }
        return dto;
    }

    public static ProfileDTO toDto(ProfileViewDTO profile) {
        ProfileDTO dto = new ProfileDTO();
        if (profile != null) {
            dto.setFullName(profile.getFullName());
            dto.setEmail(profile.getEmail());
            dto.setPhone(profile.getPhone());
            dto.setAddress(profile.getAddress());
            dto.setDateOfBirth(profile.getDateOfBirth());
        }
        return dto;
    }

    public Account toEntity() {
        Account account = new Account();
        applyToEntity(account);
        return account;
    }

    public void applyToEntity(Account account) {
        if (account == null) {
            return;
        }
        account.setFullName(fullName);
        account.setEmail(email);
        account.setPhone(phone);
        account.setAddress(address);
        account.setDateOfBirth(dateOfBirth);
    }
}
