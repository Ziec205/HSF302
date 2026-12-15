package com.morningleaf.mvc.entity.branch;

import com.morningleaf.mvc.entity.account.Account;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/** A cafe branch. Never hard-deleted: closing sets status CLOSED so history stays (BR27). */
@Entity
@Table(name = "branches")
public class Branch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "branch_id")
    private Integer branchId;

    @Column(name = "branch_name", nullable = false, unique = true, length = 100)
    private String branchName;

    @Column(name = "address", nullable = false, length = 255)
    private String address;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "open_time", nullable = false)
    private LocalTime openTime;

    @Column(name = "close_time", nullable = false)
    private LocalTime closeTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private BranchStatus status = BranchStatus.OPEN;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    /** Manages (1:1): one Manager runs one branch. */
    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "manager_id")
    private Account manager;

    /** Admin who created the branch (Manages branches). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private Account createdBy;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @Column(name = "closed_reason", length = 500)
    private String closedReason;

    /** Where the branch is (delivery distance is measured from here). */
    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "delivery_enabled", nullable = false)
    private boolean deliveryEnabled = false;

    /** Furthest straight-line distance the branch delivers to. */
    @Column(name = "delivery_radius_km", nullable = false, precision = 5, scale = 2)
    private BigDecimal deliveryRadiusKm = BigDecimal.valueOf(5);

    /** Flat delivery fee added to every delivery order of this branch. */
    @Column(name = "delivery_fee", nullable = false, precision = 12, scale = 2)
    private BigDecimal deliveryFee = BigDecimal.valueOf(15000);

    /** Grace period (in days) after closing a branch before staff accounts are permanently purged. */
    public static final int RESTORE_WINDOW_DAYS = 7;

    public boolean isRestorable() {
        return status == BranchStatus.CLOSED
                && closedAt != null
                && LocalDateTime.now().isBefore(closedAt.plusDays(RESTORE_WINDOW_DAYS));
    }

    public LocalDateTime getPurgeAt() {
        return closedAt != null ? closedAt.plusDays(RESTORE_WINDOW_DAYS) : null;
    }

    public long getDaysUntilPurge() {
        if (!isRestorable()) {
            return 0;
        }
        long hours = ChronoUnit.HOURS.between(LocalDateTime.now(), closedAt.plusDays(RESTORE_WINDOW_DAYS));
        return Math.max(1, (hours + 23) / 24);
    }

    public Integer getBranchId() {
        return branchId;
    }

    public void setBranchId(Integer branchId) {
        this.branchId = branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalTime getOpenTime() {
        return openTime;
    }

    public void setOpenTime(LocalTime openTime) {
        this.openTime = openTime;
    }

    public LocalTime getCloseTime() {
        return closeTime;
    }

    public void setCloseTime(LocalTime closeTime) {
        this.closeTime = closeTime;
    }

    public BranchStatus getStatus() {
        return status;
    }

    public void setStatus(BranchStatus status) {
        this.status = status;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Account getManager() {
        return manager;
    }

    public void setManager(Account manager) {
        this.manager = manager;
    }

    public Account getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Account createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }

    public String getClosedReason() {
        return closedReason;
    }

    public void setClosedReason(String closedReason) {
        this.closedReason = closedReason;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude) {
        this.latitude = latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude) {
        this.longitude = longitude;
    }

    public boolean isDeliveryEnabled() {
        return deliveryEnabled;
    }

    public void setDeliveryEnabled(boolean deliveryEnabled) {
        this.deliveryEnabled = deliveryEnabled;
    }

    public BigDecimal getDeliveryRadiusKm() {
        return deliveryRadiusKm;
    }

    public void setDeliveryRadiusKm(BigDecimal deliveryRadiusKm) {
        this.deliveryRadiusKm = deliveryRadiusKm;
    }

    public BigDecimal getDeliveryFee() {
        return deliveryFee;
    }

    public void setDeliveryFee(BigDecimal deliveryFee) {
        this.deliveryFee = deliveryFee;
    }

    /** Open, delivery switched on and the location is known. */
    public boolean isDelivering() {
        return isOpen() && deliveryEnabled && latitude != null && longitude != null;
    }

    public boolean isOpen() {
        return status == BranchStatus.OPEN;
    }

    public String getHoursLabel() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("hh:mm a");
        return openTime.format(f) + " \u2013 " + closeTime.format(f);
    }
}
