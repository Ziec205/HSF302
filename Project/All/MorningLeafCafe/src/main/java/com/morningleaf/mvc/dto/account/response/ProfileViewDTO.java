package com.morningleaf.mvc.dto.account.response;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.account.Role;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Read-only view DTO for the Profile Hub (F11) — avoids exposing Account entity directly to views. */
public class ProfileViewDTO {

    private String username;
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private LocalDate dateOfBirth;
    private String role;
    private String status;
    private String authProvider;
    private boolean emailVerified;
    private LocalDateTime createdAt;

    private int completedOrders;
    private int noShowCount;
    private int cancelCount;

    private String branchName;
    private String branchAddress;

    private String managerFullName;
    private String managerEmail;
    private String managerPhone;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getAuthProvider() {
        return authProvider;
    }

    public void setAuthProvider(String authProvider) {
        this.authProvider = authProvider;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public int getCompletedOrders() {
        return completedOrders;
    }

    public void setCompletedOrders(int completedOrders) {
        this.completedOrders = completedOrders;
    }

    public int getNoShowCount() {
        return noShowCount;
    }

    public void setNoShowCount(int noShowCount) {
        this.noShowCount = noShowCount;
    }

    public int getCancelCount() {
        return cancelCount;
    }

    public void setCancelCount(int cancelCount) {
        this.cancelCount = cancelCount;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public String getBranchAddress() {
        return branchAddress;
    }

    public void setBranchAddress(String branchAddress) {
        this.branchAddress = branchAddress;
    }

    public String getManagerFullName() {
        return managerFullName;
    }

    public void setManagerFullName(String managerFullName) {
        this.managerFullName = managerFullName;
    }

    public String getManagerEmail() {
        return managerEmail;
    }

    public void setManagerEmail(String managerEmail) {
        this.managerEmail = managerEmail;
    }

    public String getManagerPhone() {
        return managerPhone;
    }

    public void setManagerPhone(String managerPhone) {
        this.managerPhone = managerPhone;
    }

    public boolean isHasBranch() {
        return branchName != null && !branchName.isBlank();
    }

    public boolean isHasManager() {
        return managerFullName != null && !managerFullName.isBlank();
    }

    public static ProfileViewDTO toDto(Account account) {
        ProfileViewDTO dto = new ProfileViewDTO();
        if (account == null) {
            return dto;
        }
        dto.setUsername(account.getUsername());
        dto.setFullName(account.getFullName());
        dto.setEmail(account.getEmail());
        dto.setPhone(account.getPhone());
        dto.setAddress(account.getAddress());
        dto.setDateOfBirth(account.getDateOfBirth());
        dto.setRole(account.getRole() != null ? account.getRole().name() : null);
        dto.setStatus(account.getStatus() != null ? account.getStatus().name() : null);
        dto.setAuthProvider(account.getAuthProvider());
        dto.setEmailVerified(account.isEmailVerified());
        dto.setCreatedAt(account.getCreatedAt());
        dto.setCompletedOrders(account.getCompletedOrders());
        dto.setNoShowCount(account.getNoShowCount());
        dto.setCancelCount(account.getCancelCount());
        if (account.getBranch() != null) {
            dto.setBranchName(account.getBranch().getBranchName());
            dto.setBranchAddress(account.getBranch().getAddress());
        }
        if (account.getManager() != null) {
            dto.setManagerFullName(account.getManager().getFullName());
            dto.setManagerEmail(account.getManager().getEmail());
            dto.setManagerPhone(account.getManager().getPhone());
        }
        return dto;
    }

    public Account toEntity() {
        Account account = new Account();
        account.setUsername(username);
        account.setFullName(fullName);
        account.setEmail(email);
        account.setPhone(phone);
        account.setAddress(address);
        if (role != null && !role.isBlank()) {
            account.setRole(Role.valueOf(role));
        }
        if (status != null && !status.isBlank()) {
            account.setStatus(AccountStatus.valueOf(status));
        }
        if (authProvider != null) {
            account.setAuthProvider(authProvider);
        }
        account.setEmailVerified(emailVerified);
        if (createdAt != null) {
            account.setCreatedAt(createdAt);
        }
        account.setCompletedOrders(completedOrders);
        account.setNoShowCount(noShowCount);
        account.setCancelCount(cancelCount);
        return account;
    }
}
