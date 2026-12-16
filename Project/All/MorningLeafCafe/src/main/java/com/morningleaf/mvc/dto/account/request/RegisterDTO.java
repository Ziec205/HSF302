package com.morningleaf.mvc.dto.account.request;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.account.Role;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.Locale;

/** Customer self-registration (F-CU01). */
public class RegisterDTO {

    @NotBlank(message = "Username is required")
    @Pattern(regexp = "^[a-zA-Z0-9_.]{4,50}$", message = "Username: 4-50 letters, digits, dot or underscore")
    private String username;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 50, message = "Password must be 6-50 characters")
    private String password;

    @NotBlank(message = "Please confirm the password")
    private String confirmPassword;

    @NotBlank(message = "Full name is required")
    @Size(max = 100, message = "Full name must not exceed 100 characters")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email is not valid")
    @Pattern(regexp = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$",
            message = "Please enter a valid email address (e.g. you@example.com)")
    @Size(max = 100, message = "Email is too long")
    private String email;

    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^0\\d{9,10}$", message = "Phone must start with 0 and have 10-11 digits")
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

    @AssertTrue(message = "Passwords do not match")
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
