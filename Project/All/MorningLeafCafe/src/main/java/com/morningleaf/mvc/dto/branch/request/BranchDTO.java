package com.morningleaf.mvc.dto.branch.request;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalTime;

/** Create / edit a branch (F-AD01, F-AD02). */
public class BranchDTO {

    private Integer branchId;

    @NotBlank(message = "Branch name is required")
    @Size(max = 100, message = "Branch name must not exceed 100 characters")
    private String branchName;

    @NotBlank(message = "Address is required")
    @Size(max = 255, message = "Address is too long")
    private String address;

    @Pattern(regexp = "^$|^0\\d{9,10}$", message = "Phone must start with 0 and have 10-11 digits")
    private String phone;

    @NotNull(message = "Open time is required")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime openTime;

    @NotNull(message = "Close time is required")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime closeTime;

    @Size(max = 500, message = "Image URL is too long")
    private String imageUrl;

    private Integer managerId;

    /** Delivery: where the branch is, how far it delivers and the flat fee. */
    @DecimalMin(value = "-90", message = "Latitude must be between -90 and 90")
    @DecimalMax(value = "90", message = "Latitude must be between -90 and 90")
    private BigDecimal latitude;

    @DecimalMin(value = "-180", message = "Longitude must be between -180 and 180")
    @DecimalMax(value = "180", message = "Longitude must be between -180 and 180")
    private BigDecimal longitude;

    private boolean deliveryEnabled;

    @NotNull(message = "Delivery radius is required")
    @DecimalMin(value = "0.5", message = "Delivery radius must be at least 0.5 km")
    @DecimalMax(value = "50", message = "Delivery radius must not exceed 50 km")
    private BigDecimal deliveryRadiusKm = BigDecimal.valueOf(5);

    @NotNull(message = "Delivery fee is required")
    @DecimalMin(value = "0", message = "Delivery fee must not be negative")
    private BigDecimal deliveryFee = BigDecimal.valueOf(15000);

    /** Delivery can only be switched on when the location is known. */
    @AssertTrue(message = "Enter the latitude and longitude before turning on delivery")
    public boolean isDeliveryLocationValid() {
        return !deliveryEnabled || (latitude != null && longitude != null);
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
        this.branchName = branchName == null ? null : branchName.trim();
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address == null ? null : address.trim();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone == null ? null : phone.trim();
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

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl == null ? null : imageUrl.trim();
    }

    public Integer getManagerId() {
        return managerId;
    }

    public void setManagerId(Integer managerId) {
        this.managerId = managerId;
    }

    @AssertTrue(message = "Close time must be after open time")
    public boolean isTimeRangeValid() {
        return openTime == null || closeTime == null || closeTime.isAfter(openTime);
    }
}
