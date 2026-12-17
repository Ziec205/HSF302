package com.morningleaf.mvc.dto.account.request;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.account.Role;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.Locale;

/** Customer self-registration (F-CU01). */
public class RegisterDTO {

    @NotBlank(message = "Vui lòng nhập tên đăng nhập")
    @Pattern(regexp = "^[a-zA-Z0-9_.]{4,50}$", message = "Tên đăng nhập gồm 4-50 chữ, số, dấu chấm hoặc gạch dưới")
    private String username;

    @NotBlank(message = "Vui lòng nhập mật khẩu")
    @Size(min = 6, max = 50, message = "Mật khẩu phải có 6-50 ký tự")
    private String password;

    @NotBlank(message = "Vui lòng nhập lại mật khẩu")
    private String confirmPassword;

    @NotBlank(message = "Vui lòng nhập họ tên")
    @Size(max = 100, message = "Họ tên không được quá 100 ký tự")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập email")
    @Email(message = "Email không hợp lệ")
    @Pattern(regexp = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$",
            message = "Vui lòng nhập email hợp lệ (ví dụ: ban@example.com)")
    @Size(max = 100, message = "Email quá dài")
    private String email;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^0\\d{9,10}$", message = "Số điện thoại phải bắt đầu bằng 0 và có 10-11 chữ số")
    private String phone;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username == null ? null : username.trim();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password == null ? null : password.trim();
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword == null ? null : confirmPassword.trim();
    }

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

    @AssertTrue(message = "Mật khẩu nhập lại không khớp")
    public boolean isPasswordConfirmed() {
        return password == null || password.equals(confirmPassword);
    }

    public static RegisterDTO toDto(Account account) {
        RegisterDTO dto = new RegisterDTO();
        if (account != null) {
            dto.setUsername(account.getUsername());
            dto.setFullName(account.getFullName());
            dto.setEmail(account.getEmail());
            dto.setPhone(account.getPhone());
        }
        return dto;
    }

    public Account toEntity() {
        Account account = new Account();
        account.setUsername(username);
        account.setFullName(fullName);
        account.setEmail(email == null ? null : email.toLowerCase(Locale.ROOT));
        account.setPhone(phone);
        account.setRole(Role.CUSTOMER);
        account.setStatus(AccountStatus.ACTIVE);
        account.setAuthProvider("LOCAL");
        account.setEmailVerified(false);
        account.setCreatedAt(LocalDateTime.now());
        return account;
    }
}
