package com.morningleaf.mvc.dto.branch.request;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalTime;

/** Create / edit a branch (F-AD01, F-AD02). */
public class BranchDTO {

    private Integer branchId;

    @NotBlank(message = "Vui lòng nhập tên chi nhánh")
    @Size(max = 100, message = "Tên chi nhánh không được quá 100 ký tự")
    private String branchName;

    @NotBlank(message = "Vui lòng nhập địa chỉ")
    @Size(max = 255, message = "Địa chỉ quá dài")
    private String address;

    @Pattern(regexp = "^$|^0\\d{9,10}$", message = "Số điện thoại phải bắt đầu bằng 0 và có 10-11 chữ số")
    private String phone;

    @NotNull(message = "Vui lòng nhập giờ mở cửa")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime openTime;

    @NotNull(message = "Vui lòng nhập giờ đóng cửa")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime closeTime;

    @Size(max = 500, message = "Đường dẫn ảnh quá dài")
    private String imageUrl;

    private Integer managerId;

    /** Delivery: where the branch is, how far it delivers and the flat fee. */
    @DecimalMin(value = "-90", message = "Vĩ độ phải từ -90 đến 90")
    @DecimalMax(value = "90", message = "Vĩ độ phải từ -90 đến 90")
    private BigDecimal latitude;

    @DecimalMin(value = "-180", message = "Kinh độ phải từ -180 đến 180")
    @DecimalMax(value = "180", message = "Kinh độ phải từ -180 đến 180")
    private BigDecimal longitude;

    private boolean deliveryEnabled;

    @NotNull(message = "Vui lòng nhập bán kính giao hàng")
    @DecimalMin(value = "0.5", message = "Bán kính giao hàng tối thiểu là 0,5 km")
    @DecimalMax(value = "50", message = "Bán kính giao hàng tối đa là 50 km")
    private BigDecimal deliveryRadiusKm = BigDecimal.valueOf(5);

    @NotNull(message = "Vui lòng nhập phí giao hàng")
    @DecimalMin(value = "0", message = "Phí giao hàng không được âm")
    private BigDecimal deliveryFee = BigDecimal.valueOf(15000);

    /** Delivery can only be switched on when the location is known. */
    @AssertTrue(message = "Vui lòng nhập vĩ độ và kinh độ trước khi bật giao hàng")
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

    @AssertTrue(message = "Giờ đóng cửa phải sau giờ mở cửa")
    public boolean isTimeRangeValid() {
        return openTime == null || closeTime == null || closeTime.isAfter(openTime);
    }
}
