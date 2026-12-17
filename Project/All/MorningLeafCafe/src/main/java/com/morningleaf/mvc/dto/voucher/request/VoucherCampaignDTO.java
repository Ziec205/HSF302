package com.morningleaf.mvc.dto.voucher.request;

import com.morningleaf.mvc.entity.voucher.CampaignAudienceType;
import com.morningleaf.mvc.entity.voucher.CampaignTriggerType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** F16: Admin form DTO for creating/updating a voucher campaign. */
public class VoucherCampaignDTO {

    private Integer campaignId;

    @NotBlank(message = "Vui lòng nhập tên chiến dịch")
    @Size(max = 120, message = "Tên chiến dịch không được quá 120 ký tự")
    private String campaignName;

    @NotNull(message = "Vui lòng chọn loại kích hoạt")
    private CampaignTriggerType triggerType = CampaignTriggerType.BIRTHDAY;

    @NotNull(message = "Vui lòng chọn nhóm khách hàng")
    private CampaignAudienceType audienceType = CampaignAudienceType.ALL_CUSTOMERS;

    @Min(value = 0, message = "Số đơn hoàn thành tối thiểu không được âm")
    private int minCompletedOrders = 0;

    @NotNull(message = "Vui lòng chọn mẫu voucher cá nhân")
    private Integer voucherId;

    @Min(value = 1, message = "Số ngày hiệu lực phải từ 1 trở lên")
    @Max(value = 365, message = "Số ngày hiệu lực không quá 365")
    private int validDays = 30;

    @Min(value = 1, message = "Tháng phải từ 1 đến 12")
    @Max(value = 12, message = "Tháng phải từ 1 đến 12")
    private Integer eventMonth;

    @Min(value = 1, message = "Ngày phải từ 1 đến 31")
    @Max(value = 31, message = "Ngày phải từ 1 đến 31")
    private Integer eventDay;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    public Integer getCampaignId() {
        return campaignId;
    }

    public void setCampaignId(Integer campaignId) {
        this.campaignId = campaignId;
    }

    public String getCampaignName() {
        return campaignName;
    }

    public void setCampaignName(String campaignName) {
        this.campaignName = campaignName == null ? null : campaignName.trim();
    }

    public CampaignTriggerType getTriggerType() {
        return triggerType;
    }

    public void setTriggerType(CampaignTriggerType triggerType) {
        this.triggerType = triggerType;
    }

    public CampaignAudienceType getAudienceType() {
        return audienceType;
    }

    public void setAudienceType(CampaignAudienceType audienceType) {
        this.audienceType = audienceType;
    }

    public int getMinCompletedOrders() {
        return minCompletedOrders;
    }

    public void setMinCompletedOrders(int minCompletedOrders) {
        this.minCompletedOrders = minCompletedOrders;
    }

    public Integer getVoucherId() {
        return voucherId;
    }

    public void setVoucherId(Integer voucherId) {
        this.voucherId = voucherId;
    }

    public int getValidDays() {
        return validDays;
    }

    public void setValidDays(int validDays) {
        this.validDays = validDays;
    }

    public Integer getEventMonth() {
        return eventMonth;
    }

    public void setEventMonth(Integer eventMonth) {
        this.eventMonth = eventMonth;
    }

    public Integer getEventDay() {
        return eventDay;
    }

    public void setEventDay(Integer eventDay) {
        this.eventDay = eventDay;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }
}
